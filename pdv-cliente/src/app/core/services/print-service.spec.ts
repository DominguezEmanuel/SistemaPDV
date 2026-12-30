import { VentaResponse } from '../../models/Venta';
import { PrintService } from './print-service';
import { TicketService } from './ticket-service';

// [EXPORTAR COMO PDF] Pruebas unitarias de la exportación del ticket a PDF.
describe('PrintService - exportarPdf', () => {
  const venta: VentaResponse = {
    idVenta: 123,
    fechaHora: '30/12 - 10:30 a. m.',
    subtotal: 1000,
    descuento: 0,
    total: 1000,
    estado: 'COMPLETADA',
    detalles: [],
    pagos: [],
  };

  let ticketService: jasmine.SpyObj<TicketService>;
  let service: PrintService;
  let descriptorOriginal: PropertyDescriptor | undefined;

  beforeEach(() => {
    ticketService = jasmine.createSpyObj<TicketService>('TicketService', [
      'generarHtml',
      'generarHtmlPrueba',
    ]);
    ticketService.generarHtml.and.returnValue('<html>ticket</html>');
    service = new PrintService(ticketService);

    descriptorOriginal = Object.getOwnPropertyDescriptor(window, 'electronAPI');
    delete (window as { electronAPI?: unknown }).electronAPI;
  });

  afterEach(() => {
    if (descriptorOriginal) {
      Object.defineProperty(window, 'electronAPI', descriptorOriginal);
    } else {
      delete (window as { electronAPI?: unknown }).electronAPI;
    }
  });

  it('envía el HTML generado y el idVenta a Electron y devuelve la ruta', async () => {
    const resultado = {
      ruta: 'C:\\Users\\cajero\\Downloads\\SistemaPDV\\Comprobante_V-000123.pdf',
      nombreArchivo: 'Comprobante_V-000123.pdf',
    };
    const api = {
      exportarTicketPdf: jasmine
        .createSpy('exportarTicketPdf')
        .and.resolveTo(resultado),
    };
    (window as { electronAPI?: unknown }).electronAPI = api;

    const respuesta = await service.exportarPdf(venta);

    expect(ticketService.generarHtml).toHaveBeenCalledOnceWith(venta);
    expect(api.exportarTicketPdf).toHaveBeenCalledOnceWith({
      html: '<html>ticket</html>',
      idVenta: 123,
    });
    expect(respuesta).toEqual(resultado);
  });

  it('informa un error claro cuando no está disponible Electron', async () => {
    await expectAsync(service.exportarPdf(venta)).toBeRejectedWithError(
      'La exportación a PDF solo está disponible en la aplicación de escritorio.',
    );
  });

  it('normaliza el error devuelto por Electron', async () => {
    const api = {
      exportarTicketPdf: jasmine
        .createSpy('exportarTicketPdf')
        .and.rejectWith(
          new Error(
            "Error invoking remote method 'ticket:exportar-pdf': Error: No se pudo guardar el PDF en la carpeta de Descargas.",
          ),
        ),
    };
    (window as { electronAPI?: unknown }).electronAPI = api;

    await expectAsync(service.exportarPdf(venta)).toBeRejectedWithError(
      'No se pudo guardar el PDF en la carpeta de Descargas.',
    );
  });

  it('normaliza el error con formato de handler del proceso principal', async () => {
    const api = {
      exportarTicketPdf: jasmine
        .createSpy('exportarTicketPdf')
        .and.rejectWith(
          new Error(
            "Error occurred in handler for 'ticket:exportar-pdf': [Error: Failed to generate PDF: Printing failed]",
          ),
        ),
    };
    (window as { electronAPI?: unknown }).electronAPI = api;

    await expectAsync(service.exportarPdf(venta)).toBeRejectedWithError(
      'Failed to generate PDF: Printing failed',
    );
  });

  it('usa un mensaje por defecto si el error de Electron viene vacío', async () => {
    const api = {
      exportarTicketPdf: jasmine
        .createSpy('exportarTicketPdf')
        .and.rejectWith(new Error('')),
    };
    (window as { electronAPI?: unknown }).electronAPI = api;

    await expectAsync(service.exportarPdf(venta)).toBeRejectedWithError(
      'No se pudo exportar el ticket a PDF.',
    );
  });
});
