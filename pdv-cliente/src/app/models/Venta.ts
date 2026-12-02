// NUEVO (PRODUCTOS VARIOS): tipo que distingue un producto del catálogo
// de un artículo ingresado manualmente durante la venta.
export type TipoDetalle = 'PRODUCTO' | 'PRODUCTO_VARIO';

export interface VentaResponse {
  idVenta: number;
  fechaHora: string;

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

  // NUEVO (PRODUCTOS VARIOS): el backend ahora identifica el tipo de detalle
  // y devuelve la descripción ingresada para los productos varios.
  tipoDetalle: TipoDetalle;
  descripcion: string | null;

  // NUEVO (PRODUCTOS VARIOS): estos campos son nulos en un producto vario,
  // porque no está asociado a una variante del catálogo.
  idVariante: number | null;
  nombreVariante: string | null;

  nombreProducto: string;

  cantidad: number;
  precioUnitario: number;
  subtotal: number;
}

export interface DetalleVentaRequest {
  // NUEVO (PRODUCTOS VARIOS): tipo obligatorio para que el backend sepa
  // cómo procesar el detalle. Los productos del catálogo envían 'PRODUCTO'.
  tipoDetalle: TipoDetalle;

  // NUEVO (PRODUCTOS VARIOS): solo se envían para los productos varios.
  descripcion?: string | null;
  precioUnitario?: number | null;

  // En un producto vario este campo viaja en null.
  idVariante?: number | null;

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
