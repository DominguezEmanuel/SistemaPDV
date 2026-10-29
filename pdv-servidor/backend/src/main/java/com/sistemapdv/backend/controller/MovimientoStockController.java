package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.response.MovimientoStockResponseDTO;
import com.sistemapdv.backend.service.MovimientoStockService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/movimientos-stock")
@AllArgsConstructor
public class MovimientoStockController {

    private final MovimientoStockService movimientoService;

    @GetMapping("/{idStock}/listado")
    public ResponseEntity<List<MovimientoStockResponseDTO>> obtenerUltimosMovimientos(@PathVariable Integer idStock){
        return ResponseEntity.status(HttpStatus.OK)
                .body(movimientoService.obtenerUltimosMovimientos(idStock));
    }

    @GetMapping("/{idMovimiento}")
    public ResponseEntity<MovimientoStockResponseDTO> obtenerPorId(@PathVariable Integer idMovimiento){
        return ResponseEntity.status(HttpStatus.OK)
                .body(movimientoService.obtenerPorId(idMovimiento));
    }
}
