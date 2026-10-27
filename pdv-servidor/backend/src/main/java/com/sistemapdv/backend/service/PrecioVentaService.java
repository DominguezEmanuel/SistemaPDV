package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.request.CalculoPreciosRequest;
import com.sistemapdv.backend.entity.CanalVenta;
import com.sistemapdv.backend.entity.Producto;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.DetalleVentaMapper;
import com.sistemapdv.backend.model.venta.DetalleVentaProcesado;
import com.sistemapdv.backend.repository.CanalVentaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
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

        List<DetalleVentaDTO> detallesAgrupados = ventaService.agruparDetalles(request.getDetalles());

        List<DetalleVentaProcesado> detallesProcesados = ventaService.procesarDetallesVenta(
                detallesAgrupados,
                canalVenta
        );

        // Agrupación por producto
        Map<Producto, List<DetalleVentaProcesado>> grupos =
                detallesProcesados.stream()
                        .collect(Collectors.groupingBy(DetalleVentaProcesado::getProducto));

        ventaService.verificarTipoVenta(grupos, canalVenta);

        return obtenerDetallesActualizados(grupos);
    }

    private List<DetalleVentaDTO> obtenerDetallesActualizados(Map<Producto, List<DetalleVentaProcesado>> grupos){

        List<DetalleVentaDTO> detallesResponse = new ArrayList<>();

        for (Map.Entry<Producto, List<DetalleVentaProcesado>> entry : grupos.entrySet()){

            List<DetalleVentaProcesado> detalles = entry.getValue();

            for(DetalleVentaProcesado detalle : detalles){

                DetalleVentaDTO detalleActualizado = detalleVentaMapper.toConsultaDTO(detalle);

                detallesResponse.add(detalleActualizado);
            }
        }

        return detallesResponse;
    }
}
