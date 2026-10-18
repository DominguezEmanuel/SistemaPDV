import { VentaResponse } from './Venta';

export interface ReporteVentasResponse {
  montoTotalVendido: number;
  cantidadVentas: number;
  promedioVentas: number;
  totalUnidadesVendidas: number;

  ventas: VentaResponse[];
}

export interface RankingResponse {
  masVendidos: RankingProducto[];

  menosVendidos: RankingProducto[];
}

export interface RankingProducto {
  idProducto: number;
  nombreProducto: string;

  nombreVariante: string;

  unidadesVendidas: number;
  montoAcumulado: number;
}
