package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.StockAlertDTO;
import com.sistemapdv.backend.dto.request.MovimientoStockRequestDTO;
import com.sistemapdv.backend.dto.response.MovimientoStockResponseDTO;
import com.sistemapdv.backend.entity.MovimientoStock;
import com.sistemapdv.backend.entity.Stock;
import com.sistemapdv.backend.entity.Usuario;
import com.sistemapdv.backend.exception.BusinessException;
import com.sistemapdv.backend.exception.InsufficientStockException;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.MovimientoStockMapper;
import com.sistemapdv.backend.mapper.StockMapper;
import com.sistemapdv.backend.repository.MovimientoStockRepository;
import com.sistemapdv.backend.repository.StockRepository;
import com.sistemapdv.backend.utils.StockCambioEstadoEvent;
import com.sistemapdv.backend.utils.enums.TipoMovimientoStock;
import lombok.AllArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@AllArgsConstructor
public class MovimientoStockService {

    private final StockService stockService;
    private final AuthenticationService authenticationService;
    private final MovimientoStockRepository movimientoRepository;
    private final StockRepository stockRepository;
    private final StockMapper stockMapper;
    private final MovimientoStockMapper movimientoMapper;

    private final ApplicationEventPublisher eventPublisher;

    /**
     * Devuelve un registro de movimiento
     *
     * @param idMovimiento Identificador del movimiento
     * @return Datos del movimiento solicitado
     */
    @Transactional(readOnly = true)
    public MovimientoStockResponseDTO obtenerPorId(Integer idMovimiento) {

        MovimientoStock movimiento = movimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new ResourceNotFoundException("Movimiento con ID "
                        + idMovimiento + " no encontrado"));

        return movimientoMapper.toResponseDTO(movimiento);
    }

    /**
     * Devuelve los últimos movimientos de un Stock
     *
     * @param idStock Identificador del Stock para consultar sus movimientos
     * @return Listado de los últimos movimientos
     */
    @Transactional(readOnly = true)
    public List<MovimientoStockResponseDTO> obtenerUltimosMovimientos(Integer idStock) {

        if (!stockRepository.existsById(idStock)) {
            throw new ResourceNotFoundException("Registro con ID " + idStock + " no encontrado");
        }

        return movimientoRepository.findTop10ByStockIdStockOrderByFechaHoraDesc(idStock)
                .stream()
                .map(movimientoMapper::toResponseDTO)
                .toList();
    }

    /**
     * Registra un movimiento de Stock en la base de datos
     *
     * @param idStock Identificador del Stock que se va a modificar
     * @param request Solicitud con los datos necesarios para realizar la transacción
     * @return Nuevo registro de movimiento
     */
    @Transactional
    public MovimientoStockResponseDTO registrarMovimiento(Integer idStock, MovimientoStockRequestDTO request) {

        Stock stock = stockRepository.findById(idStock)
                .orElseThrow(() -> new ResourceNotFoundException("Registro con ID " + idStock +
                        " no encontrado"));

        Usuario usuarioAutenticado = authenticationService.obtenerUsuarioAutenticado();

        return verificarMovimiento(stock, usuarioAutenticado, request);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public MovimientoStockResponseDTO verificarMovimiento(Stock stock, Usuario usuario, MovimientoStockRequestDTO request) {

        validarCantidades(request);

        validarMotivo(request.getTipo(), request.getMotivo());

        int stockAnterior = stock.getCantidadDisponible();

        int cantidadMovimiento = calcularCantidad(request, stockAnterior);

        int stockResultante = stockAnterior + cantidadMovimiento;

        stock.setCantidadDisponible(stockResultante);

        // Verificar si el registro de Stock cambió de estado a 'STOCK_BAJO' o 'SIN_STOCK'
        // para enviar alerta al propietario
        if (!stockService.tieneMismoEstado(stock)) {

            stock.setEstado(stockService.obtenerEstadoStock(stock.getCantidadDisponible(),
                    stock.getStockMinimo()));

            StockAlertDTO alerta = stockMapper.toStockAlertDTO(stock);

            eventPublisher.publishEvent(
                    new StockCambioEstadoEvent(alerta)
            );
        }

        MovimientoStock nuevoMovimiento = movimientoMapper.toMovimiento(request, usuario,
                stock, stockAnterior, cantidadMovimiento);

        movimientoRepository.save(nuevoMovimiento);

        return movimientoMapper.toResponseDTO(nuevoMovimiento);
    }

    /**
     * Verifica que 'motivo' se encuentre dentro de la request
     * Para 'SALIDA' y 'AJUSTE': 'motivo' es obligatorio
     * Para 'ENTRADA': 'motivo' es opcional
     *
     * @param tipoMovimiento Tipo de movimiento de la request
     * @param motivo         Motivo por el cual se realiza la transacción
     */
    public void validarMotivo(TipoMovimientoStock tipoMovimiento, String motivo) {
        if (tipoMovimiento.equals(TipoMovimientoStock.SALIDA)
                || tipoMovimiento.equals(TipoMovimientoStock.VENTA)
                || tipoMovimiento.equals(TipoMovimientoStock.AJUSTE)) {
            if (motivo == null || motivo.isEmpty()) {
                throw new IllegalArgumentException("El motivo es obligatorio para el tipo de movimiento '"
                        + tipoMovimiento + "'");
            }
        }
    }

    /**
     * Verifica que las cantidades enviadas sean válidas
     * Para 'ENTRADA', 'SALIDA' o 'VENTA'-> se debe enviar 'cantidad' en la request y debe ser > 0
     * Para 'AJUSTE'-> se debe enviar 'stockFisico' en la request y debe ser >= 0
     *
     * @param request Solicitud con los datos necesarios
     */
    public void validarCantidades(MovimientoStockRequestDTO request) {
        if (request.getTipo().equals(TipoMovimientoStock.ENTRADA)
                || request.getTipo().equals(TipoMovimientoStock.SALIDA)
                || request.getTipo().equals(TipoMovimientoStock.VENTA)) {
            if (request.getCantidad() == null || request.getCantidad() <= 0)
                throw new IllegalArgumentException("La cantidad enviada es inválida");
        } else {
            if (request.getStockFisico() == null || request.getStockFisico() < 0)
                throw new IllegalArgumentException("El stock enviado es inválido");
        }
    }

    /**
     * Calcula la cantidad de unidades que va a modificar del registro de Stock
     *
     * @param request       Solicitud de dónde se obtiene el 'tipoMovimiento' y la cantidad para modificar
     * @param stockAnterior Cantidad disponible del Stock antes de realizar la solicitud
     * @return Cantidad que debe modificar del registro de Stock
     */
    public int calcularCantidad(MovimientoStockRequestDTO request, int stockAnterior) {
        int cantidad;
        switch (request.getTipo()) {
            case ENTRADA:
                cantidad = request.getCantidad();
                break;

            case SALIDA:
            case VENTA:
                cantidad = -request.getCantidad();
                if (stockAnterior + cantidad < 0) {
                    throw new InsufficientStockException("El stock es insuficiente");
                }
                break;

            case AJUSTE:
                cantidad = request.getStockFisico() - stockAnterior;
                if (cantidad == 0) {
                    throw new BusinessException("El stock físico coincide con el stock actual");
                }
                break;

            default:
                throw new BusinessException("Tipo de movimiento inválido");
        }
        return cantidad;
    }
}
