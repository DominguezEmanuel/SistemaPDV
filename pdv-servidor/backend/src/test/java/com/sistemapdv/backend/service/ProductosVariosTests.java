package com.sistemapdv.backend.service;

import com.sistemapdv.backend.mapper.DetalleVentaMapper;
import com.sistemapdv.backend.mapper.PagoMapper;
import com.sistemapdv.backend.mapper.VentaMapper;
import com.sistemapdv.backend.repository.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductosVariosTests {

    @Mock AuthenticationService authenticationService;
    @Mock MovimientoStockService movimientoStockService;
    @Mock MovimientoCajaService movimientoCajaService;
    @Mock VentaRepository ventaRepository;
    @Mock CajaRepository cajaRepository;
    @Mock VarianteProductoRepository varianteProductoRepository;
    @Mock DetalleVentaRepository detalleVentaRepository;
    @Mock CanalVentaRepository canalVentaRepository;
    @Mock StockRepository stockRepository;
    @Mock ProductoCanalRepository productoCanalRepository;
    @Mock ProductoRepository productoRepository;
    @Mock PagoRepository pagoRepository;

    @Spy
    DetalleVentaMapper detalleVentaMapper = new DetalleVentaMapper();
    @Spy
    VentaMapper ventaMapper = new VentaMapper();
    @Spy
    PagoMapper pagoMapper = new PagoMapper();

    @InjectMocks VentaService ventaService;
}
