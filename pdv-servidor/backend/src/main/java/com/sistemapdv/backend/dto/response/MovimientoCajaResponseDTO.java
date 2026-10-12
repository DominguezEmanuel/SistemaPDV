package com.sistemapdv.backend.dto.response;

import com.sistemapdv.backend.utils.enums.TipoMovimientoCaja;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MovimientoCajaResponseDTO {

    private Integer idMovimientoCaja;

    private String fechaHora;

    private TipoMovimientoCaja tipoMovimientoCaja;

    private BigDecimal importe;
}
