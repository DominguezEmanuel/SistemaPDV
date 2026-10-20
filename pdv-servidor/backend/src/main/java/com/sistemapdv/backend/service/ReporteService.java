package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.response.*;
import com.sistemapdv.backend.entity.DetalleVenta;
import com.sistemapdv.backend.entity.Stock;
import com.sistemapdv.backend.entity.Venta;
import com.sistemapdv.backend.mapper.StockMapper;
import com.sistemapdv.backend.mapper.VentaMapper;
import com.sistemapdv.backend.repository.StockRepository;
import com.sistemapdv.backend.repository.VentaRepository;
import com.sistemapdv.backend.utils.enums.PeriodoReporte;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@AllArgsConstructor
@Service
public class ReporteService {

    private final VentaRepository ventaRepository;
    private final StockRepository stockRepository;
    private final VentaMapper ventaMapper;
    private final StockMapper stockMapper;

    private static final Logger logger = LoggerFactory.getLogger(ReporteService.class);

    @Transactional(readOnly = true)
    public ReporteVentasResponseDTO consultarVentasDelDia(LocalDate fecha){

        logger.info("Consultando ventas del día {}...", fecha);

        ZoneId zona = ZoneId.of("America/Argentina/Jujuy");

        OffsetDateTime desde = fecha.atStartOfDay(zona).toOffsetDateTime();
        OffsetDateTime hasta = fecha.plusDays(1)
                .atStartOfDay(zona)
                .toOffsetDateTime();

        List<Venta> ventas =
                ventaRepository.findByFechaHoraGreaterThanEqualAndFechaHoraLessThan(desde, hasta);

        BigDecimal montoTotal = calcularMontoTotal(ventas);
        long cantidadVentas = ventas.size();
        BigDecimal promedioVentas = calcularPromedioVentas(cantidadVentas, montoTotal);
        long totalUnidadesVendidas = obtenerUnidadesVendidas(ventas);

        List<VentaResponseDTO> ventasDTO = ventas.stream().map(ventaMapper::toResponseDTO).toList();

        logger.info("Monto total vendido: ${}", montoTotal);
        logger.info("Cantidad de ventas realizadas: {}", cantidadVentas);
        logger.info("Promedio de ventas: ${}", promedioVentas);
        logger.info("Total unidades vendidas: {}", totalUnidadesVendidas);

        return ReporteVentasResponseDTO.builder()
                .montoTotalVendido(montoTotal)
                .cantidadVentas(cantidadVentas)
                .promedioVentas(promedioVentas)
                .totalUnidadesVendidas(totalUnidadesVendidas)
                .ventas(ventasDTO)
                .build();
    }

    private BigDecimal calcularMontoTotal(List<Venta> ventas){
        return ventas.stream()
                .map(Venta::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calcularPromedioVentas(long cantidadVentas, BigDecimal montoTotal){
        return cantidadVentas == 0 ? BigDecimal.ZERO : montoTotal.divide(
                BigDecimal.valueOf(cantidadVentas),
                2,
                RoundingMode.HALF_UP
        );
    }

    private long obtenerUnidadesVendidas(List<Venta> ventas){
        return ventas.stream()
                .flatMap(v -> v.getDetalles().stream())
                .mapToLong(DetalleVenta::getCantidad)
                .sum();
    }

    @Transactional(readOnly = true)
    public RankingResponseDTO consultarRankingProductos(PeriodoReporte periodo){
        if(periodo == null){
            throw new IllegalArgumentException("El período de consulta es obligatorio");
        }

        ZoneId zona = ZoneId.of("America/Argentina/Jujuy");
        LocalDate hasta = LocalDate.now(zona);
        LocalDate desde = obtenerFechaDesde(periodo, hasta);

        OffsetDateTime fechaDesde = desde.atStartOfDay(zona).toOffsetDateTime();
        OffsetDateTime fechaHasta = hasta.plusDays(1).atStartOfDay(zona).toOffsetDateTime();

        Pageable limite = PageRequest.of(0, 10);

        List<RkgProductoDTO> masVendidos =
                ventaRepository.buscarMasVendidos(fechaDesde, fechaHasta, limite);

        List<RkgProductoDTO> menosVendidos =
                ventaRepository.buscarMenosVendidos(fechaDesde, fechaHasta, limite);

        return new RankingResponseDTO(
                masVendidos,
                menosVendidos
        );
    }

    private LocalDate obtenerFechaDesde(PeriodoReporte periodo, LocalDate hasta){
        switch (periodo){
            case HOY -> {
                return hasta;
            }

            case SIETE_DIAS -> {
                return hasta.minusDays(6);
            }

            case DOS_SEMANAS -> {
                return hasta.minusDays(13);
            }

            case ULTIMO_MES -> {
                return hasta.minusMonths(1);
            }

            default -> throw new IllegalArgumentException("Período de consulta inválido");
        }
    }

    @Transactional(readOnly = true)
    public List<StockResponseDTO> consultarAlertasStock(){
        List<Stock> alertas = stockRepository.findAllSinStockOrStockBajo();
        return alertas.stream()
                .map(stockMapper::toResponseDTO)
                .toList();
    }
}
