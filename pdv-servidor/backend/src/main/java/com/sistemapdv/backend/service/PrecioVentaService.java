package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.request.CalculoPreciosRequest;
import com.sistemapdv.backend.dto.request.DetalleVentaRequestDTO;
import com.sistemapdv.backend.entity.CanalVenta;
import com.sistemapdv.backend.entity.Producto;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.DetalleVentaMapper;
import com.sistemapdv.backend.model.venta.DetalleVentaProcesado;
import com.sistemapdv.backend.model.venta.ProductoVarioProcesado;
import com.sistemapdv.backend.repository.CanalVentaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class PrecioVentaService {

    private final VentaService ventaService;
    private final CanalVentaRepository canalVentaRepository;
    private final DetalleVentaMapper detalleVentaMapper;

    @Transactional(readOnly = true)
    public List<DetalleVentaDTO> consultarPrecios(CalculoPreciosRequest request){

        CanalVenta canalVenta = canalVentaRepository.findById(request.getIdCanalVenta())
                .orElseThrow( () -> new ResourceNotFoundException("Canal con ID "
                        + request.getIdCanalVenta() + " no encontrado"));

        List<DetalleVentaRequestDTO> productos = ventaService.filtrarProductos(request.getDetalles());

        List<ProductoVarioProcesado> varios = ventaService.procesarProductosVarios(request.getDetalles());

        List<DetalleVentaRequestDTO> detallesAgrupados = ventaService.agruparDetalles(productos);

        List<DetalleVentaProcesado> detallesProcesados = ventaService.procesarDetallesVenta(
                detallesAgrupados,
                canalVenta
        );

        // Agrupación por producto
        Map<Producto, List<DetalleVentaProcesado>> grupos =
                detallesProcesados.stream()
                        .collect(Collectors.groupingBy(DetalleVentaProcesado::getProducto));

        BigDecimal total = ventaService.obtenerTotalVenta(grupos)
                        .add(ventaService.obtenerTotalProductosVarios(varios));

        ventaService.verificarTipoVenta(grupos, canalVenta, total);

        return obtenerDetallesActualizados(grupos);
    }

    private List<DetalleVentaDTO> obtenerDetallesActualizados(Map<Producto, List<DetalleVentaProcesado>> grupos){
        return grupos.values().stream()
                .flatMap(List::stream)
                .map(detalleVentaMapper::toConsultaPreciosDTO)
                .toList();
    }
}
