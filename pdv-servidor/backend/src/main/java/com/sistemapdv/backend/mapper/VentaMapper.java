package com.sistemapdv.backend.mapper;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.PagoDTO;
import com.sistemapdv.backend.dto.response.VarianteVentaResponseDTO;
import com.sistemapdv.backend.dto.response.VentaResponseDTO;
import com.sistemapdv.backend.entity.*;
import com.sistemapdv.backend.utils.FormatterDates;
import com.sistemapdv.backend.utils.enums.EstadoVenta;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@AllArgsConstructor
@Component
public class VentaMapper {

    public Venta toVenta(Caja caja, Usuario usuario, BigDecimal subtotal, BigDecimal descuento){
        return Venta.builder()
                .fechaHora(OffsetDateTime.now())
                .subtotal(subtotal)
                .descuento(descuento)
                .total(subtotal.subtract(descuento))
                .estado(EstadoVenta.COMPLETADA)
                .usuario(usuario)
                .caja(caja)
                .build();
    }

    public VentaResponseDTO toResponseDTO(Venta venta,
                                          List<DetalleVentaDTO> detalles,
                                          List<PagoDTO> pagos,
                                          BigDecimal vuelto){
        return VentaResponseDTO.builder()
                .idVenta(venta.getIdVenta())
                .fechaHora(FormatterDates.formatearFechaRegistro(venta.getFechaHora()))
                .subtotal(venta.getSubtotal())
                .descuento(venta.getDescuento())
                .total(venta.getTotal())
                .vuelto(vuelto)
                .estado(venta.getEstado())
                .detalles(detalles)
                .pagos(pagos)
                .build();
    }

    public VentaResponseDTO toResponseDTO(Venta venta){
        return VentaResponseDTO.builder()
                .idVenta(venta.getIdVenta())
                .fechaHora(FormatterDates.obtenerSoloHora(venta.getFechaHora()))
                .subtotal(venta.getSubtotal())
                .descuento(venta.getDescuento())
                .total(venta.getTotal())
                .estado(venta.getEstado())
                .build();
    }

    public VentaResponseDTO toResponseDTO(Venta venta,
                                          List<DetalleVentaDTO> detalles,
                                          List<PagoDTO> pagos){
        return VentaResponseDTO.builder()
                .idVenta(venta.getIdVenta())
                .fechaHora(FormatterDates.formatearFechaRegistro(venta.getFechaHora()))
                .subtotal(venta.getSubtotal())
                .descuento(venta.getDescuento())
                .total(venta.getTotal())
                .estado(venta.getEstado())
                .detalles(detalles)
                .pagos(pagos)
                .build();
    }

    public VarianteVentaResponseDTO toVarianteVenta(VarianteProducto variante, Stock stock){
        return toVarianteVenta(
                variante,
                stock != null ? stock.getCantidadDisponible() : 0
        );
    }

    public VarianteVentaResponseDTO toVarianteVenta(VarianteProducto variante,
                                                    Integer stockDisponible){
        return VarianteVentaResponseDTO.builder()
                .idVariante(variante.getIdVariante())
                .nombreVariante(variante.getNombre())
                .nombreProducto(variante.getProducto().getNombre())
                .codigoBarras(variante.getCodigoBarras())
                .precioUnitario(variante.getProducto().getPrecioMinorista())
                .stockDisponible(stockDisponible)
                .build();
    }
}
