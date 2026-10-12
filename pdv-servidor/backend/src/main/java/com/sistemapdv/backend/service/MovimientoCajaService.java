package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.request.MovimientoCajaRequestDTO;
import com.sistemapdv.backend.dto.response.MovimientoCajaResponseDTO;
import com.sistemapdv.backend.entity.Caja;
import com.sistemapdv.backend.entity.MovimientoCaja;
import com.sistemapdv.backend.exception.InvalidSaleException;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.MovimientoCajaMapper;
import com.sistemapdv.backend.repository.CajaRepository;
import com.sistemapdv.backend.repository.MovimientoCajaRepository;
import com.sistemapdv.backend.utils.enums.TipoMovimientoCaja;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@AllArgsConstructor
@Service
public class MovimientoCajaService {

    private final MovimientoCajaRepository movimientoCajaRepository;
    private final CajaRepository cajaRepository;
    private final MovimientoCajaMapper movimientoCajaMapper;

    @Transactional
    public MovimientoCajaResponseDTO registrarMovimientoCaja(MovimientoCajaRequestDTO request){

        Caja caja = cajaRepository.findById(request.getIdCaja())
                .orElseThrow(() -> new ResourceNotFoundException("Caja con ID "
                        + request.getIdCaja() + " no encontrada"));

        if(request.getTipoMovimiento() != TipoMovimientoCaja.ENTRADA
                && request.getTipoMovimiento() != TipoMovimientoCaja.SALIDA){
            throw new InvalidSaleException("Tipo de movimiento inválido");
        }

        if(request.getImporte().compareTo(BigDecimal.ZERO) <= 0){
            throw new InvalidSaleException("No es posible realizar un movimiento con importe inválido");
        }

        MovimientoCaja movimientoCaja = movimientoCajaMapper.toMovimientoCaja(request, caja);

        movimientoCajaRepository.save(movimientoCaja);

        return movimientoCajaMapper.toResponseDTO(movimientoCaja);
    }
}
