package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.request.CalculoPreciosRequest;
import com.sistemapdv.backend.dto.request.VentaRequestDTO;
import com.sistemapdv.backend.dto.response.VarianteVentaResponseDTO;
import com.sistemapdv.backend.dto.response.VentaResponseDTO;
import com.sistemapdv.backend.service.PrecioVentaService;
import com.sistemapdv.backend.service.VentaService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.apache.coyote.Response;
import org.springframework.boot.autoconfigure.graphql.GraphQlProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    private final VentaService ventaService;
    private final PrecioVentaService precioVentaService;

    public VentaController(VentaService ventaService, PrecioVentaService precioVentaService) {
        this.ventaService = ventaService;
        this.precioVentaService = precioVentaService;
    }

    @PostMapping("/")
    public ResponseEntity<VentaResponseDTO> registerSale(@Valid @RequestBody VentaRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ventaService.registrarVenta(request));
    }

    @PostMapping("/calcular-precios")
    public ResponseEntity<List<DetalleVentaDTO>> calculatePrices(
            @Valid @RequestBody CalculoPreciosRequest request){
        return ResponseEntity.status(HttpStatus.OK)
                .body(precioVentaService.consultarPrecios(request));
    }

    @GetMapping("/{idVenta}")
    public ResponseEntity<VentaResponseDTO> getSaleById(@PathVariable Integer idVenta){
        return ResponseEntity.status(HttpStatus.OK)
                .body(ventaService.obtenerVentaPorId(idVenta));
    }

    @GetMapping("/variantes")
    public ResponseEntity<List<VarianteVentaResponseDTO>> findVariants(@RequestParam String busqueda,
                                                                       @RequestParam Integer idCanalVenta){
        return ResponseEntity.status(HttpStatus.OK)
                .body(ventaService.buscarSugerenciasParaVenta(busqueda, idCanalVenta));
    }
}
