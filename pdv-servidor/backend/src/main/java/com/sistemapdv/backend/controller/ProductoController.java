package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.request.ProductoRequestDTO;
import com.sistemapdv.backend.dto.response.*;
import com.sistemapdv.backend.service.PdfService;
import com.sistemapdv.backend.service.ProductoService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final ProductoService productoService;
    private final PdfService pdfService;

    @GetMapping("/{idProducto}")
    public ResponseEntity<ProductoResponseDTO> buscarPorId(@PathVariable Integer idProducto){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoService.buscarPorId(idProducto));
    }

    @GetMapping("/buscar")
    public ResponseEntity<ProductoResponseDTO> buscarPorNombre(@RequestParam String nombre){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoService.buscarPorNombre(nombre));
    }

    @GetMapping("/filtrar")
    public PagedModel<ProductoResponseDTO> buscarPorFiltros(@RequestParam(required = false) String nombre,
                                                            @RequestParam(required = false) Integer idCategoria,
                                                            @RequestParam(required = false) Boolean activo,
                                                            @PageableDefault(sort = "nombre", direction = Sort.Direction.ASC)
                                                                Pageable pageable){
        return new PagedModel<>(productoService.buscarPorFiltros(nombre, idCategoria, activo, pageable));
    }

    @GetMapping("/filtrar/nombre")
    public PagedModel<ProductoResponseDTO> filtrarPorNombre(@RequestParam String nombre,
                                                            @PageableDefault(sort = "nombre",
                                                                    direction = Sort.Direction.ASC)
                                                            Pageable pageable){
        return new PagedModel<>(productoService.filtrarPorNombre(nombre, pageable));
    }

    @GetMapping("/")
    public PagedModel<ProductoResponseDTO> obtenerProductos(@PageableDefault(sort = "nombre", direction = Sort.Direction.ASC)
                                                                Pageable pageable){
        Page<ProductoResponseDTO> productos = productoService.obtenerProductos(pageable);
        return new PagedModel<>(productos);
    }

    @GetMapping("{idProducto}/variantes")
    public ResponseEntity<List<VarianteProductoResponseDTO>> obtenerVariantesProducto(@PathVariable Integer idProducto){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoService.obtenerVariantesProducto(idProducto));
    }

    @PostMapping(value = "/", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductoResponseDTO> crearProducto(@Valid @ModelAttribute ProductoRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productoService.crearProducto(request));
    }

    @PatchMapping("/estado/{idProducto}")
    public ResponseEntity<ProductoResponseDTO> cambiarEstado(@PathVariable Integer idProducto,
                                                             @RequestParam boolean activo){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoService.cambiarEstado(idProducto, activo));
    }

    @PutMapping(value = "/{idProducto}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductoResponseDTO> actualizarProducto(@PathVariable Integer idProducto,
                                                                  @Valid @ModelAttribute ProductoRequestDTO request){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoService.actualizarProducto(idProducto, request));
    }

    @GetMapping("/{idProducto}/stock")
    public ResponseEntity<List<StockProductoResponseDTO>> obtenerStockProducto(@PathVariable Integer idProducto){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoService.obtenerStockProducto(idProducto));
    }

    @GetMapping("/{idProducto}/canales")
    public ResponseEntity<List<ProductoCanalResponseDTO>> obtenerCanalesVentaProducto(@PathVariable Integer idProducto){
        return ResponseEntity.status(HttpStatus.OK)
                .body(productoService.obtenerConfiguracionesProducto(idProducto));
    }

    @GetMapping("/exportar-pdf")
    public ResponseEntity<byte[]> exportarPdf(@RequestParam(required = false) String nombre,
                                              @RequestParam(required = false) Integer idCategoria,
                                              @RequestParam(required = false) Boolean activo){

        List<ProductoResponseDTO> productos = productoService.filtrarParaPdf(nombre, idCategoria, activo);

        byte[] pdf = pdfService.generarPdfProductos(productos);

        return ResponseEntity
                .status(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=listado-precios.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
