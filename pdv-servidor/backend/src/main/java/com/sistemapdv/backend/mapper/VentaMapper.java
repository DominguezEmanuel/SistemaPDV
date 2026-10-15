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

    private final DetalleVentaMapper detalleVentaMapper;
    private final PagoMapper pagoMapper;

    public Venta toVenta(Caja caja, Usuario usuario, BigDecimal subtotal, BigDecimal descuento){
        Venta venta = Venta.builder()
                .fechaHora(OffsetDateTime.now())
                .subtotal(subtotal)
                .descuento(descuento)
                .total(subtotal.subtract(descuento))
                .estado(EstadoVenta.COMPLETADA)
                .usuario(usuario)
                .caja(caja)
                .build();
        return venta;
    }

    public VentaResponseDTO toResponseDTO(Venta venta,
                                          List<DetalleVentaDTO> detalles,
                                          List<PagoDTO> pagos,
                                          BigDecimal vuelto){
        VentaResponseDTO responseDTO = VentaResponseDTO.builder()
                .idVenta(venta.getIdVenta())
                .fechaHora(FormatterDates.formatearFechaRegistro(venta.getFechaHora()))
                .idUsuario(venta.getUsuario().getIdUsuario())
                .nombreUsuario(venta.getUsuario().getNombre() + venta.getUsuario().getApellido())
                .idCaja(venta.getCaja().getIdCaja())
                .subtotal(venta.getSubtotal())
                .descuento(venta.getDescuento())
                .total(venta.getTotal())
                .vuelto(vuelto)
                .estado(venta.getEstado())
                .detalles(detalles)
                .pagos(pagos)
                .build();

        return responseDTO;
    }

    public VentaResponseDTO toResponseDTO(Venta venta){
        VentaResponseDTO responseDTO = VentaResponseDTO.builder()
                .idVenta(venta.getIdVenta())
                .fechaHora(FormatterDates.obtenerSoloHora(venta.getFechaHora()))
                .idUsuario(venta.getUsuario().getIdUsuario())
                .nombreUsuario(venta.getUsuario().getNombre() + venta.getUsuario().getApellido())
                .idCaja(venta.getCaja().getIdCaja())
                .subtotal(venta.getSubtotal())
                .descuento(venta.getDescuento())
                .total(venta.getTotal())
                .estado(venta.getEstado())
                .detalles(venta.getDetalles().stream()
                        .map(detalleVentaMapper::toResponseDTO)
                        .toList())
                .pagos(venta.getPagos().stream()
                        .map(pagoMapper::toResponseDTO)
                        .toList())
                .build();

        return responseDTO;
    }

    public VentaResponseDTO toResponseSinVuelto(Venta venta,
                                          List<DetalleVentaDTO> detalles,
                                          List<PagoDTO> pagos){
        VentaResponseDTO responseDTO = VentaResponseDTO.builder()
                .idVenta(venta.getIdVenta())
                .fechaHora(FormatterDates.formatearFechaRegistro(venta.getFechaHora()))
                .idUsuario(venta.getUsuario().getIdUsuario())
                .nombreUsuario(venta.getUsuario().getNombre() + venta.getUsuario().getApellido())
                .idCaja(venta.getCaja().getIdCaja())
                .subtotal(venta.getSubtotal())
                .descuento(venta.getDescuento())
                .total(venta.getTotal())
                .estado(venta.getEstado())
                .detalles(detalles)
                .pagos(pagos)
                .build();

        return responseDTO;
    }

    public VarianteVentaResponseDTO toVarianteVenta(VarianteProducto variante, Stock stock){
        VarianteVentaResponseDTO varianteVenta = VarianteVentaResponseDTO.builder()
                .idVariante(variante.getIdVariante())
                .nombreVariante(variante.getNombre())
                .nombreProducto(variante.getProducto().getNombre())
                .codigoBarras(variante.getCodigoBarras())
                .precioUnitario(variante.getProducto().getPrecioMinorista())
                .stockDisponible(stock.getCantidadDisponible())
                .build();
        return varianteVenta;
    }
}
