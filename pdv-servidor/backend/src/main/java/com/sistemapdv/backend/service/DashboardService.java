package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.response.DashboardVentasDTO;
import com.sistemapdv.backend.dto.response.VentaDiariaDTO;
import com.sistemapdv.backend.repository.VentaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

@AllArgsConstructor
@Service
public class DashboardService {

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Argentina/Jujuy");

    private static final BigDecimal CERO = BigDecimal.ZERO;

    private final VentaRepository ventaRepository;

    @Transactional(readOnly = true)
    public DashboardVentasDTO obtenerVentasDiarias(){

        List<VentaDiariaDTO> ventasDiarias =
                ventaRepository.obtenerVentasDiariasUltimos7Dias()
                        .stream()
                        .map(venta -> new VentaDiariaDTO(
                                venta.getFecha(),
                                venta.getDiaMes(),
                                venta.getTotalDia() != null
                                ? venta.getTotalDia() : CERO
                        ))
                        .toList();

        LocalDate hasta = LocalDate.now(ZONA_HORARIA);
        LocalDate desde = hasta.minusDays(6);

        BigDecimal totalAcumulado = calcularTotalAcumulado(ventasDiarias);

        BigDecimal promedioDiario = calcularPromedioDiario(totalAcumulado);

        VentaDiariaDTO mejorDia = obtenerMejorDia(ventasDiarias);

        return DashboardVentasDTO.builder()
                .desde(desde)
                .hasta(hasta)
                .ventasDiarias(ventasDiarias)
                .totalAcumulado(totalAcumulado)
                .promedioDiario(promedioDiario)
                .mejorDia(mejorDia)
                .build();
    }

    private BigDecimal calcularTotalAcumulado(List<VentaDiariaDTO> ventasDiarias){
        return ventasDiarias.stream()
                .map(VentaDiariaDTO::getTotalVentas)
                .reduce(CERO, BigDecimal::add);
    }

    private BigDecimal calcularPromedioDiario(BigDecimal totalAcumulado){
        return totalAcumulado.divide(
                BigDecimal.valueOf(7),
                2,
                RoundingMode.HALF_UP
        );
    }

    private VentaDiariaDTO obtenerMejorDia(List<VentaDiariaDTO> ventasDiarias){
        return ventasDiarias.stream()
                .filter(dia ->
                        dia.getTotalVentas().compareTo(CERO) > 0
                )
                .max(Comparator.comparing(VentaDiariaDTO::getTotalVentas))
                .map(dia -> new VentaDiariaDTO(
                        dia.getFecha(),
                        dia.getDiaMes(),
                        dia.getTotalVentas()
                ))
                .orElse(null);
    }
}
