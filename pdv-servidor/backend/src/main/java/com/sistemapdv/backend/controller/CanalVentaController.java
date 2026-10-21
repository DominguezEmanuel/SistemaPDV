package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.request.CanalRequestDTO;
import com.sistemapdv.backend.dto.response.CanalResponseDTO;
import com.sistemapdv.backend.service.CanalVentaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/canales-venta")
public class CanalVentaController {

    private final CanalVentaService canalService;

    public CanalVentaController(CanalVentaService canalService) {
        this.canalService = canalService;
    }

    @GetMapping("/")
    public ResponseEntity<List<CanalResponseDTO>> obtenerCanalesVenta(){
        return ResponseEntity.status(HttpStatus.OK)
                .body(canalService.obtenerCanalesVenta());
    }

    @GetMapping("/{idCanal}")
    public ResponseEntity<CanalResponseDTO> obtenerPorId(@PathVariable Integer idCanal){
        return ResponseEntity.status(HttpStatus.OK)
                .body(canalService.obtenerPorId(idCanal));
    }

    @PostMapping("/")
    public ResponseEntity<CanalResponseDTO> crearCanalVenta(@Valid @RequestBody CanalRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(canalService.crearCanal(request));
    }

    @PutMapping("/{idCanal}")
    public ResponseEntity<CanalResponseDTO> actualizarCanal(@PathVariable Integer idCanal,
                                                            @Valid @RequestBody CanalRequestDTO request){
        return ResponseEntity.status(HttpStatus.OK)
                .body(canalService.actualizarCanal(idCanal, request));
    }
}
