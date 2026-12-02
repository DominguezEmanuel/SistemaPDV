package com.sistemapdv.backend.mapper;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.entity.DetalleVenta;
import com.sistemapdv.backend.entity.Venta;
import com.sistemapdv.backend.model.venta.DetalleVentaProcesado;
import com.sistemapdv.backend.model.venta.ProductoVarioProcesado;
import com.sistemapdv.backend.utils.enums.TipoDetalle;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DetalleVentaMapper {

    public DetalleVenta toDetalleVenta(DetalleVentaProcesado detalle, Venta venta){
        return DetalleVenta.builder()
                .cantidad(detalle.getCantidad())
                .precioUnitario(detalle.getPrecioUnitario())
                .subtotal(detalle.getSubtotal())
                .tipoDetalle(TipoDetalle.PRODUCTO)
                .venta(venta)
                .variante(detalle.getVariante())
                .build();
    }

    public DetalleVenta toDetalleVenta(ProductoVarioProcesado vario, Venta venta){
        return DetalleVenta.builder()
                .cantidad(vario.getCantidad())
                .precioUnitario(vario.getPrecioUnitario())
                .subtotal(vario.getSubtotal())
                .descripcion(vario.getDescripcion())
                .tipoDetalle(TipoDetalle.PRODUCTO_VARIO)
                .venta(venta)
                .variante(null)
                .build();
    }

    public DetalleVentaDTO toConsultaPreciosDTO(DetalleVentaProcesado detalle){
        return DetalleVentaDTO.builder()
                .idDetalleVenta(null)
                .tipoDetalle(TipoDetalle.PRODUCTO)
                .descripcion(null)
                .idVariante(detalle.getVariante().getIdVariante())
                .nombreVariante(detalle.getVariante().getNombre())
                .nombreProducto(detalle.getProducto().getNombre())
                .cantidad(detalle.getCantidad())
                .precioUnitario(detalle.getPrecioUnitario())
                .subtotal(
                        detalle.getPrecioUnitario()
                                .multiply(BigDecimal.valueOf(detalle.getCantidad()))
                )
                .build();
    }

    public static DetalleVentaDTO toResponseDTO(DetalleVenta detalle){
        DetalleVentaDTO.DetalleVentaDTOBuilder builder = DetalleVentaDTO.builder()
                .idDetalleVenta(detalle.getIdDetalleVenta())
                .tipoDetalle(detalle.getTipoDetalle())
                .descripcion(detalle.getDescripcion())
                .cantidad(detalle.getCantidad())
                .precioUnitario(detalle.getPrecioUnitario())
                .subtotal(detalle.getSubtotal());

        if(detalle.getTipoDetalle().equals(TipoDetalle.PRODUCTO_VARIO)){
            builder.idVariante(null)
                    .nombreVariante(null)
                    .nombreProducto(detalle.getDescripcion() != null
                        ? detalle.getDescripcion()
                        : "PRODUCTO VARIO");
        }else{
            builder.idVariante(detalle.getVariante().getIdVariante())
                    .nombreVariante(detalle.getVariante().getNombre())
                    .nombreProducto(detalle.getVariante().getProducto().getNombre());
        }

        return builder.build();
    }
}
