package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.request.ProductoCanalRequestDTO;
import com.sistemapdv.backend.dto.response.ProductoCanalResponseDTO;
import com.sistemapdv.backend.service.ProductoCanalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos-canales")
public class ProductoCanalController {

    private final ProductoCanalService productoCanalService;

    public ProductoCanalController(ProductoCanalService productoCanalService) {
        this.productoCanalService = productoCanalService;
    }

    @GetMapping("/")
    public ResponseEntity<List<ProductoCanalResponseDTO>> obtenerConfiguraciones(){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoCanalService.obtenerConfiguraciones());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductoCanalResponseDTO> obtenerPorId(@PathVariable Integer id){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoCanalService.obtenerPorId(id));
    }

    @GetMapping("/producto/{idProducto}/canal/{idCanalVenta}")
    public ResponseEntity<ProductoCanalResponseDTO> obtenerPorProductoCanal(@PathVariable Integer idProducto,
                                                                            @PathVariable Integer idCanalVenta){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoCanalService.obtenerPorProductoCanal(idProducto, idCanalVenta));
    }

    @PostMapping("/")
    public ResponseEntity<ProductoCanalResponseDTO> crearConfiguracion(@Valid @RequestBody ProductoCanalRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productoCanalService.crearConfiguracion(request));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ProductoCanalResponseDTO> actualizarLimiteMayorista(@PathVariable Integer id,
                                                                              @RequestParam Integer nuevoLimite){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoCanalService.actualizarLimiteMayorista(id, nuevoLimite));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarConfiguracion(@PathVariable Integer id){
        productoCanalService.eliminarConfiguracion(id);
        return ResponseEntity.noContent().build();
    }
}
