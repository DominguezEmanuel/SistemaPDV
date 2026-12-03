package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.request.CalculoPreciosRequest;
import com.sistemapdv.backend.dto.request.DetalleVentaRequestDTO;
import com.sistemapdv.backend.entity.CanalVenta;
import com.sistemapdv.backend.entity.Producto;
import com.sistemapdv.backend.entity.VarianteProducto;
import com.sistemapdv.backend.mapper.DetalleVentaMapper;
import com.sistemapdv.backend.model.venta.DetalleVentaProcesado;
import com.sistemapdv.backend.model.venta.ProductoVarioProcesado;
import com.sistemapdv.backend.repository.CanalVentaRepository;
import com.sistemapdv.backend.utils.enums.TipoDetalle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrecioVentaServiceTest {

    @Mock VentaService ventaService;
    @Mock CanalVentaRepository canalVentaRepository;

    @Spy
    DetalleVentaMapper detalleVentaMapper = new DetalleVentaMapper();

    @InjectMocks PrecioVentaService precioVentaService;

    @Test
    void calcularPrecios_sumaLosVariosAlUmbralMayorista() {

        CanalVenta canal = canal();
        DetalleVentaRequestDTO productoRequest = productoRequest();
        DetalleVentaRequestDTO varioRequest = varioRequest();

        CalculoPreciosRequest request = new CalculoPreciosRequest();
        request.setIdCanalVenta(1);
        request.setDetalles(List.of(productoRequest, varioRequest));

        DetalleVentaProcesado procesado = detalleProcesado();
        ProductoVarioProcesado varioProcesado = varioProcesado();

        when(canalVentaRepository.findById(1)).thenReturn(Optional.of(canal));
        when(ventaService.filtrarProductos(any())).thenReturn(List.of(productoRequest));
        when(ventaService.procesarProductosVarios(any())).thenReturn(List.of(varioProcesado));
        when(ventaService.agruparDetalles(anyList())).thenReturn(List.of(productoRequest));
        when(ventaService.procesarDetallesVenta(anyList(), eq(canal)))
                .thenReturn(List.of(procesado));
        when(ventaService.obtenerTotalVenta(any())).thenReturn(new BigDecimal("10000.00"));
        when(ventaService.obtenerTotalProductosVarios(any())).thenReturn(new BigDecimal("6000.00"));

        List<DetalleVentaDTO> resultado = precioVentaService.consultarPrecios(request);

        ArgumentCaptor<BigDecimal> totalCaptor = ArgumentCaptor.forClass(BigDecimal.class);
        verify(ventaService).verificarTipoVenta(any(), eq(canal), totalCaptor.capture());

        assertThat(totalCaptor.getValue()).isEqualByComparingTo("16000.00");
        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getTipoDetalle()).isEqualTo(TipoDetalle.PRODUCTO);
        assertThat(resultado.get(0).getIdVariante()).isEqualTo(10);
    }

    @Test
    void calcularPrecios_soloVarios_devuelveListaVacia() {

        CanalVenta canal = canal();
        DetalleVentaRequestDTO varioRequest = varioRequest();

        CalculoPreciosRequest request = new CalculoPreciosRequest();
        request.setIdCanalVenta(1);
        request.setDetalles(List.of(varioRequest));

        ProductoVarioProcesado varioProcesado = varioProcesado();

        when(canalVentaRepository.findById(1)).thenReturn(Optional.of(canal));
        when(ventaService.filtrarProductos(any())).thenReturn(List.of());
        when(ventaService.procesarProductosVarios(any())).thenReturn(List.of(varioProcesado));
        when(ventaService.agruparDetalles(anyList())).thenReturn(List.of());
        when(ventaService.procesarDetallesVenta(anyList(), eq(canal))).thenReturn(List.of());
        when(ventaService.obtenerTotalVenta(any())).thenReturn(BigDecimal.ZERO);
        when(ventaService.obtenerTotalProductosVarios(any())).thenReturn(new BigDecimal("6000.00"));

        List<DetalleVentaDTO> resultado = precioVentaService.consultarPrecios(request);

        assertThat(resultado).isEmpty();
        verify(ventaService).verificarTipoVenta(any(), eq(canal), any());
    }

    private CanalVenta canal() {
        return CanalVenta.builder()
                .idCanalVenta(1)
                .nombre("Local Fisico")
                .build();
    }

    private DetalleVentaRequestDTO productoRequest() {
        DetalleVentaRequestDTO detalle = new DetalleVentaRequestDTO();
        detalle.setTipoDetalle(TipoDetalle.PRODUCTO);
        detalle.setIdVariante(10);
        detalle.setCantidad(2);
        return detalle;
    }

    private DetalleVentaRequestDTO varioRequest() {
        DetalleVentaRequestDTO detalle = new DetalleVentaRequestDTO();
        detalle.setTipoDetalle(TipoDetalle.PRODUCTO_VARIO);
        detalle.setDescripcion("Servicio");
        detalle.setPrecioUnitario(new BigDecimal("6000.00"));
        detalle.setCantidad(1);
        return detalle;
    }

    private DetalleVentaProcesado detalleProcesado() {
        Producto producto = Producto.builder()
                .idProducto(1)
                .nombre("Producto")
                .build();

        VarianteProducto variante = VarianteProducto.builder()
                .idVariante(10)
                .nombre("Variante")
                .producto(producto)
                .build();

        DetalleVentaProcesado procesado = new DetalleVentaProcesado();
        procesado.setProducto(producto);
        procesado.setVariante(variante);
        procesado.setCantidad(2);
        procesado.setPrecioUnitario(new BigDecimal("5000.00"));
        procesado.setSubtotal(new BigDecimal("10000.00"));

        return procesado;
    }

    private ProductoVarioProcesado varioProcesado() {
        return new ProductoVarioProcesado(
                "Servicio",
                1,
                new BigDecimal("6000.00"),
                new BigDecimal("6000.00")
        );
    }
}
