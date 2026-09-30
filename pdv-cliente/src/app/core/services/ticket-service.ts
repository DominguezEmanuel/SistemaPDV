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
  imprimirVenta(venta: VentaResponse): void {
    const ventana = window.open(
      '',
      '_blank',
      'width=450,height=700,resizable=yes,scrollbars=yes',
    );

    if (!ventana) {
      console.error('No se pudo abrir la ventana de impresión.');
      return;
    }

    const contenido = this.generarTicket(venta);

    ventana.document.title = `Venta N°-${this.formatearIdRegistro(venta.idVenta)}`;

    ventana.document.head.innerHTML = `
    <meta charset="UTF-8">
    <title>Venta_${this.formatearIdRegistro(venta.idVenta)}</title>

    <style>

          @page {
            size: 80mm auto;
            margin: 0;
          }

          * {
            box-sizing: border-box;
          }

          html,
          body {
            width: 80mm;
            margin: 0;
            padding: 0;
          }

          body {
            font-family: Arial, Helvetica, sans-serif;
            font-size: 11px;
            color: #000;
          }

          .ticket {
            width: 80mm;
            padding: 5mm 4mm;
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
            border-top: 1px dashed #000;
            margin: 7px 0;
          }

          .detalle {
            margin-bottom: 7px;
          }

          .producto {
            font-weight: bold;
            word-wrap: break-word;
          }

          .variante {
            font-size: 10px;
            margin-top: 2px;
          }

          .detalle-linea {
            display: flex;
            justify-content: space-between;
            margin-top: 2px;
          }

          .totales {
            margin-top: 5px;
          }

          .total {
            font-size: 15px;
            font-weight: bold;
            margin-top: 5px;
          }

          .pago {
            display: flex;
            justify-content: space-between;
            margin: 3px 0;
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
    `;

    ventana.document.body.innerHTML = contenido;

    ventana.document.body.style.margin = '0';
    ventana.document.body.style.padding = '0';

    setTimeout(() => {
      ventana.focus();
      ventana.print();
    }, 500);

    ventana.addEventListener('afterprint', () => {
      ventana.close();
    });
  }

  private generarTicket(venta: VentaResponse): string {
    const detalles = venta.detalles
      .map((detalle) => this.generarDetalle(detalle))
      .join('');

    const pagos = venta.pagos.map((pago) => this.generarPago(pago)).join('');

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

        </div>
    `;
  }

  private generarEncabezado(venta: VentaResponse): string {
    //const fecha = new Date(venta.fechaHora);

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
          Fecha: ${this.generarFecha()}
        </div>

        <div class="info-header">
          Propietario: Romina del Valle Albornoz
        </div>

      </div>
    `;
  }

  private generarDetalle(detalle: DetalleVentaResponse): string {
    const nombreProducto = detalle.nombreProducto;

    const variante = detalle.nombreVariante;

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
    return `
      <div class="totales">

        <div class="detalle-linea">
          <span>Subtotal</span>
          <span>
            ${this.formatearMoneda(venta.subtotal)}
          </span>
        </div>

        <div class="detalle-linea">
          <span>Descuento</span>
          <span>
            - ${this.formatearMoneda(venta.descuento)}
          </span>
        </div>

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
          ${this.formatearTipoPago(pago.medioPago)}
        </span>

        <span>
          ${this.formatearMoneda(pago.importe)}
        </span>

      </div>
    `;
  }

  private formatearIdRegistro(id: number): string {
    return `V-${id.toString().padStart(6, '0')}`;
  }

  private formatearTipoPago(tipo: string): string {
    switch (tipo) {
      case 'EFECTIVO':
        return 'Efectivo';

      case 'TRANSFERENCIA':
        return 'Transferencia';

      default:
        return tipo;
    }
  }

  private formatearMoneda(valor: number): string {
    return new Intl.NumberFormat('es-AR', {
      style: 'currency',
      currency: 'ARS',
      minimumFractionDigits: 2,
    }).format(valor);
  }

  private generarFecha(): string {
    return new Intl.DateTimeFormat('es-AR', {
      dateStyle: 'short',
      timeStyle: 'short',
    }).format(new Date());
  }

  private escapeHtml(valor: string): string {
    return valor
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }
}
