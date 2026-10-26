package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.request.VarianteProductoRequestDTO;
import com.sistemapdv.backend.dto.response.VarianteProductoResponseDTO;
import com.sistemapdv.backend.service.VarianteProductoService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/variantes")
public class VarianteController {

    private final VarianteProductoService varianteService;

    @GetMapping("/{idVariante}")
    public ResponseEntity<VarianteProductoResponseDTO> obtenerPorId(@PathVariable Integer idVariante){
        return ResponseEntity.status(HttpStatus.OK)
                .body(varianteService.obtenerPorId(idVariante));
    }

    @GetMapping("/")
    public ResponseEntity<List<VarianteProductoResponseDTO>> obtenerVariantes(){
        return ResponseEntity.status(HttpStatus.OK)
                .body(varianteService.obtenerVariantes());
    }

    @GetMapping("/codigo-barras")
    public ResponseEntity<VarianteProductoResponseDTO> obtenerPorCodigoBarras(@RequestParam String codigoBarras){
        return ResponseEntity.status(HttpStatus.OK)
                .body(varianteService.obtenerPorCodigoBarras(codigoBarras));
    }

    @PostMapping("/")
    public ResponseEntity<VarianteProductoResponseDTO> crearVariante(@Valid @RequestBody VarianteProductoRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(varianteService.crearVariante(request));
    }

    @PutMapping("/{idVariante}")
    public ResponseEntity<VarianteProductoResponseDTO> actualizarVariante(@PathVariable Integer idVariante,
                                                                          @Valid @RequestBody VarianteProductoRequestDTO request){
        return ResponseEntity.status(HttpStatus.OK)
                .body(varianteService.actualizarVariante(idVariante, request));
    }

    @PatchMapping("/{idVariante}")
    public ResponseEntity<VarianteProductoResponseDTO> cambiarEstado(@PathVariable Integer idVariante,
                                                                     @RequestParam boolean activo){
        return ResponseEntity.status(HttpStatus.OK)
                .body(varianteService.cambiarEstado(idVariante, activo));
    }
}
