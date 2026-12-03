package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.PagoDTO;
import com.sistemapdv.backend.dto.request.DetalleVentaRequestDTO;
import com.sistemapdv.backend.dto.request.VentaRequestDTO;
import com.sistemapdv.backend.dto.response.VentaResponseDTO;
import com.sistemapdv.backend.entity.Caja;
import com.sistemapdv.backend.entity.CanalVenta;
import com.sistemapdv.backend.entity.DetalleVenta;
import com.sistemapdv.backend.entity.Usuario;
import com.sistemapdv.backend.entity.Venta;
import com.sistemapdv.backend.exception.InvalidSaleException;
import com.sistemapdv.backend.mapper.DetalleVentaMapper;
import com.sistemapdv.backend.mapper.PagoMapper;
import com.sistemapdv.backend.mapper.VentaMapper;
import com.sistemapdv.backend.repository.*;
import com.sistemapdv.backend.utils.enums.EstadoCaja;
import com.sistemapdv.backend.utils.enums.MedioPago;
import com.sistemapdv.backend.utils.enums.TipoDetalle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductosVariosTests {

    private static final int ID_CAJA = 1;
    private static final int ID_CANAL = 1;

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

    @Spy
    DetalleVentaMapper detalleVentaMapper = new DetalleVentaMapper();
    @Spy
    VentaMapper ventaMapper = new VentaMapper();
    @Spy
    PagoMapper pagoMapper = new PagoMapper();

    @InjectMocks VentaService ventaService;

    @Test
    void ventaSoloConVarios_persisteCadaLineaYNoTocaStock() {

        stubDependenciasBase();

        VentaRequestDTO request = venta(
                vario("Manicuria", "2500.00", 2),
                vario(null, "1000.00", 1),
                vario("   ", "300.50", 3)
        );
        request.setPagos(List.of(pagoTransferencia("6901.50")));

        VentaResponseDTO response = ventaService.registrarVenta(request);

        assertThat(response.getSubtotal()).isEqualByComparingTo("6901.50");
        assertThat(response.getTotal()).isEqualByComparingTo("6901.50");
        assertThat(response.getDetalles()).hasSize(3);

        assertThat(response.getDetalles())
                .allSatisfy(detalle -> {
                    assertThat(detalle.getTipoDetalle()).isEqualTo(TipoDetalle.PRODUCTO_VARIO);
                    assertThat(detalle.getIdVariante()).isNull();
                    assertThat(detalle.getNombreVariante()).isNull();
                });

        assertThat(response.getDetalles().get(0).getNombreProducto()).isEqualTo("Manicuria");
        assertThat(response.getDetalles().get(1).getNombreProducto()).isEqualTo("PRODUCTO VARIO");
        assertThat(response.getDetalles().get(2).getNombreProducto()).isEqualTo("PRODUCTO VARIO");

        verify(detalleVentaRepository, times(3)).save(any(DetalleVenta.class));
        verifyNoInteractions(movimientoStockService);
    }

    @Test
    void ventaConVariosIdenticos_guardaLineasIndependientes() {

        stubDependenciasBase();

        VentaRequestDTO request = venta(
                vario("Servicio", "100.00", 1),
                vario("Servicio", "100.00", 1)
        );
        request.setPagos(List.of(pagoTransferencia("200.00")));

        VentaResponseDTO response = ventaService.registrarVenta(request);

        assertThat(response.getDetalles()).hasSize(2);
        verify(detalleVentaRepository, times(2)).save(any(DetalleVenta.class));
    }

    @Test
    void ventaConVariosQueSuperaElMaximoMonetario_lanzaInvalidSaleException() {

        stubDependenciasBase();

        VentaRequestDTO request = venta(
                vario("Primero", "50000000.00", 1),
                vario("Segundo", "50000000.00", 1)
        );
        request.setPagos(List.of(pagoTransferencia("100000000.00")));

        assertThatThrownBy(() -> ventaService.registrarVenta(request))
                .isInstanceOf(InvalidSaleException.class)
                .hasMessageContaining("subtotal de la venta");

        verify(ventaRepository, never()).save(any(Venta.class));
    }

    @Test
    void ventaConVarioEnElLimiteExacto_seRegistraCorrectamente() {

        stubDependenciasBase();

        VentaRequestDTO request = venta(vario("Servicio", "99999999.99", 1));
        request.setPagos(List.of(pagoTransferencia("99999999.99")));

        VentaResponseDTO response = ventaService.registrarVenta(request);

        assertThat(response.getSubtotal()).isEqualByComparingTo("99999999.99");
        assertThat(response.getTotal()).isEqualByComparingTo("99999999.99");
        verify(ventaRepository).save(any(Venta.class));
        verifyNoInteractions(movimientoStockService);
    }

    private void stubDependenciasBase() {

        CanalVenta canal = CanalVenta.builder()
                .idCanalVenta(ID_CANAL)
                .nombre("Local Fisico")
                .build();

        Caja caja = Caja.builder()
                .idCaja(ID_CAJA)
                .estado(EstadoCaja.ABIERTA)
                .build();

        Usuario usuario = Usuario.builder()
                .idUsuario(1)
                .build();

        when(canalVentaRepository.findById(ID_CANAL)).thenReturn(Optional.of(canal));
        when(cajaRepository.findById(ID_CAJA)).thenReturn(Optional.of(caja));
        when(authenticationService.obtenerUsuarioAutenticado()).thenReturn(usuario);

        when(varianteProductoRepository.findAllByIdWithProducto(anyCollection()))
                .thenReturn(List.of());
        when(productoCanalRepository
                .findByProductoIdProductoInAndCanalVentaIdCanalVenta(anyCollection(), anyInt()))
                .thenReturn(List.of());
        when(stockRepository
                .findByVarianteProductoIdVarianteInAndCanalVentaIdCanalVenta(anyCollection(), anyInt()))
                .thenReturn(List.of());
    }

    private VentaRequestDTO venta(DetalleVentaRequestDTO... detalles) {

        VentaRequestDTO request = new VentaRequestDTO();
        request.setIdCaja(ID_CAJA);
        request.setIdCanalVenta(ID_CANAL);
        request.setDescuento(BigDecimal.ZERO);
        request.setDetalles(List.of(detalles));

        return request;
    }

    private DetalleVentaRequestDTO vario(String descripcion, String precio, int cantidad) {

        DetalleVentaRequestDTO detalle = new DetalleVentaRequestDTO();
        detalle.setTipoDetalle(TipoDetalle.PRODUCTO_VARIO);
        detalle.setDescripcion(descripcion);
        detalle.setPrecioUnitario(new BigDecimal(precio));
        detalle.setCantidad(cantidad);

        return detalle;
    }

    private PagoDTO pagoTransferencia(String importe) {

        return PagoDTO.builder()
                .medioPago(MedioPago.TRANSFERENCIA)
                .importe(new BigDecimal(importe))
                .build();
    }
}
