package com.sistemapdv.backend.dto.request;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.PagoDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class VentaRequestDTO {

    @NotNull(message = "La caja es obligatoria")
    @Positive(message = "El ID de la caja debe ser mayor a cero")
    private Integer idCaja;

    @NotNull(message = "El canal de venta es obligatorio")
    @Positive(message = "El ID del canal de venta debe ser mayor a cero")
    private Integer idCanalVenta;

    @NotNull(message = "El descuento es obligatorio")
    @DecimalMin(message = "El descuento no puede ser menor a cero", value = "0.0")
    private BigDecimal descuento;

    @NotEmpty(message = "Debe enviar al menos un detalle de venta")
    @Valid
    private List<DetalleVentaDTO> detalles;

    @NotEmpty(message = "Debe enviar al menos un pago de la venta")
    @Valid
    private List<PagoDTO> pagos;

    @DecimalMin(
            message = "El monto recibido en efectivo no puede ser menor a cero",
            value = "0.0"
    )
    private BigDecimal montoRecibidoEfectivo;
}
