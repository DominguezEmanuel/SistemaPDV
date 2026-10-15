package com.sistemapdv.backend.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReporteVentasResponseDTO {

    //String hora;
    private BigDecimal montoTotalVendido;
    private long cantidadVentas;
    private BigDecimal promedioVentas;
    private long totalUnidadesVendidas;

    private List<VentaResponseDTO> ventas;
}
