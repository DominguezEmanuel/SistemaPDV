package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.response.AlertasStockResponse;
import com.sistemapdv.backend.dto.response.RankingResponseDTO;
import com.sistemapdv.backend.dto.response.ReporteVentasResponseDTO;
import com.sistemapdv.backend.dto.response.StockResponseDTO;
import com.sistemapdv.backend.service.ReporteService;
import com.sistemapdv.backend.utils.enums.PeriodoReporte;
import lombok.AllArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    @GetMapping("/ventas-dia")
    public ResponseEntity<ReporteVentasResponseDTO> consultarVentasDia(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                                       LocalDate fecha){
        return ResponseEntity.status(HttpStatus.OK)
                .body(reporteService.consultarVentasDelDia(fecha));
    }

    @GetMapping("/ranking-productos")
    public ResponseEntity<RankingResponseDTO> consultarRankingProductos(@RequestParam PeriodoReporte periodo){
        return ResponseEntity.status(HttpStatus.OK)
                .body(reporteService.consultarRankingProductos(periodo));
    }

    @GetMapping("/alertas-stock")
    public ResponseEntity<List<StockResponseDTO>> consultarAlertasStock(){
        return ResponseEntity.status(HttpStatus.OK)
                .body(reporteService.consultarAlertasStock());
    }

    @GetMapping("/cantidad-alertas")
    public ResponseEntity<AlertasStockResponse> consultarCantidadAlertasStock(){
        return ResponseEntity.status(HttpStatus.OK)
                .body(reporteService.consultarCantidadAlertasStock());
    }
}
