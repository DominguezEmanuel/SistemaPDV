package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.request.MovimientoStockRequestDTO;
import com.sistemapdv.backend.dto.request.StockRequestDTO;
import com.sistemapdv.backend.dto.response.MovimientoStockResponseDTO;
import com.sistemapdv.backend.dto.response.StockResponseDTO;
import com.sistemapdv.backend.service.MovimientoStockService;
import com.sistemapdv.backend.service.StockService;
import com.sistemapdv.backend.utils.enums.EstadoStock;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;
    private final MovimientoStockService movimientoService;

    @GetMapping("/{idStock}")
    public ResponseEntity<StockResponseDTO> obtenerPorId(@PathVariable Integer idStock) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(stockService.obtenerPorId(idStock));
    }

    @GetMapping("/")
    public PagedModel<StockResponseDTO> obtenerStocks(Pageable pageable) {

        Page<StockResponseDTO> registros = stockService.obtenerStocks(pageable);

        return new PagedModel<>(registros);
    }

    @GetMapping("/variante/{idVariante}")
    public ResponseEntity<List<StockResponseDTO>> obtenerPorVariante(@PathVariable Integer idVariante) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(stockService.obtenerPorVariante(idVariante));
    }

    @GetMapping("/canal/{idCanal}")
    public ResponseEntity<List<StockResponseDTO>> obtenerPorCanal(@PathVariable Integer idCanal) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(stockService.obtenerPorCanal(idCanal));
    }

    @GetMapping("/canal/{idCanal}/variante/{idVariante}")
    public ResponseEntity<StockResponseDTO> obtenerPorCanalVariante(@PathVariable Integer idCanal,
                                                                    @PathVariable Integer idVariante){
        return ResponseEntity.status(HttpStatus.OK)
                .body(stockService.obtenerPorCanalVariante(idCanal, idVariante));
    }

    @GetMapping("/filtrar")
    public PagedModel<StockResponseDTO> filtrarStock(@RequestParam (required = false) String nombre,
                                                     @RequestParam (required = false) Integer idCanal,
                                                     @RequestParam (required = false) EstadoStock estado,
                                                     Pageable pageable){
        Page<StockResponseDTO> registrosFiltrados = stockService.filtrarStock(nombre, idCanal, estado, pageable);

        return new PagedModel<>(registrosFiltrados);
    }

    @PostMapping("/")
    public ResponseEntity<StockResponseDTO> crearStock(@Valid @RequestBody StockRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(stockService.crearStock(request));
    }

    @PostMapping("{idStock}/movimientos")
    public ResponseEntity<MovimientoStockResponseDTO> crearMovimientoStock(@PathVariable Integer idStock,
                                                                           @Valid @RequestBody MovimientoStockRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movimientoService.registrarMovimiento(idStock, request));
    }
}
