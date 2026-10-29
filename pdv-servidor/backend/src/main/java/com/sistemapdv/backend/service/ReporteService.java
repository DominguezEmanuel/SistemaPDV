package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.PagoDTO;
import com.sistemapdv.backend.dto.response.*;
import com.sistemapdv.backend.entity.DetalleVenta;
import com.sistemapdv.backend.entity.Pago;
import com.sistemapdv.backend.entity.Stock;
import com.sistemapdv.backend.entity.Venta;
import com.sistemapdv.backend.mapper.DetalleVentaMapper;
import com.sistemapdv.backend.mapper.PagoMapper;
import com.sistemapdv.backend.mapper.StockMapper;
import com.sistemapdv.backend.mapper.VentaMapper;
import com.sistemapdv.backend.repository.DetalleVentaRepository;
import com.sistemapdv.backend.repository.PagoRepository;
import com.sistemapdv.backend.repository.StockRepository;
import com.sistemapdv.backend.repository.VentaRepository;
import com.sistemapdv.backend.utils.enums.EstadoStock;
import com.sistemapdv.backend.utils.enums.PeriodoReporte;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class ReporteService {

    private final VentaRepository ventaRepository;
    private final StockRepository stockRepository;
    private final PagoRepository pagoRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final VentaMapper ventaMapper;
    private final StockMapper stockMapper;

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Argentina/Jujuy");

    @Transactional(readOnly = true)
    public ReporteVentasResponseDTO consultarVentasDelDia(LocalDate fecha) {

        OffsetDateTime desde = fecha.atStartOfDay(ZONA_HORARIA).toOffsetDateTime();
        OffsetDateTime hasta = fecha.plusDays(1)
                .atStartOfDay(ZONA_HORARIA)
                .toOffsetDateTime();

        List<Venta> ventas = ventaRepository.findByFechaHoraGreaterThanEqualAndFechaHoraLessThan(desde, hasta);

        Set<Integer> idsVentas = ventas.stream()
                .map(Venta::getIdVenta)
                .collect(Collectors.toSet());

        // Agrupar pagos por venta
        Map<Integer, List<Pago>> pagosPorIdVenta =
                idsVentas.isEmpty()
                        ? Collections.emptyMap()
                        : pagoRepository.findAllByVentaIds(idsVentas)
                        .stream()
                        .collect(Collectors.groupingBy(
                                pago -> pago.getVenta().getIdVenta()
                        ));

        // Agrupar detalles por venta
        Map<Integer, List<DetalleVenta>> detallesPorIdVenta =
                idsVentas.isEmpty()
                        ? Collections.emptyMap()
                        : detalleVentaRepository
                        .findAllByVentaIdsWithVarianteAndProducto(idsVentas)
                        .stream()
                        .collect(Collectors.groupingBy(
                                detalle -> detalle.getVenta().getIdVenta()
                        ));

        BigDecimal montoTotal = calcularMontoTotal(ventas);
        long cantidadVentas = ventas.size();
        BigDecimal promedioVentas = calcularPromedioVentas(cantidadVentas, montoTotal);
        long totalUnidadesVendidas = obtenerUnidadesVendidas(detallesPorIdVenta);

        List<VentaResponseDTO> ventasHoy =
                obtenerVentasConDetallesYPagos(ventas, pagosPorIdVenta, detallesPorIdVenta);

        return ReporteVentasResponseDTO.builder()
                .montoTotalVendido(montoTotal)
                .cantidadVentas(cantidadVentas)
                .promedioVentas(promedioVentas)
                .totalUnidadesVendidas(totalUnidadesVendidas)
                .ventas(ventasHoy)
                .build();
    }

    private List<VentaResponseDTO> obtenerVentasConDetallesYPagos(List<Venta> ventas,
                                                                  Map<Integer, List<Pago>> pagosPorIdVenta,
                                                                  Map<Integer, List<DetalleVenta>> detallesPorIdVenta){
        List<VentaResponseDTO> ventasHoy = new ArrayList<>();

        for(Venta venta : ventas){
            Integer idVenta = venta.getIdVenta();

            List<PagoDTO> pagos = pagosPorIdVenta
                    .getOrDefault(idVenta, Collections.emptyList())
                    .stream()
                    .map(PagoMapper::toResponseDTO)
                    .toList();

            List<DetalleVentaDTO> detalles = detallesPorIdVenta
                    .getOrDefault(idVenta, Collections.emptyList())
                    .stream()
                    .map(DetalleVentaMapper::toResponseDTO)
                    .toList();

            ventasHoy.add(ventaMapper.toResponseDTO(venta, detalles, pagos));
        }

        return ventasHoy;
    }

    private BigDecimal calcularMontoTotal(List<Venta> ventas) {
        return ventas.stream()
                .map(Venta::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calcularPromedioVentas(long cantidadVentas, BigDecimal montoTotal) {
        return cantidadVentas == 0 ? BigDecimal.ZERO : montoTotal.divide(
                BigDecimal.valueOf(cantidadVentas),
                2,
                RoundingMode.HALF_UP
        );
    }

    private long obtenerUnidadesVendidas(Map<Integer, List<DetalleVenta>> detalles) {
        return detalles.values()
                .stream()
                .flatMap(List::stream)
                .mapToLong(DetalleVenta::getCantidad)
                .sum();
    }

    @Transactional(readOnly = true)
    public RankingResponseDTO consultarRankingProductos(PeriodoReporte periodo) {

        if (periodo == null) {
            throw new IllegalArgumentException("El período de consulta es obligatorio");
        }

        LocalDate hasta = LocalDate.now(ZONA_HORARIA);
        LocalDate desde = obtenerFechaDesde(periodo, hasta);

        OffsetDateTime fechaDesde = desde
                .atStartOfDay(ZONA_HORARIA)
                .toOffsetDateTime();
        OffsetDateTime fechaHasta = hasta.plusDays(1)
                .atStartOfDay(ZONA_HORARIA)
                .toOffsetDateTime();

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

    private LocalDate obtenerFechaDesde(PeriodoReporte periodo, LocalDate hasta) {
        switch (periodo) {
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
    public AlertasStockResponse consultarCantidadAlertasStock() {

        ArrayList<EstadoStock> estados = new ArrayList<>(
                Arrays.asList(EstadoStock.STOCK_BAJO, EstadoStock.SIN_STOCK)
        );

        List<Stock> alertas = stockRepository.findAllSinStockOrStockBajo(estados);

        return stockMapper.toAlertasStock(alertas);
    }

    @Transactional(readOnly = true)
    public List<StockResponseDTO> consultarAlertasStock(){

        ArrayList<EstadoStock> estados = new ArrayList<>(
                Arrays.asList(EstadoStock.STOCK_BAJO, EstadoStock.SIN_STOCK)
        );

        List<Stock> alertas = stockRepository.findAllSinStockOrStockBajo(estados);

        return alertas.stream()
                .map(stockMapper::toResponseDTO)
                .toList();
    }
}
