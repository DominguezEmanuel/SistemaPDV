package com.sistemapdv.backend.dto.request;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CalculoPreciosRequest {

    @NotNull(message = "El canal de venta es obligatorio")
    @Positive(message = "El ID del canal de venta debe ser mayor a cero")
    private Integer idCanalVenta;

    @NotEmpty(message = "Debe enviar al menos un detalle de venta")
    @Valid
    private List<DetalleVentaRequestDTO> detalles;
}
