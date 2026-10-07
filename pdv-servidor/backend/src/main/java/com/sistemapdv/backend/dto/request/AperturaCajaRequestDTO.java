package com.sistemapdv.backend.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
public class AperturaCajaRequestDTO {

    @NotNull(message = "El monto inicial es obligatorio")
    @DecimalMin(message = "El monto inicial no debe ser menor a cero", value = "0.00")
    private BigDecimal montoInicial;
}
