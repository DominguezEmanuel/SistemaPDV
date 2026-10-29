package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.request.AperturaCajaRequestDTO;
import com.sistemapdv.backend.dto.request.CierreCajaRequestDTO;
import com.sistemapdv.backend.dto.response.CajaResponseDTO;
import com.sistemapdv.backend.entity.Caja;
import com.sistemapdv.backend.entity.Usuario;
import com.sistemapdv.backend.exception.BusinessException;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.CajaMapper;
import com.sistemapdv.backend.repository.CajaRepository;
import com.sistemapdv.backend.repository.MovimientoCajaRepository;
import com.sistemapdv.backend.repository.PagoRepository;
import com.sistemapdv.backend.utils.enums.EstadoCaja;
import com.sistemapdv.backend.utils.enums.MedioPago;
import com.sistemapdv.backend.utils.enums.TipoMovimientoCaja;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@AllArgsConstructor
@Service
public class CajaService {

    private final AuthenticationService authenticationService;
    private final CajaRepository cajaRepository;
    private final PagoRepository pagoRepository;
    private final MovimientoCajaRepository movimientoCajaRepository;
    private final CajaMapper cajaMapper;

    @Transactional
    public CajaResponseDTO abrirCaja(AperturaCajaRequestDTO request){

        if(cajaRepository.existsByEstado(EstadoCaja.ABIERTA)){
            throw new BusinessException("Ya existe una caja abierta");
        }

        if(request.getMontoInicial().compareTo(BigDecimal.ZERO) < 0){
            throw new IllegalArgumentException("El monto inicial no puede ser menor a cero");
        }

        Usuario usuarioAutenticado = authenticationService.obtenerUsuarioAutenticado();

        Caja nuevaCaja = new Caja();

        nuevaCaja.setUsuario(usuarioAutenticado);
        nuevaCaja.setFechaApertura(OffsetDateTime.now());
        nuevaCaja.setMontoInicial(request.getMontoInicial());
        nuevaCaja.setSaldoEsperado(request.getMontoInicial());
        nuevaCaja.setEstado(EstadoCaja.ABIERTA);

        cajaRepository.save(nuevaCaja);

        return cajaMapper.toResponseDTO(nuevaCaja);
    }

    @Transactional
    public CajaResponseDTO cerrarCaja(CierreCajaRequestDTO request){

        Caja caja = cajaRepository.findByEstado(EstadoCaja.ABIERTA)
                .orElseThrow(() -> new BusinessException("No se ha encontrado una caja abierta"));

        BigDecimal saldoEsperado = calcularSaldoEsperado(caja);

        caja.setSaldoEsperado(saldoEsperado);
        caja.setMontoFinal(request.getMontoFinal());
        caja.setFechaCierre(OffsetDateTime.now());
        caja.setEstado(EstadoCaja.CERRADA);

        cajaRepository.save(caja);

        return cajaMapper.toResponseDTO(caja);
    }

    private BigDecimal calcularSaldoEsperado(Caja caja){

        BigDecimal entradas = movimientoCajaRepository
                .sumarMovimientos(
                        caja.getIdCaja(),
                        TipoMovimientoCaja.ENTRADA
                );

        BigDecimal salidas = movimientoCajaRepository
                .sumarMovimientos(
                        caja.getIdCaja(),
                        TipoMovimientoCaja.SALIDA
                );

        return caja.getMontoInicial()
                .add(entradas)
                .subtract(salidas);
    }

    private BigDecimal calcularVentasEfectivo(Caja caja){
        return pagoRepository
                .sumarPagosPorCajaYMedio(
                        caja.getIdCaja(),
                        MedioPago.EFECTIVO
                );
    }

    private BigDecimal calcularVentasTransferencia(Caja caja){
        return pagoRepository
                .sumarPagosPorCajaYMedio(
                        caja.getIdCaja(),
                        MedioPago.TRANSFERENCIA
                );
    }

    @Transactional(readOnly = true)
    public Optional<CajaResponseDTO> consultarCajaAbierta(){
        return cajaRepository.findByEstado(EstadoCaja.ABIERTA)
                .map(caja -> {
                    CajaResponseDTO response =
                            cajaMapper.toResponseDTO(caja);

                    response.setVentasEfectivo(
                            calcularVentasEfectivo(caja)
                    );

                    response.setVentasTransferencia(
                            calcularVentasTransferencia(caja)
                    );

                    response.setSaldoEsperado(
                            calcularSaldoEsperado(caja)
                    );

                    return response;
                });
    }

    @Transactional(readOnly = true)
    public CajaResponseDTO obtenerPorId(Integer idCaja){

        Caja caja = cajaRepository.findById(idCaja)
                .orElseThrow(() -> new ResourceNotFoundException("Caja con ID " + idCaja
                        + " no encontrada"));

        return cajaMapper.toResponseDTO(caja);
    }

    @Transactional(readOnly = true)
    public List<CajaResponseDTO> obtenerHistorial(){
        OffsetDateTime ahora = OffsetDateTime.now();
        OffsetDateTime inicio = ahora.toLocalDate()
                .minusDays(6)
                .atStartOfDay(ZoneId.systemDefault())
                .toOffsetDateTime();

        return cajaRepository
                .findByFechaAperturaBetweenOrderByFechaAperturaDesc(inicio, ahora)
                .stream()
                .map(cajaMapper::toResponseDTO)
                .toList();
    }
}
