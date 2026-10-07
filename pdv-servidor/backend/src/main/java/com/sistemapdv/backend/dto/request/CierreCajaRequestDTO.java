package com.sistemapdv.backend.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
public class CierreCajaRequestDTO {

    @NotNull(message = "El monto final es obligatorio")
    @DecimalMin(message = "El monto final no debe ser menor a cero", value = "0.00")
    private BigDecimal montoFinal;
}
