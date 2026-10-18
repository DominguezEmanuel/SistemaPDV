import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
// Models
import { RankingResponse, ReporteVentasResponse } from '../../models/Reporte';
// Services
import { ReporteService } from '../../core/services/reporte-service';
import { ToastrService } from 'ngx-toastr';
import {
  DetalleVentaResponse,
  PagoResponse,
  VentaResponse,
} from '../../models/Venta';
// Components
import { ReporteInfo } from './reporte-info/reporte-info';
import { StockResponse } from '../../models/Stock';

@Component({
  selector: 'app-reportes',
  imports: [CommonModule, ReporteInfo],
  templateUrl: './reportes.html',
  styleUrl: './reportes.css',
})
export class Reportes implements OnInit {
  // Variables utilizadas en el componente
  tabActiva: 'reporteVentas' | 'rankingProductos' | 'alertaStock' =
    'reporteVentas';
  modoVentas: 'hoy' | 'dia' = 'hoy';
  hoy = new Date();
  fechaMaxima = this.formatearFecha(this.hoy);
  fechaStr = this.formatearFecha(this.hoy);
  fechaCompleta = this.obtenerFechaLarga(this.hoy);
  reporteVentas: ReporteVentasResponse | null = null;
  ventas: VentaResponse[] = [];
  // Variables : modal de detalle de venta
  detalleVentaVisible: boolean = false;
  detalleVenta: VentaResponse | null = null;
  // Sección ranking
  rankingProductos: RankingResponse | null = null;
  periodo: 'SIETE_DIAS' | 'DOS_SEMANAS' | 'ULTIMO_MES' = 'SIETE_DIAS';
  // Los inicializa en null
  private periodoRankingConsultado:
    | 'SIETE_DIAS'
    | 'DOS_SEMANAS'
    | 'ULTIMO_MES'
    | null = null;
  private periodoRankingPendiente:
    | 'SIETE_DIAS'
    | 'DOS_SEMANAS'
    | 'ULTIMO_MES'
    | null = null;
  // Sección alertas de stock
  alertasStock: StockResponse[] | null = null;
  registrosConStockBajo: number = 0;
  registrosSinStock: number = 0;
  filtroStock: 'todos' | 'sin' | 'bajo' = 'todos';
  alertasCargando = false;

  ngOnInit(): void {
    this.obtenerVentasDia();
  }

  constructor(
    private reporteService: ReporteService,
    private toastr: ToastrService,
  ) {}

  /**
   * Sección Reporte de Ventas realizadas
   */
  obtenerVentasDia(fecha: string = this.fechaStr): void {
    this.fechaStr = fecha;
    this.fechaCompleta = this.obtenerFechaLarga(new Date(`${fecha}T00:00:00`));
    this.reporteVentas = null;
    this.ventas = [];

    this.reporteService.consultarVentasDia(fecha).subscribe({
      next: (response) => {
        this.reporteVentas = response;
        this.ventas = response.ventas;
      },
      error: (error) => {
        this.toastr.error('Error al obtener las ventas del día', 'Error');
      },
    });
  }

  verDetallesVenta(detalleVenta: VentaResponse): void {
    this.detalleVentaVisible = true;
    this.detalleVenta = detalleVenta;
  }

  cerrarModal(): void {
    this.detalleVentaVisible = false;
    this.detalleVenta = null;
  }

  seleccionarModoVentas(modo: 'hoy' | 'dia'): void {
    this.modoVentas = modo;
    const fecha =
      modo === 'hoy'
        ? this.hoy
        : new Date(
            this.hoy.getFullYear(),
            this.hoy.getMonth(),
            this.hoy.getDate() - 1,
          );
    this.obtenerVentasDia(this.formatearFecha(fecha));
  }

  seleccionarFecha(event: Event): void {
    const input = event.target;
    if (!(input instanceof HTMLInputElement)) {
      return;
    }

    if (!input.value || input.value > this.fechaMaxima) {
      input.value = this.fechaStr;
      this.toastr.warning(
        'Seleccioná una fecha que no sea posterior a hoy',
        'Fecha inválida',
      );
      return;
    }

    this.obtenerVentasDia(input.value);
  }

  obtenerCantidadUnidades(detalles: DetalleVentaResponse[]): number {
    let suma = 0;
    detalles.forEach((d) => {
      suma += d.cantidad;
    });
    return suma;
  }

  obtenerMedioPago(pagos: PagoResponse[]): string {
    const medios = new Set(pagos.map((pago) => pago.medioPago.toUpperCase()));
    const efectivo = medios.has('EFECTIVO');
    const transferencia = medios.has('TRANSFERENCIA');

    if (efectivo && transferencia) {
      return 'Efectivo + Transferencia';
    }

    if (efectivo) {
      return 'Efectivo';
    }

    if (transferencia) {
      return 'Transferencia';
    }

    return '-';
  }

  /**
   * Sección Ranking de Productos
   */
  consultarRanking(): void {
    const periodoSolicitado = this.periodo;
    this.periodoRankingPendiente = periodoSolicitado;

    this.reporteService.consultarRankingProductos(this.periodo).subscribe({
      next: (response) => {
        console.log('Ranking: ', response);
        if (this.periodoRankingPendiente === periodoSolicitado) {
          this.periodoRankingPendiente = null;
        }
        if (this.periodo === periodoSolicitado) {
          this.rankingProductos = response;
          this.periodoRankingConsultado = periodoSolicitado;
        }
      },
      error: (error) => {
        if (this.periodoRankingPendiente === periodoSolicitado) {
          this.periodoRankingPendiente = null;
        }
        if (this.periodo === periodoSolicitado) {
          this.toastr.error(
            'Error al obtener el ranking de productos',
            'Error',
          );
        }
      },
    });
  }

  seleccionarPeriodo(
    periodo: 'SIETE_DIAS' | 'DOS_SEMANAS' | 'ULTIMO_MES',
  ): void {
    this.periodo = periodo;
    if (
      (this.periodoRankingConsultado !== periodo ||
        this.rankingProductos === null) &&
      this.periodoRankingPendiente !== periodo
    ) {
      this.rankingProductos = null;
      this.consultarRanking();
    }
  }

  /**
   * Sección Alertas de Stock
   */
  consultarAlertasStock(): void {
    if (this.alertasStock !== null || this.alertasCargando) {
      return;
    }

    this.alertasCargando = true;
    this.reporteService.consultarAlertasStock().subscribe({
      next: (response) => {
        console.log('Alertas: ', response);
        this.alertasStock = response;
        this.registrosConStockBajo = response.filter(
          (a) => a.estado === 'STOCK_BAJO',
        ).length;
        this.registrosSinStock = response.filter(
          (a) => a.estado === 'SIN_STOCK',
        ).length;
        this.alertasCargando = false;
      },
      error: (error) => {
        this.alertasCargando = false;
        this.toastr.error('Error al obtener los registros de stock', 'Error');
      },
    });
  }

  cambiarFiltro(filtro: 'todos' | 'sin' | 'bajo'): void {
    this.filtroStock = filtro;
  }

  get alertasFiltradas(): StockResponse[] {
    const alertas = this.alertasStock ?? [];
    if (this.filtroStock === 'bajo') {
      return alertas.filter((a) => a.estado === 'STOCK_BAJO');
    }

    if (this.filtroStock === 'sin') {
      return alertas.filter((a) => a.estado === 'SIN_STOCK');
    }

    return alertas;
  }

  get cantidadAlertas(): number {
    return this.alertasStock?.length ?? 0;
  }

  /**
   * Utilidades
   */
  capitalizar(t: string): string {
    if (!t) {
      return '';
    }
    return t.charAt(0).toUpperCase() + t.slice(1).toLowerCase();
  }

  obtenerFechaLarga(d: Date): string {
    return this.capitalizar(
      d.toLocaleDateString('es-AR', {
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        year: 'numeric',
      }),
    );
  }

  // Devuelve la fecha en formato yyyy-MM-dd
  formatearFecha(d: Date): string {
    return (
      d.getFullYear() +
      '-' +
      String(d.getMonth() + 1).padStart(2, '0') +
      '-' +
      String(d.getDate()).padStart(2, '0')
    );
  }

  seleccionarTab(
    tabSeleccionada: 'reporteVentas' | 'rankingProductos' | 'alertaStock',
  ): void {
    this.tabActiva = tabSeleccionada;

    if (
      tabSeleccionada === 'rankingProductos' &&
      this.periodoRankingConsultado !== this.periodo &&
      this.periodoRankingPendiente !== this.periodo
    ) {
      this.consultarRanking();
    }

    if (tabSeleccionada === 'alertaStock') {
      this.consultarAlertasStock();
    }
  }

  formatearIdRegistro(id: number): string {
    return `V-${id.toString().padStart(6, '0')}`;
  }

  formatearMoneda(valor: number | null): string {
    if (!valor) {
      return '0';
    }
    return valor.toLocaleString('es-AR', {
      style: 'currency',
      currency: 'ARS',
    });
  }
}
