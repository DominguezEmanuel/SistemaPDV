package com.sistemapdv.backend.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AlertasStockResponse {

    private long registrosConStockBajo;

    private long registrosSinStock;
}
