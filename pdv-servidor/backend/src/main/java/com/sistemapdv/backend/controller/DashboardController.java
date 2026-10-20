package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.response.DashboardVentasDTO;
import com.sistemapdv.backend.service.DashboardService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/ventas-diarias")
    public ResponseEntity<DashboardVentasDTO> obtenerVentasDiarias() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(dashboardService.obtenerVentasDiarias());
    }
}
