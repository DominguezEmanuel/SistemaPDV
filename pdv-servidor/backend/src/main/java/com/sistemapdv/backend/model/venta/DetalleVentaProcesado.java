package com.sistemapdv.backend.model.venta;

import com.sistemapdv.backend.entity.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DetalleVentaProcesado {

    private VarianteProducto variante;

    private Producto producto;

    private ProductoCanal productoCanal;

    private Stock stock;

    private Integer cantidad;

    private BigDecimal precioUnitario;

    private BigDecimal subtotal;
}
