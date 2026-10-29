package com.sistemapdv.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DetalleVentaDTO {

    private Integer idDetalleVenta;

    @NotNull(message = "El ID de la variante es obligatorio")
    @Positive(message = "El ID de la variante debe ser mayor a cero")
    private Integer idVariante;

    private String nombreVariante;

    private String nombreProducto;

    @NotNull(message = "La cantidad solicitada es obligatoria")
    @Min(message = "La cantidad solicitada no debe ser menor a 1", value = 1)
    private Integer cantidad;

    private BigDecimal precioUnitario;

    private BigDecimal subtotal;
}
