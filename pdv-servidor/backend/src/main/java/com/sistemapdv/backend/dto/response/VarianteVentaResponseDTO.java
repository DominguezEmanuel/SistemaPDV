package com.sistemapdv.backend.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VarianteVentaResponseDTO {

    private Integer idVariante;
    private String nombreVariante;

    private String nombreProducto;

    private String codigoBarras;
    private BigDecimal precioUnitario;

    private Integer stockDisponible;
}
