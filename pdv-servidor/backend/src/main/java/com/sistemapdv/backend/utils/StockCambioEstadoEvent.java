package com.sistemapdv.backend.utils;

import com.sistemapdv.backend.dto.StockAlertDTO;

public record StockCambioEstadoEvent(StockAlertDTO stock) { }
