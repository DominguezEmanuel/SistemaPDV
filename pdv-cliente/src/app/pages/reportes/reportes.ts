import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
// Models
import { ReporteVentasResponse } from '../../models/Reporte';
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
   * Utilidades
   */
  capitalizar(t: string): string {
    return t.charAt(0).toUpperCase() + t.slice(1);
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

  esTabActiva(tab: string): boolean {
    return this.tabActiva === tab;
  }

  seleccionarTab(
    tabSeleccionada: 'reporteVentas' | 'rankingProductos' | 'alertaStock',
  ): void {
    this.tabActiva = tabSeleccionada;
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
