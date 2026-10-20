export interface DashboardVentas {
  desde: string;
  hasta: string;
  ventasDiarias: VentaDiaria[];
  totalAcumulado: number;
  promedioDiario: number;
  mejorDia: VentaDiaria;
}

export interface VentaDiaria {
  fecha: string;
  diaMes: string;
  totalVentas: number;
}
