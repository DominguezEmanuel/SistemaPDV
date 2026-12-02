import {
  Component,
  OnInit,
  OnDestroy,
  AfterViewInit,
  ElementRef,
  ViewChild,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormControl, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
// Services
import { VentaService } from '../../core/services/venta-service';
import { CanalService } from '../../core/services/canal-service';
import { ToastrService } from 'ngx-toastr';
import { AlertService } from '../../core/services/alert-service';
import { CajaService } from '../../core/services/caja-service';
// Models
import {
  DetalleVentaResponse,
  TipoDetalle,
  VarianteVentaResponse,
  VentaResponse,
} from '../../models/Venta';
import { CanalResponse } from '../../models/Canal';
import { VentaRequest } from '../../models/Venta';
import { PagoRequest } from '../../models/Venta';
import { DetalleVentaRequest } from '../../models/Venta';
import { CalculoPreciosRequest } from '../../models/Venta';
import { CajaResponse } from '../../models/Caja';
//Others
import { VentaInfo } from './venta-info/venta-info';
// NUEVO (PRODUCTOS VARIOS): componente del modal de alta.
import {
  ProductoVarioForm,
  ProductoVarioFormValue,
} from './producto-vario-form/producto-vario-form';
import { Subscription, debounceTime } from 'rxjs';

// NUEVO (PRODUCTOS VARIOS): el carrito ahora puede contener productos del
// catálogo y productos varios. La clave 'key' permite identificarlos de forma
// única, porque los productos varios no tienen idVariante.
interface ItemCarrito {
  key: string;
  tipoDetalle: TipoDetalle;

  idVariante: number | null;
  nombreProducto: string;
  nombreVariante: string | null;
  codigoBarras: string | null;
  stockDisponible: number | null;

  descripcion: string | null;

  cantidad: number;
  precioUnitario: number;
}

@Component({
  selector: 'app-ventas',
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    VentaInfo,
    // NUEVO (PRODUCTOS VARIOS): se registra el modal en el componente.
    ProductoVarioForm,
    RouterLink,
  ],
  templateUrl: './ventas.html',
  styleUrls: ['./ventas.css', './venta-pago.css'],
})
export class Ventas implements OnInit, OnDestroy, AfterViewInit {
  // Estructuras/variables utilizadas del componente
  canales: CanalResponse[] = [];
  idCanalVenta: number | null = null;
  busquedaControl = new FormControl('');
  carrito: ItemCarrito[] = [];
  sugerencias: VarianteVentaResponse[] = [];
  ventaValidada: boolean = false;
  procesandoVenta: boolean = false;
  // Resumen de venta
  contador: number = 0;
  subtotalVenta: number = 0;
  totalVenta: number = 0;
  descuento: number | null = null;
  // Variables para mostrar el modal de detalle de venta
  nuevaVenta: VentaResponse | null = null;
  mostrarDetalleVenta: boolean = false;

  // NUEVO (PRODUCTOS VARIOS): estado del modal de alta y contador para
  // generar una clave única por cada línea vario agregada al carrito.
  mostrarModalProductoVario: boolean = false;
  private contadorLineasVarios: number = 0;

  @ViewChild('busquedaInput')
  private busquedaInput!: ElementRef<HTMLInputElement>;

  // Errores en descuento
  descuentoMayorATotal: boolean = false;
  descuentoMenorACero: boolean = false;

  // Medios de pago
  medioPago: 'EFECTIVO' | 'TRANSFERENCIA' | 'AMBOS' | '' = '';
  montoEfectivo: number | null = null;
  montoTransferencia: number | null = null;
  montoRecibido: number = 0;
  vuelto: number = 0;
  saldoPendiente: number = 0;

  // Variables para identificar sesión de Caja
  cajaAbierta: CajaResponse | null = null;
  cajaVerificada = false;
  cajaCargando = true;
  cajaError = false;

  // Variable de subscripción
  private intervalSubscription?: Subscription;

  ngOnInit(): void {
    this.cargarCanalesVenta();
    this.obtenerCajaAbierta();
    this.busquedaControl.valueChanges.pipe(debounceTime(500)).subscribe(() => {
      this.buscarVariantesParaVenta();
    });
  }

  ngAfterViewInit(): void {
    this.enfocarBusqueda();
  }

  ngOnDestroy(): void {
    if (this.intervalSubscription) {
      this.intervalSubscription.unsubscribe();
    }
  }

  constructor(
    private ventaService: VentaService,
    private canalService: CanalService,
    private toastr: ToastrService,
    private alertService: AlertService,
    private cajaService: CajaService,
  ) {}

  obtenerCajaAbierta(): void {
    this.cajaCargando = true;
    this.cajaError = false;
    this.cajaVerificada = false;
    this.cajaAbierta = null;

    this.cajaService.obtenerCajaAbierta().subscribe({
      next: (response) => {
        this.cajaAbierta = response;
        this.cajaVerificada = true;
        this.cajaCargando = false;
      },
      error: () => {
        this.cajaCargando = false;
        this.cajaError = true;
        this.toastr.error('Error al consultar la caja', 'Error');
      },
    });
  }

  cargarCanalesVenta(): void {
    this.canalService.obtenerCanales().subscribe({
      next: (response) => {
        this.canales = response;
        this.idCanalVenta = response[0]?.idCanalVenta ?? null;
      },
      error: (error) => {
        this.toastr.error('Error al cargar los canales de venta', 'Error');
      },
    });
  }

  cambiarCanalVenta(idCanalVenta: number): void {
    if (idCanalVenta === this.idCanalVenta) {
      return;
    }

    if (this.carrito.length === 0) {
      this.idCanalVenta = idCanalVenta;
      return;
    }

    this.alertService.confirmarCambioCanalVenta().then((result) => {
      if (result.isConfirmed) {
        // Actualiza el canal de venta y limpia el carrito
        this.idCanalVenta = idCanalVenta;

        this.cancelarVenta();
      }
    });
  }

  buscarVariantesParaVenta(): void {
    const busqueda = this.busquedaControl.value?.trim() ?? '';

    // Evita realizar la búsqueda si la longitud de la cadena es menor a 5 caracteres
    if (busqueda.length < 5) {
      return;
    }

    if (this.idCanalVenta === null) {
      this.toastr.warning(
        'Seleccioná un canal de venta y buscá un producto',
        'Error',
      );
      return;
    }

    this.ventaService
      .obtenerVarianteParaVenta(busqueda, this.idCanalVenta)
      .subscribe({
        next: (response) => {
          if (response.length === 0) {
            this.toastr.info(
              'No se encontraron productos que coincidan con la búsqueda',
              'Sin resultados',
            );
          } else if (response.length === 1) {
            this.sumarAlCarrito(response[0]);
          } else {
            this.sugerencias = response;
          }
        },
        error: (error) => {
          this.toastr.error(error.error.mensaje, 'Error');
        },
      });
  }

  registrarVenta(): void {
    this.validarVenta();

    // Si la venta no es válida, termina la ejecución
    if (!this.ventaValidada) {
      return;
    }

    const request = this.crearVenta();

    if (request === null) {
      this.toastr.error('Error al crear la venta', 'Error');
      return;
    }

    this.procesandoVenta = true;

    this.ventaService.registrarVenta(request).subscribe({
      next: (response) => {
        // Envía la venta registrada a 'VentaInfo' para mostrar el detalle de la venta
        this.nuevaVenta = response;
        this.mostrarDetalleVenta = true;
        this.ventaValidada = false;
        this.procesandoVenta = false;
      },
      error: (error) => {
        this.toastr.error(error.error.mensaje, 'Error');
        this.ventaValidada = false;
        this.procesandoVenta = false;
      },
    });
  }

  validarVenta(): void {
    if (this.carrito.length === 0) {
      this.toastr.warning('Agregá al menos un producto a la venta', 'Atención');
      return;
    }

    if (this.medioPago === '') {
      this.toastr.warning('Seleccioná un medio de pago', 'Atención');
      return;
    }

    // Si el total de la venta es mayor al monto recibido
    if (this.totalVenta > this.montoRecibido) {
      this.toastr.warning(
        'El monto recibido es menor al total de la venta',
        'Atención',
      );
      return;
    }

    if (this.medioPago === 'EFECTIVO') {
      // Si no se proporciona monto en efectivo
      if (this.montoEfectivo == null) {
        this.toastr.warning('El monto en efectivo es inválido', 'Atención');
        return;
      }
    }

    if (this.medioPago === 'AMBOS') {
      const sumaPagos =
        (this.montoEfectivo ?? 0) -
        this.vuelto +
        (this.montoTransferencia ?? 0);
      if (sumaPagos !== this.totalVenta) {
        this.toastr.warning(
          'La suma de efectivo + transferencia debe ser igual al total',
          'Atención',
        );
        return;
      }
    }

    this.ventaValidada = true;
  }

  crearVenta(): VentaRequest | null {
    if (this.idCanalVenta == null || !this.cajaAbierta) {
      return null;
    }

    const requestVenta: VentaRequest = {
      idCaja: this.cajaAbierta.idCaja,
      idCanalVenta: this.idCanalVenta,
      descuento: this.descuento ?? 0,
      detalles: this.crearDetalles(),
      pagos: this.crearPagos(),
      montoRecibidoEfectivo:
        this.medioPago === 'EFECTIVO' || this.medioPago === 'AMBOS'
          ? (this.montoEfectivo ?? 0)
          : 0,
    };

    return requestVenta;
  }

  crearDetalles(): DetalleVentaRequest[] {
    const detalles: DetalleVentaRequest[] = [];

    for (const c of this.carrito) {
      // NUEVO (PRODUCTOS VARIOS): el request se arma según el tipo de línea.
      // Los productos del catálogo envían su variante; los productos varios
      // envían descripción, precio y cantidad, sin idVariante.
      if (c.tipoDetalle === 'PRODUCTO_VARIO') {
        detalles.push({
          tipoDetalle: 'PRODUCTO_VARIO',
          idVariante: null,
          descripcion: c.descripcion,
          precioUnitario: c.precioUnitario,
          cantidad: c.cantidad,
        });
        continue;
      }

      detalles.push({
        tipoDetalle: 'PRODUCTO',
        idVariante: c.idVariante,
        cantidad: c.cantidad,
      });
    }

    return detalles;
  }

  crearPagos(): PagoRequest[] {
    const pagos: PagoRequest[] = [];

    if (this.medioPago === 'EFECTIVO') {
      pagos.push({ medioPago: this.medioPago, importe: this.totalVenta });
    }

    if (this.medioPago === 'TRANSFERENCIA') {
      pagos.push({
        medioPago: this.medioPago,
        importe: this.montoTransferencia ?? 0,
      });
    }

    if (this.medioPago === 'AMBOS') {
      pagos.push(
        {
          medioPago: 'EFECTIVO',
          importe: (this.montoEfectivo ?? 0) - this.vuelto,
        },
        {
          medioPago: 'TRANSFERENCIA',
          importe: this.montoTransferencia ?? 0,
        },
      );
    }

    return pagos;
  }

  pedirConfirmacionCancelarVenta(): void {
    if (this.carrito.length === 0) {
      this.toastr.info('El carrito ya se encuentra vacío', 'Info');
      return;
    }

    this.alertService.confirmarCancelarVenta().then((result) => {
      if (result.isConfirmed) {
        this.cancelarVenta();
      }
    });
  }

  cancelarVenta(): void {
    this.carrito = [];
    this.contador = 0;
    this.subtotalVenta = 0;
    this.totalVenta = 0;
    this.descuento = null;
    this.medioPago = '';
    this.descuentoMayorATotal = false;
    this.descuentoMenorACero = false;
    this.montoEfectivo = null;
    this.montoTransferencia = null;
    this.montoRecibido = 0;
    this.vuelto = 0;
    this.saldoPendiente = 0;
    // NUEVO (PRODUCTOS VARIOS): se cierra el modal y se reinicia el
    // generador de claves de las líneas varias.
    this.mostrarModalProductoVario = false;
    this.contadorLineasVarios = 0;
    this.limpiarBusqueda();
    this.enfocarBusqueda();
  }

  // NUEVO (PRODUCTOS VARIOS): apertura y cierre del modal de alta.
  abrirModalProductoVario(): void {
    if (!this.cajaAbierta) {
      return;
    }

    this.mostrarModalProductoVario = true;
  }

  cerrarModalProductoVario(): void {
    this.mostrarModalProductoVario = false;
  }

  /**
   * NUEVO (PRODUCTOS VARIOS)
   * Agrega al carrito el artículo confirmado en el modal. Se crea una línea
   * independiente por cada producto vario, aunque tenga la misma descripción
   * o el mismo precio que otro detalle.
   */
  agregarProductoVario(producto: ProductoVarioFormValue): void {
    this.carrito.push({
      key: `vario-${++this.contadorLineasVarios}`,
      tipoDetalle: 'PRODUCTO_VARIO',
      idVariante: null,
      nombreProducto: producto.descripcion ?? 'PRODUCTO VARIO',
      nombreVariante: null,
      codigoBarras: null,
      stockDisponible: null,
      descripcion: producto.descripcion,
      cantidad: producto.cantidad,
      precioUnitario: producto.precioUnitario,
    });

    this.contador += producto.cantidad;
    this.cerrarModalProductoVario();
    this.consultarPrecios();
  }

  // NUEVO (PRODUCTOS VARIOS): clave de seguimiento para las filas del carrito.
  trackByItemKey(_index: number, item: ItemCarrito): string {
    return item.key;
  }

  // NUEVO (PRODUCTOS VARIOS): helpers usados por la tabla del carrito.
  stockMaximoAlcanzado(item: ItemCarrito): boolean {
    return (
      item.tipoDetalle === 'PRODUCTO' &&
      item.stockDisponible !== null &&
      item.cantidad >= item.stockDisponible
    );
  }

  puedeAumentarCantidad(item: ItemCarrito): boolean {
    return !this.stockMaximoAlcanzado(item);
  }

  private enfocarBusqueda(): void {
    this.busquedaInput?.nativeElement.focus();
  }

  limpiarBusqueda(): void {
    this.busquedaControl.setValue('', { emitEvent: false });
    this.sugerencias = [];
  }

  consultarPrecios(): void {
    if (this.idCanalVenta === null || this.carrito.length === 0) {
      return;
    }

    // NUEVO (PRODUCTOS VARIOS): si la venta solo tiene productos varios no
    // hace falta consultar precios. El endpoint devuelve únicamente detalles
    // del catálogo; los productos varios conservan el precio ingresado.
    const hayProductosCatalogo = this.carrito.some(
      (item) => item.tipoDetalle === 'PRODUCTO',
    );

    if (!hayProductosCatalogo) {
      this.actualizarResumenVenta();
      return;
    }

    const requestCalculoPrecios: CalculoPreciosRequest = {
      idCanalVenta: this.idCanalVenta,
      // Se envían todos los detalles para que el backend incluya el importe
      // de los productos varios en el umbral mayorista de $15.000.
      detalles: this.crearDetalles(),
    };

    this.ventaService.consultarPrecios(requestCalculoPrecios).subscribe({
      next: (response) => {
        this.actualizarPrecios(response);
      },
      error: (error) => {
        this.toastr.error(error.error.mensaje, 'Error');
      },
    });
  }

  actualizarPrecios(detallesActualizados: DetalleVentaResponse[]): void {
    for (const d of detallesActualizados) {
      // NUEVO (PRODUCTOS VARIOS): la respuesta de /calcular-precios contiene
      // solo productos del catálogo. Los productos varios mantienen el precio
      // que ingresó el usuario.
      if (d.tipoDetalle !== 'PRODUCTO' || d.idVariante === null) {
        continue;
      }

      // Buscar el item en el carrito por idVariante
      const item = this.carrito.find(
        (detalle) =>
          detalle.tipoDetalle === 'PRODUCTO' &&
          detalle.idVariante === d.idVariante,
      );
      // Actualizar el precio unitario del item
      if (item) {
        item.precioUnitario = d.precioUnitario;
      }
    }

    this.actualizarResumenVenta();
  }

  sumarAlCarrito(varianteVenta: VarianteVentaResponse): void {
    // Verificar si el item ya existe dentro del carrito.
    // NUEVO (PRODUCTOS VARIOS): solo se comparan productos del catálogo;
    // los productos varios siempre se agregan como líneas independientes.
    const itemExistente = this.carrito.find(
      (item) =>
        item.tipoDetalle === 'PRODUCTO' &&
        item.idVariante === varianteVenta.idVariante,
    );

    if (itemExistente) {
      // Escanear una variante que ya se encuentra en el carrito
      if (
        itemExistente.stockDisponible !== null &&
        itemExistente.cantidad < itemExistente.stockDisponible
      ) {
        itemExistente.cantidad++;
        this.contador++;
      } else {
        this.toastr.warning(
          'Alcanzaste el limite de stock',
          'Limite alcanzado',
        );
        return;
      }
    } else {
      // Agregar una variante al carrito con cantidad inicial = 1.
      // NUEVO (PRODUCTOS VARIOS): se completa el nuevo modelo de línea.
      this.carrito.push({
        key: `producto-${varianteVenta.idVariante}`,
        tipoDetalle: 'PRODUCTO',
        idVariante: varianteVenta.idVariante,
        nombreProducto: varianteVenta.nombreProducto,
        nombreVariante: varianteVenta.nombreVariante,
        codigoBarras: varianteVenta.codigoBarras,
        stockDisponible: varianteVenta.stockDisponible,
        descripcion: null,
        cantidad: 1,
        precioUnitario: varianteVenta.precioUnitario,
      });
      this.contador++;
    }
    this.limpiarBusqueda();
    this.enfocarBusqueda();
    this.consultarPrecios();
  }

  seleccionarSugerencia(varianteVenta: VarianteVentaResponse): void {
    if (varianteVenta.stockDisponible <= 0) {
      this.toastr.info('El producto no tiene stock disponible', 'Sin stock');
      return;
    }

    this.sumarAlCarrito(varianteVenta);
    this.sugerencias = [];
  }

  quitarDelCarrito(itemQuitado: ItemCarrito): void {
    // Actualiza el contador de productos en el carrito y elimina el item del carrito.
    // NUEVO (PRODUCTOS VARIOS): se elimina por la clave de línea para no
    // borrar todos los productos varios que tengan idVariante null.
    this.contador = this.contador - itemQuitado.cantidad;
    this.carrito = this.carrito.filter(
      (item) => item.key !== itemQuitado.key,
    );
    this.consultarPrecios();
  }

  aumentarCantidad(item: ItemCarrito): void {
    // NUEVO (PRODUCTOS VARIOS): el límite de stock solo aplica a productos
    // del catálogo. Un producto vario no consulta ni descuenta inventario.
    const alcanzoStock =
      item.tipoDetalle === 'PRODUCTO' &&
      item.stockDisponible !== null &&
      item.cantidad >= item.stockDisponible;

    if (alcanzoStock) {
      return;
    }

    item.cantidad++;
    this.contador++;
    this.consultarPrecios();
  }

  disminuirCantidad(item: ItemCarrito): void {
    if (item.cantidad > 1) {
      item.cantidad--;
      this.contador--;
      this.consultarPrecios();
    }
  }

  verificarDescuento(valor: number): void {
    if (valor < 0) {
      this.descuento = 0;
      this.descuentoMenorACero = true;
    } else if (valor > this.subtotalVenta) {
      this.descuentoMayorATotal = true;
    } else {
      this.descuentoMenorACero = false;
      this.descuentoMayorATotal = false;
    }

    this.actualizarResumenVenta();
  }

  calcularSubtotalVenta(): void {
    this.subtotalVenta = this.carrito.reduce((acumulador, item) => {
      return acumulador + this.calcularSubtotalItem(item);
    }, 0);
  }

  calcularSubtotalItem(item: ItemCarrito): number {
    return item.precioUnitario * item.cantidad;
  }

  actualizarResumenVenta(): void {
    this.calcularSubtotalVenta();
    this.totalVenta = this.subtotalVenta - (this.descuento ?? 0);
    this.actualizarPago();
  }

  seleccionarMedioPago(medio: 'EFECTIVO' | 'TRANSFERENCIA' | 'AMBOS'): void {
    this.medioPago = medio;

    this.actualizarPago();
  }

  actualizarMontoEfectivo(valor: number): void {
    this.montoEfectivo = this.normalizarMonto(valor);
    this.actualizarPago();
  }

  actualizarMontoTransferencia(valor: number): void {
    this.montoTransferencia = this.normalizarMonto(valor);
    this.actualizarPago();
  }

  actualizarPago(): void {
    if (this.medioPago === 'TRANSFERENCIA') {
      this.montoTransferencia = this.totalVenta;
      this.montoRecibido = this.montoTransferencia;
    } else if (this.medioPago === 'EFECTIVO') {
      this.montoRecibido = this.normalizarMonto(this.montoEfectivo ?? 0);
    } else if (this.medioPago === 'AMBOS') {
      this.montoRecibido =
        (this.montoEfectivo ?? 0) + (this.montoTransferencia ?? 0);
    } else {
      this.montoRecibido = 0;
    }

    const diferencia = this.montoRecibido - this.totalVenta;
    this.vuelto = Math.max(0, diferencia);
    this.saldoPendiente = Math.max(0, -diferencia);
  }

  // Normaliza el valor del monto recibido, asegurando que sea un número finito y no negativo
  private normalizarMonto(valor: number): number {
    return Number.isFinite(valor) ? Math.max(0, valor) : 0;
  }

  cerrarModal(): void {
    this.nuevaVenta = null;
    this.mostrarDetalleVenta = false;
    this.cancelarVenta();
  }

  /*actualizarFechaHora(): void {
    const ahora = new Date();
    const fecha = ahora.toLocaleDateString('es-AR');
    const hora = ahora.toLocaleTimeString('es-AR', {
      hour: '2-digit',
      minute: '2-digit',
    });
    this.fechaHora = `${fecha} - ${hora}`;
  }*/

  formatearMoneda(valor: number): string {
    return valor.toLocaleString('es-AR', {
      style: 'currency',
      currency: 'ARS',
    });
  }
}
