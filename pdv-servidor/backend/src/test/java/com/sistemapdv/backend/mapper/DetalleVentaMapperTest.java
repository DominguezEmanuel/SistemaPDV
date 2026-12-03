package com.sistemapdv.backend.mapper;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.entity.DetalleVenta;
import com.sistemapdv.backend.entity.Producto;
import com.sistemapdv.backend.entity.VarianteProducto;
import com.sistemapdv.backend.entity.Venta;
import com.sistemapdv.backend.model.venta.DetalleVentaProcesado;
import com.sistemapdv.backend.model.venta.ProductoVarioProcesado;
import com.sistemapdv.backend.utils.enums.TipoDetalle;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class DetalleVentaMapperTest {

    private final DetalleVentaMapper mapper = new DetalleVentaMapper();

    @Test
    void toDetalleVenta_productoAsignaTipoYVariante() {

        Producto producto = producto();
        VarianteProducto variante = variante(producto);

        DetalleVentaProcesado procesado = new DetalleVentaProcesado();
        procesado.setVariante(variante);
        procesado.setProducto(producto);
        procesado.setCantidad(2);
        procesado.setPrecioUnitario(new BigDecimal("100.00"));
        procesado.setSubtotal(new BigDecimal("200.00"));

        DetalleVenta entity = mapper.toDetalleVenta(procesado, venta());

        assertThat(entity.getTipoDetalle()).isEqualTo(TipoDetalle.PRODUCTO);
        assertThat(entity.getVariante()).isSameAs(variante);
        assertThat(entity.getDescripcion()).isNull();
        assertThat(entity.getCantidad()).isEqualTo(2);
        assertThat(entity.getSubtotal()).isEqualByComparingTo("200.00");
    }

    @Test
    void toDetalleVenta_productoVarioAsignaTipoYDescripcion() {

        ProductoVarioProcesado vario = new ProductoVarioProcesado(
                "Servicio",
                2,
                new BigDecimal("100.00"),
                new BigDecimal("200.00")
        );

        DetalleVenta entity = mapper.toDetalleVenta(vario, venta());

        assertThat(entity.getTipoDetalle()).isEqualTo(TipoDetalle.PRODUCTO_VARIO);
        assertThat(entity.getVariante()).isNull();
        assertThat(entity.getDescripcion()).isEqualTo("Servicio");
        assertThat(entity.getCantidad()).isEqualTo(2);
        assertThat(entity.getSubtotal()).isEqualByComparingTo("200.00");
    }

    @Test
    void toResponseDTO_productoVarioSinDescripcionUsaEtiquetaPorDefecto() {

        DetalleVenta entity = DetalleVenta.builder()
                .idDetalleVenta(1)
                .tipoDetalle(TipoDetalle.PRODUCTO_VARIO)
                .descripcion(null)
                .cantidad(1)
                .precioUnitario(new BigDecimal("100.00"))
                .subtotal(new BigDecimal("100.00"))
                .build();

        DetalleVentaDTO dto = DetalleVentaMapper.toResponseDTO(entity);

        assertThat(dto.getTipoDetalle()).isEqualTo(TipoDetalle.PRODUCTO_VARIO);
        assertThat(dto.getNombreProducto()).isEqualTo("PRODUCTO VARIO");
        assertThat(dto.getIdVariante()).isNull();
        assertThat(dto.getNombreVariante()).isNull();
    }

    @Test
    void toResponseDTO_productoVarioConDescripcionUsaLaDescripcion() {

        DetalleVenta entity = DetalleVenta.builder()
                .idDetalleVenta(1)
                .tipoDetalle(TipoDetalle.PRODUCTO_VARIO)
                .descripcion("Servicio")
                .cantidad(1)
                .precioUnitario(new BigDecimal("100.00"))
                .subtotal(new BigDecimal("100.00"))
                .build();

        DetalleVentaDTO dto = DetalleVentaMapper.toResponseDTO(entity);

        assertThat(dto.getNombreProducto()).isEqualTo("Servicio");
        assertThat(dto.getDescripcion()).isEqualTo("Servicio");
    }

    @Test
    void toResponseDTO_productoUsaDatosDeLaVariante() {

        Producto producto = producto();
        VarianteProducto variante = variante(producto);

        DetalleVenta entity = DetalleVenta.builder()
                .idDetalleVenta(1)
                .tipoDetalle(TipoDetalle.PRODUCTO)
                .variante(variante)
                .cantidad(2)
                .precioUnitario(new BigDecimal("100.00"))
                .subtotal(new BigDecimal("200.00"))
                .build();

        DetalleVentaDTO dto = DetalleVentaMapper.toResponseDTO(entity);

        assertThat(dto.getTipoDetalle()).isEqualTo(TipoDetalle.PRODUCTO);
        assertThat(dto.getIdVariante()).isEqualTo(10);
        assertThat(dto.getNombreVariante()).isEqualTo("Variante");
        assertThat(dto.getNombreProducto()).isEqualTo("Producto");
    }

    @Test
    void toConsultaPreciosDTO_marcaProductoYCalculaSubtotal() {

        Producto producto = producto();
        VarianteProducto variante = variante(producto);

        DetalleVentaProcesado procesado = new DetalleVentaProcesado();
        procesado.setProducto(producto);
        procesado.setVariante(variante);
        procesado.setCantidad(3);
        procesado.setPrecioUnitario(new BigDecimal("10.50"));
        procesado.setSubtotal(new BigDecimal("31.50"));

        DetalleVentaDTO dto = mapper.toConsultaPreciosDTO(procesado);

        assertThat(dto.getTipoDetalle()).isEqualTo(TipoDetalle.PRODUCTO);
        assertThat(dto.getDescripcion()).isNull();
        assertThat(dto.getIdVariante()).isEqualTo(10);
        assertThat(dto.getNombreVariante()).isEqualTo("Variante");
        assertThat(dto.getNombreProducto()).isEqualTo("Producto");
        assertThat(dto.getCantidad()).isEqualTo(3);
        assertThat(dto.getSubtotal()).isEqualByComparingTo("31.50");
    }

    private Venta venta() {
        return Venta.builder()
                .idVenta(1)
                .fechaHora(OffsetDateTime.now())
                .build();
    }

    private Producto producto() {
        return Producto.builder()
                .idProducto(1)
                .nombre("Producto")
                .build();
    }

    private VarianteProducto variante(Producto producto) {
        return VarianteProducto.builder()
                .idVariante(10)
                .nombre("Variante")
                .producto(producto)
                .build();
    }
}
