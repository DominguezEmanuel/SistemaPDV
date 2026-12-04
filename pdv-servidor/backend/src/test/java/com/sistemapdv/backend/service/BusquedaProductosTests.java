package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.response.VarianteVentaResponseDTO;
import com.sistemapdv.backend.entity.Producto;
import com.sistemapdv.backend.entity.Stock;
import com.sistemapdv.backend.entity.VarianteProducto;
import com.sistemapdv.backend.mapper.DetalleVentaMapper;
import com.sistemapdv.backend.mapper.PagoMapper;
import com.sistemapdv.backend.mapper.VentaMapper;
import com.sistemapdv.backend.repository.CajaRepository;
import com.sistemapdv.backend.repository.CanalVentaRepository;
import com.sistemapdv.backend.repository.DetalleVentaRepository;
import com.sistemapdv.backend.repository.PagoRepository;
import com.sistemapdv.backend.repository.ProductoCanalRepository;
import com.sistemapdv.backend.repository.ProductoRepository;
import com.sistemapdv.backend.repository.StockRepository;
import com.sistemapdv.backend.repository.VarianteProductoRepository;
import com.sistemapdv.backend.repository.VentaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusquedaProductosTests {

    private static final int ID_CANAL = 1;
    private static final int ID_PRODUCTO = 1;

    @Mock AuthenticationService authenticationService;
    @Mock MovimientoStockService movimientoStockService;
    @Mock MovimientoCajaService movimientoCajaService;
    @Mock VentaRepository ventaRepository;
    @Mock CajaRepository cajaRepository;
    @Mock VarianteProductoRepository varianteProductoRepository;
    @Mock DetalleVentaRepository detalleVentaRepository;
    @Mock CanalVentaRepository canalVentaRepository;
    @Mock StockRepository stockRepository;
    @Mock ProductoCanalRepository productoCanalRepository;
    @Mock ProductoRepository productoRepository;
    @Mock PagoRepository pagoRepository;

    @Spy DetalleVentaMapper detalleVentaMapper = new DetalleVentaMapper();
    @Spy VentaMapper ventaMapper = new VentaMapper();
    @Spy PagoMapper pagoMapper = new PagoMapper();

    @InjectMocks VentaService ventaService;

    @Test
    void codigoBarrasExactoDevuelveSoloLaVarianteEscaneada() {

        Producto producto = producto();
        VarianteProducto escaneada = variante(10, "Talle S", "111", producto, true);

        when(canalVentaRepository.existsById(ID_CANAL)).thenReturn(true);
        when(varianteProductoRepository.findByCodigoBarras("111"))
                .thenReturn(Optional.of(escaneada));
        when(productoCanalRepository
                .existsByProductoIdProductoAndCanalVentaIdCanalVenta(ID_PRODUCTO, ID_CANAL))
                .thenReturn(true);
        when(stockRepository
                .findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(10, ID_CANAL))
                .thenReturn(Optional.of(stock(escaneada, 5)));

        List<VarianteVentaResponseDTO> resultado =
                ventaService.buscarSugerenciasParaVenta("111", ID_CANAL);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getIdVariante()).isEqualTo(10);
        assertThat(resultado.get(0).getCodigoBarras()).isEqualTo("111");
        assertThat(resultado.get(0).getStockDisponible()).isEqualTo(5);

        verify(varianteProductoRepository, never())
                .findActivasByProductoIdsWithProducto(anyCollection());
    }

    @Test
    void codigoBarrasExactoSinStockDevuelveLaVarianteConStockCero() {

        Producto producto = producto();
        VarianteProducto escaneada = variante(10, "Talle S", "111", producto, true);

        when(canalVentaRepository.existsById(ID_CANAL)).thenReturn(true);
        when(varianteProductoRepository.findByCodigoBarras("111"))
                .thenReturn(Optional.of(escaneada));
        when(productoCanalRepository
                .existsByProductoIdProductoAndCanalVentaIdCanalVenta(ID_PRODUCTO, ID_CANAL))
                .thenReturn(true);
        when(stockRepository
                .findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(10, ID_CANAL))
                .thenReturn(Optional.empty());

        List<VarianteVentaResponseDTO> resultado =
                ventaService.buscarSugerenciasParaVenta("111", ID_CANAL);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getStockDisponible()).isZero();
    }

    @Test
    void codigoBarrasDeVarianteInactivaNoDevuelveResultados() {

        Producto producto = producto();
        VarianteProducto escaneada = variante(10, "Talle S", "111", producto, false);

        when(canalVentaRepository.existsById(ID_CANAL)).thenReturn(true);
        when(varianteProductoRepository.findByCodigoBarras("111"))
                .thenReturn(Optional.of(escaneada));

        List<VarianteVentaResponseDTO> resultado =
                ventaService.buscarSugerenciasParaVenta("111", ID_CANAL);

        assertThat(resultado).isEmpty();
    }

    @Test
    void busquedaPorNombreDevuelveTodasLasVariantesDelProducto() {

        Producto producto = producto();
        VarianteProducto primera = variante(10, "Talle S", "111", producto, true);
        VarianteProducto segunda = variante(11, "Talle M", "222", producto, true);

        when(canalVentaRepository.existsById(ID_CANAL)).thenReturn(true);
        when(varianteProductoRepository.findByCodigoBarras("Remera"))
                .thenReturn(Optional.empty());
        when(productoRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(producto)));
        when(varianteProductoRepository
                .findActivasByProductoIdsWithProducto(anyCollection()))
                .thenReturn(List.of(primera, segunda));
        when(stockRepository
                .findByVarianteProductoIdVarianteInAndCanalVentaIdCanalVentaAndCantidadDisponibleGreaterThan(
                        anyCollection(), eq(ID_CANAL), eq(0)))
                .thenReturn(List.of(stock(primera, 3), stock(segunda, 4)));

        List<VarianteVentaResponseDTO> resultado =
                ventaService.buscarSugerenciasParaVenta("Remera", ID_CANAL);

        assertThat(resultado)
                .extracting(VarianteVentaResponseDTO::getCodigoBarras)
                .containsExactlyInAnyOrder("111", "222");
    }

    private Producto producto() {
        return Producto.builder()
                .idProducto(ID_PRODUCTO)
                .nombre("Remera")
                .precioMinorista(new BigDecimal("100.00"))
                .activo(true)
                .build();
    }

    private VarianteProducto variante(Integer id, String nombre, String codigoBarras,
                                       Producto producto, boolean activo) {
        return VarianteProducto.builder()
                .idVariante(id)
                .nombre(nombre)
                .codigoBarras(codigoBarras)
                .activo(activo)
                .producto(producto)
                .build();
    }

    private Stock stock(VarianteProducto variante, int cantidadDisponible) {
        return Stock.builder()
                .varianteProducto(variante)
                .cantidadDisponible(cantidadDisponible)
                .build();
    }
}
