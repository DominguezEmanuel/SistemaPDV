package com.sistemapdv.backend.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VentaDiariaDTO {
    private LocalDate fecha;
    private String diaMes;
    private BigDecimal totalVentas;
}
