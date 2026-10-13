export interface AperturaCajaRequest {
  montoInicial: number;
}

export interface CierreCajaRequest {
  montoFinal: number;
}

export interface CajaResponse {
  idCaja: number;

  idUsuario: number;
  nombreUsuario: string;

  fechaApertura: string;
  fechaCierre: string;
  montoInicial: number;
  saldoEsperado: number;
  montoFinal: number;
  ventasEfectivo: number;
  ventasTransferencia: number;
  estado: string;
}
