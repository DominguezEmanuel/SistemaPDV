import { Injectable } from '@angular/core';
import {
  DetalleVentaResponse,
  PagoResponse,
  VentaResponse,
} from '../../models/Venta';

@Injectable({
  providedIn: 'root',
})
export class TicketService {
  private readonly formateadorMoneda = new Intl.NumberFormat('es-AR', {
    style: 'currency',
    currency: 'ARS',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });

  /**
   * Genera el documento HTML completo del ticket, listo para imprimir.
   * El tamaño de página lo define el proceso de impresión (Electron o navegador).
   */
  generarHtml(venta: VentaResponse): string {
    return `<!DOCTYPE html>
<html lang="es">
<head>
  <meta charset="UTF-8">
  <title>Venta_${this.formatearIdRegistro(venta.idVenta)}</title>
  <style>
    @page {
      margin: 0;
    }

    * {
      box-sizing: border-box;
    }

    html,
    body {
      margin: 0;
      padding: 0;
      background: #ffffff;
    }

    body {
      width: 72mm;
      margin: 0 auto;
      font-family: Arial, Helvetica, sans-serif;
      font-size: 11px;
      line-height: 1.25;
      color: #000000;
    }

    .ticket {
      width: 72mm;
      padding: 5mm 0 10mm;
    }

    .centrado {
      text-align: center;
    }

    .derecha {
      text-align: right;
    }

    .izquierda {
      text-align: left;
    }

    .negrita {
      font-weight: bold;
    }

    .comercio {
      font-size: 24px;
      margin-bottom: 3px;
    }

    .titulo {
      font-size: 13px;
      font-weight: bold;
      margin: 8px 0;
    }

    .info {
      margin-bottom: 8px;
    }

    .info-header {
      margin-top: 4px;
    }

    .separador {
      border-top: 1px dashed #000000;
      margin: 7px 0;
    }

    .detalle {
      margin-bottom: 7px;
      break-inside: avoid;
    }

    .producto {
      font-weight: bold;
      overflow-wrap: anywhere;
    }

    .variante {
      font-size: 10px;
      margin-top: 2px;
    }

    .detalle-linea {
      display: flex;
      justify-content: space-between;
      gap: 8px;
      margin-top: 2px;
    }

    .totales {
      margin-top: 5px;
      break-inside: avoid;
    }

    .total {
      font-size: 15px;
      font-weight: bold;
      margin-top: 5px;
    }

    .pago {
      display: flex;
      justify-content: space-between;
      gap: 8px;
      margin: 3px 0;
      break-inside: avoid;
    }

    .gracias {
      margin-top: 15px;
      text-align: center;
      font-weight: bold;
    }

    .pie {
      margin-top: 5px;
      text-align: center;
      font-size: 9px;
    }
  </style>
</head>
<body>
  ${this.generarTicket(venta)}
</body>
</html>`;
  }

  /**
   * Ticket de muestra para validar la configuración de impresión.
   */
  generarHtmlPrueba(): string {
    const venta: VentaResponse = {
      idVenta: 999999,
      fechaHora: this.generarFecha(),
      subtotal: 4500,
      descuento: 0,
      total: 4500,
      estado: 'COMPLETADA',
      detalles: [
        {
          idDetalleVenta: 1,
          tipoDetalle: 'PRODUCTO',
          descripcion: null,
          idVariante: 1,
          nombreVariante: 'Presentación de prueba',
          nombreProducto: 'Producto de prueba',
          cantidad: 2,
          precioUnitario: 1000,
          subtotal: 2000,
        },
        {
          idDetalleVenta: 2,
          tipoDetalle: 'PRODUCTO',
          descripcion: null,
          idVariante: 2,
          nombreVariante: 'Otra presentación',
          nombreProducto: 'Segundo producto de prueba',
          cantidad: 1,
          precioUnitario: 500,
          subtotal: 500,
        },
        {
          idDetalleVenta: 3,
          tipoDetalle: 'PRODUCTO_VARIO',
          descripcion: 'Servicio de prueba',
          idVariante: null,
          nombreVariante: null,
          nombreProducto: 'Servicio de prueba',
          cantidad: 1,
          precioUnitario: 1500,
          subtotal: 1500,
        },
        {
          idDetalleVenta: 4,
          tipoDetalle: 'PRODUCTO_VARIO',
          descripcion: null,
          idVariante: null,
          nombreVariante: null,
          nombreProducto: 'PRODUCTO VARIO',
          cantidad: 1,
          precioUnitario: 500,
          subtotal: 500,
        },
      ],
      pagos: [
        {
          idPago: 1,
          medioPago: 'EFECTIVO',
          importe: 4500,
        },
      ],
    };

    return this.generarHtml(venta);
  }

  private generarTicket(venta: VentaResponse): string {
    const detalles = (venta.detalles ?? [])
      .map((detalle) => this.generarDetalle(detalle))
      .join('');

    const pagos = (venta.pagos ?? [])
      .map((pago) => this.generarPago(pago))
      .join('');

    return `
        <div class="ticket">

          ${this.generarEncabezado(venta)}

          <div class="separador"></div>

          ${detalles}

          <div class="separador"></div>

          ${this.generarTotales(venta)}

          <div class="separador"></div>

          <div class="negrita">
            MEDIOS DE PAGO
          </div>

          ${pagos}

          <div class="separador"></div>

          <div class="gracias">
            ¡Gracias por su compra!
          </div>

          <div class="pie">
            Documento no válido como factura
          </div>

        </div>
    `;
  }

  private generarEncabezado(venta: VentaResponse): string {
    return `
      <div class="centrado">

        <div class="comercio">
          Romi Insumos
        </div>

        <div>
          Comprobante de venta
        </div>

      </div>

      <div class="info">

        <div class="info-header">
          Venta N°: ${this.formatearIdRegistro(venta.idVenta)}
        </div>

        <div class="info-header">
          Fecha: ${this.formatearFechaVenta(venta.fechaHora)}
        </div>

        <div class="info-header">
          Propietario: Romina del Valle Albornoz
        </div>

      </div>
    `;
  }

  private generarDetalle(detalle: DetalleVentaResponse): string {
    const nombreProducto =
      detalle.nombreProducto?.trim() ||
      detalle.descripcion?.trim() ||
      (detalle.tipoDetalle === 'PRODUCTO_VARIO' ? 'PRODUCTO VARIO' : '');

    const variante =
      detalle.tipoDetalle === 'PRODUCTO_VARIO' ? null : detalle.nombreVariante;

    const cantidad = detalle.cantidad;

    const precioUnitario = this.formatearMoneda(detalle.precioUnitario);

    const subtotal = this.formatearMoneda(detalle.subtotal);

    return `
      <div class="detalle">

        <div class="producto">
          ${this.escapeHtml(nombreProducto)}
        </div>

        ${
          variante
            ? `<div class="variante">
                ${this.escapeHtml(variante)}
              </div>`
            : ''
        }

        <div class="detalle-linea">

          <span>
            ${cantidad} x ${precioUnitario}
          </span>

          <span class="negrita">
            ${subtotal}
          </span>

        </div>

      </div>
    `;
  }

  private generarTotales(venta: VentaResponse): string {
    const descuento = Number(venta.descuento ?? 0);

    const lineaDescuento =
      descuento > 0
        ? `
        <div class="detalle-linea">
          <span>Descuento</span>
          <span>
            - ${this.formatearMoneda(descuento)}
          </span>
        </div>
      `
        : '';

    return `
      <div class="totales">

        <div class="detalle-linea">
          <span>Subtotal</span>
          <span>
            ${this.formatearMoneda(venta.subtotal)}
          </span>
        </div>

        ${lineaDescuento}

        <div class="detalle-linea total">
          <span>TOTAL</span>
          <span>
            ${this.formatearMoneda(venta.total)}
          </span>
        </div>

      </div>
    `;
  }

  private generarPago(pago: PagoResponse): string {
    return `
      <div class="pago">

        <span>
          ${this.escapeHtml(this.formatearTipoPago(pago.medioPago))}
        </span>

        <span>
          ${this.formatearMoneda(pago.importe)}
        </span>

      </div>
    `;
  }

  private formatearIdRegistro(id: number): string {
    const numero = Number.isFinite(id) ? id : 0;

    return `V-${numero.toString().padStart(6, '0')}`;
  }

  private formatearTipoPago(tipo: string | null | undefined): string {
    switch (tipo) {
      case 'EFECTIVO':
        return 'Efectivo';

      case 'TRANSFERENCIA':
        return 'Transferencia';

      default:
        return tipo ? String(tipo) : '-';
    }
  }

  private formatearMoneda(valor: number | null | undefined): string {
    return this.formateadorMoneda.format(Number(valor ?? 0));
  }

  private generarFecha(): string {
    return this.formatearFecha(new Date());
  }

  /**
   * Formatea la fecha de la venta con el mismo formato que generarFecha().
   * El backend envía fechaHora como "dd/MM - hh:mm a", por lo que se parsea
   * ese formato antes de reformatearlo. Si no se puede interpretar, se usa
   * la fecha actual.
   */
  private formatearFechaVenta(fechaHora: string | null | undefined): string {
    const fecha = this.parsearFechaVenta(fechaHora);

    return this.formatearFecha(fecha ?? new Date());
  }

  private parsearFechaVenta(fechaHora: string | null | undefined): Date | null {
    const texto = String(fechaHora ?? '').trim();

    if (!texto) {
      return null;
    }

    // Si ya viene en un formato parseable (por ejemplo ISO), se usa directo.
    const directa = new Date(texto);

    if (!Number.isNaN(directa.getTime())) {
      return directa;
    }

    // Formato del backend: "dd/MM - hh:mm a" (p. ej. "03/12 - 10:30 a. m.").
    const coincidencia = texto.match(
      /^(\d{1,2})\/(\d{1,2})\s*-\s*(\d{1,2}):(\d{2})\s*([ap])\.?\s*m?\.?$/i,
    );

    if (!coincidencia) {
      return null;
    }

    const [, dia, mes, horas12, minutos, meridiano] = coincidencia;

    let horas = Number(horas12) % 12;

    if (meridiano.toLowerCase() === 'p') {
      horas += 12;
    }

    const fecha = new Date(
      new Date().getFullYear(),
      Number(mes) - 1,
      Number(dia),
      horas,
      Number(minutos),
    );

    return Number.isNaN(fecha.getTime()) ? null : fecha;
  }

  private formatearFecha(fecha: Date): string {
    return new Intl.DateTimeFormat('es-AR', {
      dateStyle: 'short',
      timeStyle: 'short',
    }).format(fecha);
  }

  private escapeHtml(valor: string | null | undefined): string {
    return String(valor ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }
}
