package com.sistemapdv.backend.mapper;

import com.sistemapdv.backend.dto.request.MovimientoCajaRequestDTO;
import com.sistemapdv.backend.dto.response.MovimientoCajaResponseDTO;
import com.sistemapdv.backend.entity.Caja;
import com.sistemapdv.backend.entity.MovimientoCaja;
import com.sistemapdv.backend.utils.FormatterDates;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class MovimientoCajaMapper {

    public MovimientoCaja toMovimientoCaja(MovimientoCajaRequestDTO dto, Caja caja){
        MovimientoCaja movimientoCaja = MovimientoCaja.builder()
                .fechaHora(OffsetDateTime.now())
                .tipoMovimientoCaja(dto.getTipoMovimiento())
                .importe(dto.getImporte())
                .caja(caja)
                .build();

        return movimientoCaja;
    }

    public MovimientoCajaResponseDTO toResponseDTO(MovimientoCaja movimientoCaja){
        MovimientoCajaResponseDTO dto = MovimientoCajaResponseDTO.builder()
                .idMovimientoCaja(movimientoCaja.getIdMovimientoCaja())
                .fechaHora(FormatterDates.formatearFechaCaja(movimientoCaja.getFechaHora()))
                .tipoMovimientoCaja(movimientoCaja.getTipoMovimientoCaja())
                .importe(movimientoCaja.getImporte())
                .build();

        return dto;
    }
}
