import { VentaResponse } from './Venta';

export interface ReporteVentasResponse {
  montoTotalVendido: number;
  cantidadVentas: number;
  promedioVentas: number;
  totalUnidadesVendidas: number;

  ventas: VentaResponse[];
}
