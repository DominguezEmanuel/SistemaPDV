import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
// Models
import { VentaResponse } from '../../../models/Venta';
// Services
import { TicketService } from '../../../core/services/ticket-service';

@Component({
  selector: 'app-venta-info',
  imports: [CommonModule],
  templateUrl: './venta-info.html',
  styleUrl: './venta-info.css',
})
export class VentaInfo {
  // Variables de entrada/salida del componente
  @Input() venta: VentaResponse | null = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();

  constructor(private ticketService: TicketService) {}

  imprimirComprobante(): void {
    if (!this.venta) {
      return;
    }

    this.ticketService.imprimirVenta(this.venta);
    this.cerrarModal();
  }

  cerrarModal(): void {
    this.cerrar.emit();
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }

  formatearMoneda(valor: number): string {
    return valor.toLocaleString('es-AR', {
      style: 'currency',
      currency: 'ARS',
    });
  }

  formatearIdRegistro(id: number): string {
    return `V-${id.toString().padStart(6, '0')}`;
  }

  obtenerMedioPago(): string {
    const medios = new Set(
      (this.venta?.pagos ?? []).map((pago) => pago.medioPago.toUpperCase()),
    );
    const efectivo = medios.has('EFECTIVO');
    const transferencia = medios.has('TRANSFERENCIA');

    if (efectivo && transferencia) {
      return 'Efectivo - Transferencia';
    }

    if (efectivo) {
      return 'Efectivo';
    }

    if (transferencia) {
      return 'Transferencia';
    }

    return '-';
  }
}
