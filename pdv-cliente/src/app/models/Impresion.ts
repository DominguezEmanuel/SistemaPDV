export interface ImpresoraInfo {
  name: string;
  displayName: string;
  isDefault: boolean;
}

export interface ConfigImpresion {
  impresora: string;
  ajustarAlContenido: boolean;
}

export interface ImprimirTicketPayload {
  html: string;
  deviceName?: string;
  ajustarAlContenido?: boolean;
}

// [EXPORTAR COMO PDF] Datos que se envían a Electron para generar el PDF del ticket.
export interface ExportarTicketPdfPayload {
  html: string;
  idVenta: number;
}

// [EXPORTAR COMO PDF] Resultado devuelto por Electron con la ruta del PDF guardado.
export interface ResultadoExportacionPdf {
  ruta: string;
  nombreArchivo: string;
}

export interface ElectronAPI {
  imprimirTicket(payload: ImprimirTicketPayload): Promise<void>;
  listarImpresoras(): Promise<ImpresoraInfo[]>;
  obtenerConfigImpresion(): Promise<ConfigImpresion>;
  guardarConfigImpresion(config: ConfigImpresion): Promise<ConfigImpresion>;
  // [EXPORTAR COMO PDF] Genera el PDF del ticket y lo guarda en Descargas.
  exportarTicketPdf(
    payload: ExportarTicketPdfPayload,
  ): Promise<ResultadoExportacionPdf>;
}
