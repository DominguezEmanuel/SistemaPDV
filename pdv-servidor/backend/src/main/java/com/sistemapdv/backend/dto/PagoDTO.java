package com.sistemapdv.backend.dto;

import com.sistemapdv.backend.utils.enums.MedioPago;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PagoDTO {

    private Integer idPago;

    @NotNull(message = "El medio de pago es obligatorio")
    private MedioPago medioPago;

    @NotNull(message = "El importe del pago es obligatorio")
    @DecimalMin(
            message = "El importe del pago debe ser mayor a cero",
            value = "0.0",
            inclusive = false
    )
    @Digits(integer = 8, fraction = 2)
    private BigDecimal importe;
}
