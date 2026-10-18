package com.sistemapdv.backend.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RkgProductoDTO {

    private Integer idProducto;
    private String nombreProducto;

    private String nombreVariante;

    private long unidadesVendidas;
    private BigDecimal montoAcumulado;
}
