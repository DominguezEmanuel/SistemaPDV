import { Injectable } from '@angular/core';
import { VentaResponse } from '../../models/Venta';
import {
  ConfigImpresion,
  ElectronAPI,
  ImpresoraInfo,
} from '../../models/Impresion';
import { TicketService } from './ticket-service';

const CONFIG_IMPRESION_POR_DEFECTO: ConfigImpresion = {
  impresora: '',
  ajustarAlContenido: true,
};

@Injectable({
  providedIn: 'root',
})
export class PrintService {
  constructor(private ticketService: TicketService) {}

  get electronDisponible(): boolean {
    return !!this.api;
  }

  private get api(): ElectronAPI | undefined {
    return typeof window !== 'undefined' ? window.electronAPI : undefined;
  }

  async obtenerConfig(): Promise<ConfigImpresion> {
    const api = this.api;

    if (!api) {
      return { ...CONFIG_IMPRESION_POR_DEFECTO };
    }

    try {
      const config = await api.obtenerConfigImpresion();
      return { ...CONFIG_IMPRESION_POR_DEFECTO, ...config };
    } catch {
      return { ...CONFIG_IMPRESION_POR_DEFECTO };
    }
  }

  async guardarConfig(config: ConfigImpresion): Promise<ConfigImpresion> {
    const api = this.api;

    if (!api) {
      return { ...config };
    }

    return api.guardarConfigImpresion(config);
  }

  async listarImpresoras(): Promise<ImpresoraInfo[]> {
    const api = this.api;

    if (!api) {
      return [];
    }

    try {
      return await api.listarImpresoras();
    } catch {
      return [];
    }
  }

  async imprimir(venta: VentaResponse): Promise<void> {
    const html = this.ticketService.generarHtml(venta);
    await this.enviarAImprimir(html);
  }

  async imprimirPrueba(): Promise<void> {
    const html = this.ticketService.generarHtmlPrueba();
    await this.enviarAImprimir(html);
  }

  private async enviarAImprimir(html: string): Promise<void> {
    const api = this.api;

    if (!api) {
      await this.imprimirEnNavegador(html);
      return;
    }

    const config = await this.obtenerConfig();

    try {
      await api.imprimirTicket({
        html,
        deviceName: config.impresora || undefined,
        ajustarAlContenido: config.ajustarAlContenido,
      });
    } catch (error) {
      throw this.normalizarError(error);
    }
  }

  private normalizarError(error: unknown): Error {
    const mensaje = error instanceof Error ? error.message : String(error);

    const limpio = mensaje.replace(
      /^Error invoking remote method '[^']+':\s*(Error:\s*)?/,
      '',
    );

    return new Error(limpio || 'No se pudo imprimir el ticket.');
  }

  /**
   * Fallback para desarrollo en navegador (ng serve).
   * En la aplicación empaquetada siempre se usa la impresión silenciosa de Electron.
   */
  private imprimirEnNavegador(html: string): Promise<void> {
    return new Promise((resolve, reject) => {
      const iframe = document.createElement('iframe');

      iframe.style.position = 'fixed';
      iframe.style.left = '-10000px';
      iframe.style.top = '0';
      iframe.style.width = '300px'; // algo más que 72 mm para evitar scroll horizontal
      iframe.style.height = '800px';
      iframe.style.border = '0';
      iframe.style.visibility = 'hidden';
      iframe.setAttribute('aria-hidden', 'true');

      let finalizado = false;

      const limpiar = () => {
        if (iframe.parentNode) {
          iframe.parentNode.removeChild(iframe);
        }
      };

      const finalizar = () => {
        if (finalizado) {
          return;
        }

        finalizado = true;
        window.setTimeout(limpiar, 3000);
        resolve();
      };

      iframe.onload = () => {
        const ventana = iframe.contentWindow;
        const documento = iframe.contentDocument;

        if (!ventana || !documento) {
          limpiar();
          reject(new Error('No se pudo preparar la impresión del ticket.'));
          return;
        }

        const ticket = documento.querySelector('.ticket');

        const altoPx = ticket
          ? ticket.getBoundingClientRect().height
          : documento.body.scrollHeight;

        const altoMm = Math.ceil((altoPx * 25.4) / 96) + 2;

        const estilo = documento.createElement('style');
        estilo.textContent = `@page { size: 72mm ${altoMm}mm; margin: 0; }`;
        documento.head.appendChild(estilo);

        ventana.addEventListener('afterprint', finalizar, { once: true });

        try {
          ventana.focus();
          ventana.print();
        } catch (error) {
          limpiar();
          reject(error);
          return;
        }

        window.setTimeout(finalizar, 5000);
      };

      iframe.srcdoc = html;
      document.body.appendChild(iframe);
    });
  }
}
