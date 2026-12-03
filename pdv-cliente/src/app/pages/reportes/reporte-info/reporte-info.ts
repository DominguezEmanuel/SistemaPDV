import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
// Models
import { VentaResponse } from '../../../models/Venta';
@Component({
  selector: 'app-reporte-info',
  imports: [CommonModule],
  templateUrl: './reporte-info.html',
  styleUrl: './reporte-info.css',
})
export class ReporteInfo {
  // Variables de entrada/salida del componente
  @Input() detalleVenta: VentaResponse | null = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();

  constructor() {}

  /**
   * UTILIDADES
   */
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

  capitalizar(t: string): string {
    if (!t) {
      return '';
    }
    return t.charAt(0).toUpperCase() + t.slice(1).toLowerCase();
  }

  formatearVariante(nombreVariante: string | null | undefined): string {
    if (!nombreVariante) {
      return '-';
    }

    return nombreVariante === 'Unica' ? '-' : nombreVariante;
  }

  cerrarModal(): void {
    this.detalleVenta = null;
    this.cerrar.emit();
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }
}
