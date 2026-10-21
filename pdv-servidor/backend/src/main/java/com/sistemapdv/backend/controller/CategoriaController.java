package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.CategoriaDTO;
import com.sistemapdv.backend.service.CategoriaService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @GetMapping("/{idCategoria}")
    public ResponseEntity<CategoriaDTO> buscarPorId(@PathVariable Integer idCategoria){
        return ResponseEntity.status(HttpStatus.OK)
                .body(categoriaService.buscarPorId(idCategoria));
    }

    @GetMapping("/")
    public ResponseEntity<List<CategoriaDTO>> obtenerCategorias(){
        return ResponseEntity.status(HttpStatus.OK)
                .body(categoriaService.obtenerCategorias());
    }

    @PostMapping("/")
    public ResponseEntity<CategoriaDTO> crearCategoria(@Valid @RequestBody CategoriaDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoriaService.crearCategoria(request));
    }
}
