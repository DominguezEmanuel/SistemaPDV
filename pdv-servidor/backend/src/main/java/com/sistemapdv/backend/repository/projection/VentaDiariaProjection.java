package com.sistemapdv.backend.repository.projection;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface VentaDiariaProjection {

    LocalDate getFecha();

    String getDiaMes();

    BigDecimal getTotalDia();
}
