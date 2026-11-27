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

export interface ElectronAPI {
  imprimirTicket(payload: ImprimirTicketPayload): Promise<void>;
  listarImpresoras(): Promise<ImpresoraInfo[]>;
  obtenerConfigImpresion(): Promise<ConfigImpresion>;
  guardarConfigImpresion(config: ConfigImpresion): Promise<ConfigImpresion>;
}
