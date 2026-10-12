package com.sistemapdv.backend.dto.request;

import com.sistemapdv.backend.utils.enums.TipoMovimientoCaja;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MovimientoCajaRequestDTO {

    private Integer idCaja;

    private TipoMovimientoCaja tipoMovimiento;

    private BigDecimal importe;
}
