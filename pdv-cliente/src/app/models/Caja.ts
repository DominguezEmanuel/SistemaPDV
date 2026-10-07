export interface CajaRequest {
  montoInicial: number;
}

export interface CajaResponse {
  idCaja: number;

  idUsuario: number;
  username: string;

  fechaApertura: string;
  fechaCierre: string;
  montoInicial: number;
  montoFinal: number;
  saldoEsperado: number;
  estado: string;
}
