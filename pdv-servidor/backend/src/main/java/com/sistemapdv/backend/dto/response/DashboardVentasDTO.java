package com.sistemapdv.backend.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DashboardVentasDTO {

    private LocalDate desde;
    private LocalDate hasta;

    private List<VentaDiariaDTO> ventasDiarias;

    private BigDecimal totalAcumulado;
    private BigDecimal promedioDiario;

    private VentaDiariaDTO mejorDia;
}

