package com.sistemapdv.backend.mapper;

import com.sistemapdv.backend.dto.StockAlertDTO;
import com.sistemapdv.backend.dto.request.StockRequestDTO;
import com.sistemapdv.backend.dto.response.AlertasStockResponse;
import com.sistemapdv.backend.dto.response.StockResponseDTO;
import com.sistemapdv.backend.entity.CanalVenta;
import com.sistemapdv.backend.entity.Stock;
import com.sistemapdv.backend.entity.VarianteProducto;
import com.sistemapdv.backend.utils.enums.EstadoStock;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StockMapper {

    public Stock toStock(StockRequestDTO request, VarianteProducto variante, CanalVenta canal){
        return Stock.builder()
                .cantidadDisponible(request.getCantidadDisponible())
                .stockMinimo(request.getStockMinimo())
                .varianteProducto(variante)
                .canalVenta(canal)
                .build();
    }

    public StockResponseDTO toResponseDTO(Stock stock){
        return StockResponseDTO.builder()
                .idStock(stock.getIdStock())
                .cantidadDisponible(stock.getCantidadDisponible())
                .stockMinimo(stock.getStockMinimo())
                .estado(stock.getEstado())
                .idProducto(stock.getVarianteProducto().getProducto().getIdProducto())
                .nombreProducto(stock.getVarianteProducto().getProducto().getNombre())
                .idVariante(stock.getVarianteProducto().getIdVariante())
                .nombreVariante(stock.getVarianteProducto().getNombre())
                .codigoBarras(stock.getVarianteProducto().getCodigoBarras())
                .codigoInterno(stock.getVarianteProducto().getCodigoInterno())
                .idCanalVenta(stock.getCanalVenta().getIdCanalVenta())
                .nombreCanalVenta(stock.getCanalVenta().getNombre())
                .build();
    }

    public StockAlertDTO toStockAlertDTO(Stock stock){
        return StockAlertDTO.builder()
                .producto(stock.getVarianteProducto().getProducto().getNombre())
                .variante(stock.getVarianteProducto().getNombre())
                .canalVenta(stock.getCanalVenta().getNombre())
                .stockActual(stock.getCantidadDisponible())
                .stockMinimo(stock.getStockMinimo())
                .estado(stock.getEstado())
                .build();
    }

    public AlertasStockResponse toAlertasStock(List<Stock> alertas){
        return AlertasStockResponse.builder()
                .registrosConStockBajo(alertas.stream()
                        .filter(s -> s.getEstado().equals(EstadoStock.STOCK_BAJO))
                        .count())
                .registrosSinStock(alertas.stream()
                        .filter(s -> s.getEstado().equals(EstadoStock.SIN_STOCK))
                        .count())
                .build();
    }
}
