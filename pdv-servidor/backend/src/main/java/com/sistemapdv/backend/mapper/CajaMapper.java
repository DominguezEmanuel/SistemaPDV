package com.sistemapdv.backend.mapper;

import com.sistemapdv.backend.dto.response.CajaResponseDTO;
import com.sistemapdv.backend.entity.Caja;
import com.sistemapdv.backend.utils.FormatterDates;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class CajaMapper {

    public CajaResponseDTO toResponseDTO(Caja caja){
        CajaResponseDTO dto = CajaResponseDTO.builder()
                .idCaja(caja.getIdCaja())
                .idUsuario(caja.getUsuario().getIdUsuario())
                .nombreUsuario(caja.getUsuario().getNombre() + " " + caja.getUsuario().getApellido())
                .fechaApertura(FormatterDates.formatearFechaCaja(caja.getFechaApertura()))
                .fechaCierre(FormatterDates.formatearFechaCaja(caja.getFechaCierre()))
                .montoInicial(caja.getMontoInicial())
                .montoFinal(caja.getMontoFinal())
                .saldoEsperado(caja.getSaldoEsperado())
                .estado(caja.getEstado())
                .build();
        return dto;
    }
}
