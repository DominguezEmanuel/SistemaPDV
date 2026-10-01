package com.sistemapdv.backend.dto.request;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CalculoPreciosRequest {

    @NotNull(message = "El canal de venta es obligatorio")
    private Integer idCanalVenta;

    @NotEmpty(message = "Debe enviar al menos un detalle de venta")
    private List<DetalleVentaDTO> detalles;
}
