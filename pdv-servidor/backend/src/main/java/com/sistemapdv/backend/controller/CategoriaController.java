package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.CategoriaDTO;
import com.sistemapdv.backend.service.CategoriaService;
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

    @GetMapping("/{id}")
    public ResponseEntity<CategoriaDTO> findById(@PathVariable Integer id){
        CategoriaDTO categoria = categoriaService.findById(id);
        return ResponseEntity.status(HttpStatus.OK)
                .body(categoria);
    }

    @GetMapping("/")
    public ResponseEntity<List<CategoriaDTO>> getAllCategories(){
        return ResponseEntity.status(HttpStatus.OK)
                .body(categoriaService.findAllCategories());
    }

    @PostMapping("/")
    public ResponseEntity<CategoriaDTO> createCategory(@RequestBody CategoriaDTO request){
        CategoriaDTO response = categoriaService.createCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }
}
