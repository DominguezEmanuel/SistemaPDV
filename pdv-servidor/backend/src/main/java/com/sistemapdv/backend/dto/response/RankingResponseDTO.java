package com.sistemapdv.backend.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RankingResponseDTO {

    private List<RkgProductoDTO> masVendidos;
    private List<RkgProductoDTO> menosVendidos;
}
