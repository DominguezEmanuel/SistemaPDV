import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { ToastrService } from 'ngx-toastr';
// Models
import { VentaResponse } from '../../../models/Venta';
// Services
import { PrintService } from '../../../core/services/print-service';

@Component({
  selector: 'app-venta-info',
  imports: [CommonModule],
  templateUrl: './venta-info.html',
  styleUrl: './venta-info.css',
})
export class VentaInfo implements OnChanges {
  // Variables de entrada/salida del componente
  @Input() venta: VentaResponse | null = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();

  imprimiendo = false;

  // [EXPORTAR COMO PDF] Estado de la exportación y ruta del último PDF generado.
  exportandoPdf = false;
  rutaPdfExportado: string | null = null;

  constructor(
    private printService: PrintService,
    private toastr: ToastrService,
  ) {}

  // [EXPORTAR COMO PDF] Limpia la confirmación al abrir el modal para otra venta.
  ngOnChanges(cambios: SimpleChanges): void {
    if (cambios['visible'] || cambios['venta']) {
      this.rutaPdfExportado = null;
    }
  }

  async imprimirComprobante(): Promise<void> {
    // [EXPORTAR COMO PDF] No imprimir mientras hay una exportación en curso.
    if (!this.venta || this.imprimiendo || this.exportandoPdf) {
      return;
    }

    this.imprimiendo = true;

    try {
      await this.printService.imprimir(this.venta);
      this.cerrarModal();
    } catch (error) {
      this.toastr.error(this.obtenerMensajeError(error), 'Error de impresión');
    } finally {
      this.imprimiendo = false;
    }
  }

  // [EXPORTAR COMO PDF] Exporta el ticket a PDF y mantiene el modal abierto
  // mostrando la ruta del archivo guardado.
  async exportarPdf(): Promise<void> {
    if (!this.venta || this.exportandoPdf || this.imprimiendo) {
      return;
    }

    const ventaExportada = this.venta;
    this.exportandoPdf = true;
    this.rutaPdfExportado = null;

    try {
      const resultado = await this.printService.exportarPdf(ventaExportada);

      // [EXPORTAR COMO PDF] Si el modal se cerró o cambió de venta durante la
      // exportación, no dejar una confirmación vieja para la próxima venta.
      if (this.visible && this.venta === ventaExportada) {
        this.rutaPdfExportado = resultado.ruta;
      }

      this.toastr.success(
        `PDF guardado en ${resultado.ruta}`,
        'PDF exportado',
      );
    } catch (error) {
      this.toastr.error(
        this.obtenerMensajeError(
          error,
          'No se pudo exportar el ticket a PDF.',
        ),
        'Error al exportar PDF',
      );
    } finally {
      this.exportandoPdf = false;
    }
  }

  // [EXPORTAR COMO PDF] Se agrega mensaje por defecto configurable.
  private obtenerMensajeError(
    error: unknown,
    mensajePorDefecto = 'No se pudo imprimir el ticket.',
  ): string {
    return error instanceof Error ? error.message : mensajePorDefecto;
  }

  cerrarModal(): void {
    // [EXPORTAR COMO PDF] Limpia la confirmación al cerrar el modal.
    this.rutaPdfExportado = null;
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
