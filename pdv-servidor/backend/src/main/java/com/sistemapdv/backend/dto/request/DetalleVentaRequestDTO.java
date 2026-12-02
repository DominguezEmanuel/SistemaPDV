package com.sistemapdv.backend.dto.request;

import com.sistemapdv.backend.utils.enums.TipoDetalle;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DetalleVentaRequestDTO {

    @NotNull(message = "El tipo de detalle es obligatorio")
    private TipoDetalle tipoDetalle;

    @Positive(message = "El ID de la variante debe ser mayor a cero")
    private Integer idVariante;

    @Size(max = 150, message = "La descripción no puede superar los 150 caracteres")
    private String descripcion;

    @DecimalMin(message = "El precio unitario no puede ser menor o igual a cero", value = "0.01")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal precioUnitario;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(message = "La cantidad no debe ser menor a 1", value = 1)
    private Integer cantidad;
}
