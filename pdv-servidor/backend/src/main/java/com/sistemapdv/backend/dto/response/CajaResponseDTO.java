package com.sistemapdv.backend.dto.response;

import com.sistemapdv.backend.utils.enums.EstadoCaja;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CajaResponseDTO {

    private Integer idCaja;

    private Integer idUsuario;
    private String nombreUsuario;

    private String fechaApertura;
    private String fechaCierre;
    private BigDecimal montoInicial;
    private BigDecimal saldoEsperado;
    private BigDecimal montoFinal;
    private BigDecimal ventasEfectivo;
    private BigDecimal ventasTransferencia;
    private EstadoCaja estado;
}
