package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.request.AperturaCajaRequestDTO;
import com.sistemapdv.backend.dto.request.CierreCajaRequestDTO;
import com.sistemapdv.backend.dto.response.CajaResponseDTO;
import com.sistemapdv.backend.service.CajaService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/cajas")
public class CajaController {

    private final CajaService cajaService;

    @PostMapping("/abrir")
    public ResponseEntity<CajaResponseDTO> abrirCaja(@Valid @RequestBody AperturaCajaRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cajaService.abrirCaja(request));
    }

    @PutMapping("/cerrar")
    public ResponseEntity<CajaResponseDTO> cerrarCaja(@Valid @RequestBody CierreCajaRequestDTO request){
        return ResponseEntity.status(HttpStatus.OK)
                .body(cajaService.cerrarCaja(request));
    }

    @GetMapping("/abierta")
    public ResponseEntity<CajaResponseDTO> consultarCajaAbierta(){
        return ResponseEntity.of(cajaService.consultarCajaAbierta());
    }

    @GetMapping("/{idCaja}")
    public ResponseEntity<CajaResponseDTO> obtenerCajaPorId(@PathVariable Integer idCaja){
        return ResponseEntity.status(HttpStatus.OK)
                .body(cajaService.obtenerPorId(idCaja));
    }

    @GetMapping("/historial")
    public ResponseEntity<List<CajaResponseDTO>> obtenerHistorial() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(cajaService.obtenerHistorial());
    }
}
