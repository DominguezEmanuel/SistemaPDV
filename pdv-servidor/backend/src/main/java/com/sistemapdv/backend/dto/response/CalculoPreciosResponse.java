package com.sistemapdv.backend.dto.response;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CalculoPreciosResponse {

    private List<DetalleVentaDTO> detalles;
}
