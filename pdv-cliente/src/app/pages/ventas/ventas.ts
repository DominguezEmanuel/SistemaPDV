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
import { Auth } from '../../core/services/auth';
import { AlertService } from '../../core/services/alert-service';
import { CajaService } from '../../core/services/caja-service';
// Models
import {
  DetalleVentaResponse,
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
import { interval, Subscription, debounceTime } from 'rxjs';

interface ItemCarrito extends VarianteVentaResponse {
  cantidad: number;
}

@Component({
  selector: 'app-ventas',
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    VentaInfo,
    RouterLink,
  ],
  templateUrl: './ventas.html',
  styleUrl: './ventas.css',
})
export class Ventas implements OnInit, OnDestroy, AfterViewInit {
  // Estructuras utilizadas del componente
  canales: CanalResponse[] = [];
  idCanalVenta: number | null = null;
  busquedaControl = new FormControl('');
  //fechaHora!: string;
  //nombreUsuario!: string;
  carrito: ItemCarrito[] = [];
  sugerencias: VarianteVentaResponse[] = [];
  //venta: VentaRequest | null = null;
  //busquedaVacia: boolean = false;
  // Resumen de venta
  contador: number = 0;
  subtotalVenta: number = 0;
  totalVenta: number = 0;
  descuento: number | null = null;
  // Variables para mostrar el modal de detalle de venta
  nuevaVenta: VentaResponse | null = null;
  mostrarDetalleVenta: boolean = false;
  // Variable para almacenar la solicitud de cálculo de precios
  //solicitudCalculo: CalculoPreciosRequest | null = null;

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

  // Variable de subscripción
  private intervalSubscription?: Subscription;

  ngOnInit(): void {
    this.cargarCanalesVenta();
    this.obtenerCajaAbierta();
    //this.obtenerNombreUsuarioLogueado();
    //this.actualizarFechaHora();
    /*this.intervalSubscription = interval(30000).subscribe(() => {
      this.actualizarFechaHora();
    });*/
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
    private authService: Auth,
    private cajaService: CajaService,
  ) {}

  obtenerCajaAbierta(): void {
    this.cajaService.obtenerCajaAbierta().subscribe({
      next: (response) => {
        this.cajaAbierta = response;
        this.cajaVerificada = true;
      },
      error: (error) => {
        this.cajaAbierta = null;
        this.cajaVerificada = true;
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

  /*private obtenerNombreUsuarioLogueado(): void {
    const nombre = this.authService.getUserLogued()?.nombre ?? '';
    const apellido = this.authService.getUserLogued()?.apellido ?? '';
    this.nombreUsuario = `${nombre} ${apellido}`;
  }*/

  buscarVariantesParaVenta(): void {
    const busqueda = this.busquedaControl.value?.trim() ?? '';

    // Evita realizar la búsqueda si la longitud de la cadena es menor a 5 caracteres
    if (busqueda.length < 5) {
      return;
    }

    if (this.idCanalVenta === null) {
      this.toastr.error(
        'Seleccioná un canal de venta y buscá un producto',
        'Error',
      );
      return;
    }

    //this.sugerencias = [];
    //this.busquedaVacia = false;

    this.ventaService
      .obtenerVarianteParaVenta(busqueda, this.idCanalVenta)
      .subscribe({
        next: (response) => {
          if (response.length === 0) {
            this.toastr.info(
              'No se encontraron productos que coincidan con la búsqueda.',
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

    const request = this.crearVenta();

    if (request === null) {
      this.toastr.error('Error al crear la venta', 'Error');
      return;
    }

    this.ventaService.registrarVenta(request).subscribe({
      next: (response) => {
        // Envía la venta registrada a 'VentaInfo' para mostrar el detalle de la venta
        this.nuevaVenta = response;
        this.mostrarDetalleVenta = true;
      },
      error: (error) => {
        this.toastr.error(error.error.mensaje, 'Error');
      },
    });
  }

  validarVenta(): void {
    if (this.carrito.length === 0) {
      this.toastr.error('Agregá al menos un producto a la venta', 'Error');
      return;
    }

    if (this.medioPago === '') {
      this.toastr.error('Seleccioná un medio de pago', 'Error');
      return;
    }

    // Si el total de la venta es mayor al monto recibido
    if (this.totalVenta > this.montoRecibido) {
      this.toastr.error(
        'El monto recibido es menor al total de la venta',
        'Error',
      );
      return;
    }

    if (this.medioPago === 'EFECTIVO') {
      // Si no se proporciona monto en efectivo
      if (this.montoEfectivo == null) {
        this.toastr.error('El monto en efectivo es inválido', 'Error');
        return;
      }
    }

    if (this.medioPago === 'AMBOS') {
      const sumaPagos =
        ((this.montoEfectivo ?? 0) - this.vuelto) +
        (this.montoTransferencia ?? 0);
      if (sumaPagos !== this.totalVenta) {
        this.toastr.error(
          'La suma de efectivo + transferencia debe ser igual al total',
          'Error',
        );
        return;
      }
    }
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

    console.log('Request venta: ', requestVenta);

    return requestVenta;
  }

  crearDetalles(): DetalleVentaRequest[] {
    const detalles: DetalleVentaRequest[] = [];

    for (const c of this.carrito) {
      const nuevoDetalle: DetalleVentaRequest = {
        idVariante: c.idVariante,
        cantidad: c.cantidad,
      };

      detalles.push(nuevoDetalle);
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
      console.log('Vuelto: $', this.vuelto);
      console.log('Efectivo: $', this.montoEfectivo);
      console.log('Transferencia: $', this.montoTransferencia);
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
    //this.venta = null;
    this.medioPago = '';
    this.descuentoMayorATotal = false;
    this.descuentoMenorACero = false;
    this.montoEfectivo = null;
    this.montoTransferencia = null;
    this.montoRecibido = 0;
    this.vuelto = 0;
    this.saldoPendiente = 0;
    this.limpiarBusqueda();
    this.enfocarBusqueda();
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

    const requestCalculoPrecios: CalculoPreciosRequest = {
      idCanalVenta: this.idCanalVenta,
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
      // Buscar el item en el carrito por idVariante
      const item = this.carrito.find(
        (detalle) => detalle.idVariante === d.idVariante,
      );
      // Actualizar el precio unitario del item
      if (item) {
        item.precioUnitario = d.precioUnitario;
      }
    }

    this.actualizarResumenVenta();
  }

  sumarAlCarrito(varianteVenta: VarianteVentaResponse): void {
    // Verificar si el item ya existe dentro del carrito
    const itemExistente = this.carrito.find(
      (item) => item.idVariante === varianteVenta.idVariante,
    );

    if (itemExistente) {
      // Escanear una variante que ya se encuentra en el carrito
      if (itemExistente.cantidad < itemExistente.stockDisponible) {
        itemExistente.cantidad++;
        this.contador++;
      } else {
        this.toastr.info('Alcanzaste el limite de stock', 'Limite alcanzado');
        return;
      }
    } else {
      // Agregar una variante al carrito con cantidad inicial = 1
      this.carrito.push({ ...varianteVenta, cantidad: 1 });
      this.contador++;
    }
    this.limpiarBusqueda();
    this.enfocarBusqueda();
    this.consultarPrecios();
    //this.actualizarResumenVenta();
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
    // Actualiza el contador de productos en el carrito y elimina el item del carrito
    this.contador = this.contador - itemQuitado.cantidad;
    this.carrito = this.carrito.filter(
      (item) => item.idVariante !== itemQuitado.idVariante,
    );
    this.consultarPrecios();
    //this.actualizarResumenVenta();
  }

  aumentarCantidad(item: ItemCarrito): void {
    if (item.cantidad < item.stockDisponible) {
      item.cantidad++;
      this.contador++;
      this.consultarPrecios();
      //this.actualizarResumenVenta();
    }
  }

  disminuirCantidad(item: ItemCarrito): void {
    if (item.cantidad > 1) {
      item.cantidad--;
      this.contador--;
      this.consultarPrecios();
      //this.actualizarResumenVenta();
    }
  }

  verificarDescuento(valor: number): void {
    //this.calcularSubtotalVenta();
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

    /*if (medio === 'AMBOS' || medio === 'EFECTIVO') {
      this.montoEfectivo = null;
      this.montoTransferencia = null;
    }*/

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
      //this.montoEfectivo = this.totalVenta;
      this.montoRecibido = this.normalizarMonto(this.montoEfectivo ?? 0);
    } else if (this.medioPago === 'AMBOS') {
      //this.montoEfectivo = this.montoEfectivo;
      /*this.montoTransferencia = this.normalizarMonto(
        this.montoTransferencia ?? 0,
      );*/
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
