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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger logger = LoggerFactory.getLogger(CajaService.class);

    @Transactional
    public CajaResponseDTO openCash(AperturaCajaRequestDTO request){

        if(cajaRepository.existsByEstado(EstadoCaja.ABIERTA)){
            throw new BusinessException("Ya existe una caja abierta");
        }

        if(request.getMontoInicial().compareTo(BigDecimal.ZERO) < 0){
            throw new IllegalArgumentException("El monto inicial no puede ser menor a cero");
        }

        Usuario usuarioAutenticado = authenticationService.getUserAuthenticated();

        logger.info("Abriendo caja...");

        Caja nuevaCaja = new Caja();

        nuevaCaja.setUsuario(usuarioAutenticado);
        nuevaCaja.setFechaApertura(OffsetDateTime.now());
        nuevaCaja.setMontoInicial(request.getMontoInicial());
        nuevaCaja.setSaldoEsperado(request.getMontoInicial());
        nuevaCaja.setEstado(EstadoCaja.ABIERTA);

        cajaRepository.save(nuevaCaja);

        logger.info("Caja abierta correctamente");

        return cajaMapper.toResponseDTO(nuevaCaja);
    }

    @Transactional
    public CajaResponseDTO closeCash(CierreCajaRequestDTO request){
        Caja caja = cajaRepository.findByEstado(EstadoCaja.ABIERTA)
                .orElseThrow(() -> new BusinessException("No se ha encontrado una caja abierta"));

        logger.info("Cerrando caja...");

        BigDecimal saldoEsperado = calcularSaldoEsperado(caja);

        logger.info("Saldo esperado en caja: ${}", saldoEsperado);

        caja.setSaldoEsperado(saldoEsperado);
        caja.setMontoFinal(request.getMontoFinal());
        caja.setFechaCierre(OffsetDateTime.now());
        caja.setEstado(EstadoCaja.CERRADA);

        cajaRepository.save(caja);

        logger.info("Caja cerrada correctamente");

        return cajaMapper.toResponseDTO(caja);
    }

    private BigDecimal calcularSaldoEsperado(Caja caja){

        /*BigDecimal efectivo = pagoRepository
                .sumarPagosPorCajaYMedio(
                        caja.getIdCaja(),
                        MedioPago.EFECTIVO
                );*/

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

        //logger.info("Monto pagos en efectivo: ${}", efectivo);
        logger.info("Monto entradas de caja: ${}", entradas);
        logger.info("Monto salidas de caja: ${}", salidas);

        return caja.getMontoInicial()
                .add(entradas)
                .subtract(salidas);
    }

    private BigDecimal calcularVentasEfectivo(Caja caja){
        BigDecimal efectivo = pagoRepository
                .sumarPagosPorCajaYMedio(
                        caja.getIdCaja(),
                        MedioPago.EFECTIVO
                );

        logger.info("Ventas en efectivo: ${}", efectivo);

        return efectivo;
    }

    private BigDecimal calcularVentasTransferencia(Caja caja){
        BigDecimal transferencia = pagoRepository
                .sumarPagosPorCajaYMedio(
                        caja.getIdCaja(),
                        MedioPago.TRANSFERENCIA
                );

        logger.info("Ventas por transferencia: ${}", transferencia);

        return transferencia;
    }

    @Transactional(readOnly = true)
    public boolean existsOpenCash(){
        return cajaRepository.existsByEstado(EstadoCaja.ABIERTA);
    }

    @Transactional(readOnly = true)
    public CajaResponseDTO findCashOpen(){
        Caja caja = cajaRepository.findByEstado(EstadoCaja.ABIERTA)
                .orElseThrow(() -> new BusinessException("No se ha encontrado una caja abierta"));

        CajaResponseDTO response = cajaMapper.toResponseDTO(caja);

        response.setVentasEfectivo(calcularVentasEfectivo(caja));

        response.setVentasTransferencia(calcularVentasTransferencia(caja));

        response.setSaldoEsperado(calcularSaldoEsperado(caja));

        return response;
    }

    @Transactional(readOnly = true)
    public CajaResponseDTO getCashById(Integer idCaja){

        Caja caja = cajaRepository.findById(idCaja)
                .orElseThrow(() -> new ResourceNotFoundException("Caja con ID " + idCaja
                        + " no encontrada"));

        return cajaMapper.toResponseDTO(caja);
    }

    @Transactional(readOnly = true)
    public List<CajaResponseDTO> getRecord(){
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
