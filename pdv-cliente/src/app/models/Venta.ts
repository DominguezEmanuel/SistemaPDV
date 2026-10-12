export interface VentaResponse {
  idVenta: number;
  fechaHora: string;

  idUsuario: number;
  nombreUsuario: string;

  idCaja: number;

  canalVenta: string;

  subtotal: number;
  descuento: number;
  total: number;
  estado: string;

  detalles: DetalleVentaResponse[];

  pagos: PagoResponse[];
}

export interface VentaRequest {
  idCaja: number;

  idCanalVenta: number;

  descuento: number;

  detalles: DetalleVentaRequest[];

  pagos: PagoRequest[];

  montoRecibidoEfectivo: number;
}

export interface DetalleVentaResponse {
  idDetalleVenta: number;

  idVariante: number;
  nombreVariante: string;

  nombreProducto: string;

  cantidad: number;
  precioUnitario: number;
  subtotal: number;
}

export interface DetalleVentaRequest {
  idVariante: number;
  cantidad: number;
}

export interface PagoResponse {
  idPago: number;

  medioPago: string;

  importe: number;
}

export interface PagoRequest {
  medioPago: string;
  importe: number;
}

export interface VarianteVentaResponse {
  idVariante: number;
  nombreVariante: string;

  //idProducto: number;
  nombreProducto: string;

  codigoBarras: string;
  //codigoInterno: string;

  //precioMinorista: number;
  //precioMayorista: number;

  precioUnitario: number;

  stockDisponible: number;
}

export interface CalculoPreciosRequest {
  idCanalVenta: number;

  detalles: DetalleVentaRequest[];
}
