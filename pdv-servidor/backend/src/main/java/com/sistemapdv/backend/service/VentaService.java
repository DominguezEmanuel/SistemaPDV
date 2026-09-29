package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.PagoDTO;
import com.sistemapdv.backend.dto.request.MovimientoRequestDTO;
import com.sistemapdv.backend.dto.request.VentaRequestDTO;
import com.sistemapdv.backend.dto.response.VarianteVentaResponseDTO;
import com.sistemapdv.backend.dto.response.VentaResponseDTO;
import com.sistemapdv.backend.entity.*;
import com.sistemapdv.backend.exception.ClosedCashException;
import com.sistemapdv.backend.exception.InvalidSaleException;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.DetalleVentaMapper;
import com.sistemapdv.backend.mapper.PagoMapper;
import com.sistemapdv.backend.mapper.VentaMapper;
import com.sistemapdv.backend.model.venta.DetalleVentaProcesado;
import com.sistemapdv.backend.repository.*;
import com.sistemapdv.backend.utils.enums.EstadoCaja;
import com.sistemapdv.backend.utils.enums.MedioPago;
import com.sistemapdv.backend.utils.enums.TipoMovimientoStock;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class VentaService {

    private final AuthenticationService authenticationService;
    private final VentaRepository ventaRepository;
    private final CajaRepository cajaRepository;
    private final VarianteProductoRepository varianteProductoRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final CanalVentaRepository canalVentaRepository;
    private final StockRepository stockRepository;
    private final MovimientoCajaRepository movimientoCajaRepository;
    private final ProductoCanalRepository productoCanalRepository;
    private final PagoRepository pagoRepository;
    private final DetalleVentaMapper detalleVentaMapper;
    private final VentaMapper ventaMapper;
    private final PagoMapper pagoMapper;
    private final MovimientoStockService movimientoStockService;

    private static final Logger logger = LoggerFactory.getLogger(VentaService.class);

    private final int MINIMO_VARIANTES_DIFERENTES = 3;
    private final BigDecimal MONTO_MINIMO = BigDecimal.valueOf(15000);

    @Transactional
    public VentaResponseDTO registrarVenta(VentaRequestDTO request){

        // Validar canal de venta seleccionado
        CanalVenta canalVenta = canalVentaRepository.findById(request.getIdCanalVenta())
                .orElseThrow( () -> new ResourceNotFoundException("Canal con ID "
                        + request.getIdCanalVenta() + " no encontrado"));

        // Validar caja
        Caja caja = cajaRepository.findById(request.getIdCaja())
                .orElseThrow( () -> new ResourceNotFoundException("Caja con ID "
                        + request.getIdCaja() + " no encontrada"));

        // Verificar que la sesión de caja no se encuentre cerrada
        if(caja.getEstado().equals(EstadoCaja.CERRADA))
            throw new ClosedCashException("La caja se encuentra cerrada");

        // Validar usuario logueado
        Usuario usuarioAutenticado = authenticationService.getUserAuthenticated();

        List<DetalleVentaDTO> detallesAgrupados = agruparDetalles(request.getDetalles());

        // Procesar los detalles de venta
        List<DetalleVentaProcesado> detallesProcesados = procesarDetallesVenta(detallesAgrupados, canalVenta);

        // Agrupar detalles por producto
        Map<Producto, List<DetalleVentaProcesado>> grupos =
                detallesProcesados.stream()
                        .collect(Collectors.groupingBy(DetalleVentaProcesado::getProducto));

        verificarTipoVenta(grupos);

        BigDecimal subtotalVenta = obtenerTotalVenta(grupos);

        validarDescuento(request.getDescuento(), subtotalVenta);

        Venta nuevaVenta = ventaMapper.toVenta(caja, usuarioAutenticado, subtotalVenta, request.getDescuento());

        validarPagos(request.getPagos(), nuevaVenta.getTotal());

        ventaRepository.save(nuevaVenta);

        List<DetalleVentaDTO> detallesResponse = crearDetallesVenta(grupos, nuevaVenta);

        List<PagoDTO> pagosResponse = crearPagos(request.getPagos(), nuevaVenta);

        return ventaMapper.toResponseDTO(
                nuevaVenta,
                detallesResponse,
                pagosResponse
        );
    }

    private void validarDescuento(BigDecimal descuento, BigDecimal subtotalVenta) {

        if (descuento == null || subtotalVenta == null) {
            throw new IllegalArgumentException("El descuento y el subtotal no pueden ser nulos");
        }

        if (descuento.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidSaleException("El descuento no puede ser negativo");
        }

        if (descuento.compareTo(subtotalVenta) > 0) {
            throw new InvalidSaleException("El descuento no puede ser mayor al subtotal de la venta");
        }
    }

    private List<DetalleVentaDTO> agruparDetalles(List<DetalleVentaDTO> detalles){
        Map<Integer, DetalleVentaDTO> detallesAgrupados = new HashMap<>();

        for (DetalleVentaDTO detalle : detalles){

            if(detalle.getCantidad().compareTo(0) <= 0){
                throw new InvalidSaleException("La cantidad enviada '"
                        + detalle.getCantidad() + "' es inválida");
            }

            detallesAgrupados.merge(
                    detalle.getIdVariante(),
                    detalle,
                    (existente, repetido) -> {
                        existente.setCantidad(
                                existente.getCantidad() + repetido.getCantidad()
                        );
                        return existente;
                    }
            );
        }

        return new ArrayList<>(detallesAgrupados.values());
    }

    private List<DetalleVentaProcesado> procesarDetallesVenta(List<DetalleVentaDTO> detalles,
                                                              CanalVenta canalVenta){

        List<DetalleVentaProcesado> detallesProcesados = new ArrayList<>();

        for(DetalleVentaDTO detalle: detalles) {
            // Verificar existencia de la variante de producto
            VarianteProducto variante = varianteProductoRepository.findById(detalle.getIdVariante())
                    .orElseThrow(() -> new ResourceNotFoundException("Variante con ID "
                            + detalle.getIdVariante() + " no encontrada"));

            if(!variante.getActivo()){
                throw new InvalidSaleException("La variante con ID " + variante.getIdVariante()
                        + " se encuentra inactiva");
            }

            // Obtener producto de la variante
            Producto producto = variante.getProducto();

            // Verificar que exista una configuración para Producto + Canal
            ProductoCanal productoCanal = productoCanalRepository.findByProductoIdProductoAndCanalVentaIdCanalVenta(
                    producto.getIdProducto(),
                    canalVenta.getIdCanalVenta()
            ).orElseThrow(() ->
                    new ResourceNotFoundException(
                            "El producto " + producto.getNombre()
                                    + " no se encuentra configurado para el canal de venta seleccionado"
                    )
            );

            // Validar que exista un registro de stock para la variante en el canal de venta seleccionado
            Stock stock = stockRepository.findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(
                    variante.getIdVariante(),
                    canalVenta.getIdCanalVenta()
            ).orElseThrow( () ->
                    new ResourceNotFoundException(
                            "La variante con ID " + variante.getIdVariante()
                                    + " no tiene un stock en el canal de venta seleccionado"
                    )
            );

            logger.info("Producto asociado: {}", producto.getNombre());
            logger.info("ID de variante: {}", variante.getIdVariante());
            logger.info("Nombre de variante: {}", variante.getNombre());
            logger.info("Canal de venta: {}", canalVenta.getNombre());
            logger.info("Stock disponible: {}", stock.getCantidadDisponible());

            // Compara si la cantidad solicitada es aceptable para la cantidad disponible
            if(detalle.getCantidad().compareTo(stock.getCantidadDisponible()) > 0){
                throw new InvalidSaleException("El producto " + producto.getNombre()
                        + " no tiene stock suficiente en " + canalVenta.getNombre());
            }

            DetalleVentaProcesado procesado = new DetalleVentaProcesado();

            procesado.setVariante(variante);
            procesado.setProducto(producto);
            procesado.setProductoCanal(productoCanal);
            procesado.setCantidad(detalle.getCantidad());
            // Se aplica el precio minorista al inicio
            procesado.setPrecioUnitario(producto.getPrecioMinorista());
            procesado.setSubtotal(
                    producto.getPrecioMinorista()
                            .multiply(BigDecimal.valueOf(detalle.getCantidad())
                    )
            );

            detallesProcesados.add(procesado);
        }

        return detallesProcesados;
    }

    private void verificarTipoVenta(Map<Producto, List<DetalleVentaProcesado>> grupos){

        BigDecimal totalVenta = obtenerTotalVenta(grupos);

        // Monto mínimo que debe alcanzar la compra para poder acceder a precios mayoristas
        if(totalVenta.compareTo(MONTO_MINIMO) >= 0){
            // Procesar agrupación de detalles por producto
            for (Map.Entry<Producto, List<DetalleVentaProcesado>> entry : grupos.entrySet()){

                Producto producto = entry.getKey();

                List<DetalleVentaProcesado> detalles = entry.getValue();

                ProductoCanal productoCanal = detalles.get(0).getProductoCanal();

                CanalVenta canalVenta = productoCanal.getCanalVenta();

                Integer stockActualProducto = stockRepository.findStockTotalByProductoIdAndCanalVentaId(
                        producto.getIdProducto(),
                        canalVenta.getIdCanalVenta()
                );

                int cantidadSolicitada = detalles.stream()
                        .mapToInt(DetalleVentaProcesado::getCantidad)
                        .sum();

                logger.info("Agrupación del producto: {}", producto.getNombre());
                logger.info("Stock actual: {}", stockActualProducto);
                logger.info("Cantidad solicitada: {}", cantidadSolicitada);
                logger.info("Limite mayorista: {}", productoCanal.getLimiteMayorista());
                logger.info("Canal de venta seleccionado: {}", canalVenta.getNombre());

                // Calcular en qué estado quedará el producto una vez hecha la venta
                Integer stockResultante = stockActualProducto - cantidadSolicitada;

                // Verificar si el producto sigue habilitado para venderse por mayor
                if(stockResultante.compareTo(productoCanal.getLimiteMayorista()) >= 0){
                    verificarTipoProducto(producto, detalles);
                }
            }
        }
    }

    private void verificarTipoProducto(Producto producto, List<DetalleVentaProcesado> detalles){

        // Sumar las cantidades que se están comprando
        int cantidadTotal = detalles.stream()
                .mapToInt(DetalleVentaProcesado::getCantidad)
                .sum();

        logger.info("Cantidad total: {}", cantidadTotal);

        // Verificar tipo de producto: 'con variantes' o 'sin variantes'
        if(producto.getTieneVariantes()){
            // Calcular la cantidad de variantes diferentes
            int cantidadVariantesDiferentes =
                    (int) detalles.stream()
                            .map(detalle -> detalle.getVariante().getIdVariante())
                            .distinct()
                            .count();

            logger.info("Cantidad de variantes diferentes: {}", cantidadVariantesDiferentes);

            if(cantidadTotal >= producto.getMinimoMayorista() &&
                    cantidadVariantesDiferentes >= MINIMO_VARIANTES_DIFERENTES){
                // Se aplica precio mayorista para todos los detalles del producto
                aplicarPrecioDetalle(producto.getPrecioMayorista(), detalles);
            }
        }else{
            if(cantidadTotal >= producto.getMinimoMayorista()){
                // Se aplica precio mayorista para el detalle del producto
                aplicarPrecioDetalle(producto.getPrecioMayorista(), detalles);
            }
        }
    }

    private void aplicarPrecioDetalle(BigDecimal precio, List<DetalleVentaProcesado> detalles){
        logger.info("Precio mayorista aplicado: ${}", precio);
        for(DetalleVentaProcesado detalle : detalles){
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(
                    precio.multiply(BigDecimal.valueOf(detalle.getCantidad()))
            );
        }
    }

    private BigDecimal obtenerTotalVenta(Map<Producto, List<DetalleVentaProcesado>> grupos){
        BigDecimal totalVenta = grupos.values()
                .stream()
                .flatMap(List::stream)
                .map(detalle -> detalle.getPrecioUnitario()
                        .multiply(BigDecimal.valueOf(detalle.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        logger.info("Total de la venta: ${}", totalVenta);

        return totalVenta;
    }

    private List<DetalleVentaDTO> crearDetallesVenta(Map<Producto, List<DetalleVentaProcesado>> grupos, Venta venta){

        List<DetalleVentaDTO> detallesResponse = new ArrayList<>();

        for (Map.Entry<Producto, List<DetalleVentaProcesado>> entry : grupos.entrySet()){

            List<DetalleVentaProcesado> detalles = entry.getValue();

            for (DetalleVentaProcesado detalle : detalles){

                DetalleVenta nuevoDetalleVenta = detalleVentaMapper.toDetalleVenta(detalle, venta);

                detalleVentaRepository.save(nuevoDetalleVenta);

                descontarStock(detalle);

                detallesResponse.add(detalleVentaMapper.toResponseDTO(nuevoDetalleVenta));
            }
        }

        return detallesResponse;
    }

    private void descontarStock(DetalleVentaProcesado detalle){
        logger.info("Descontando stock...");

        Stock stock = stockRepository.findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(
                detalle.getVariante().getIdVariante(),
                detalle.getProductoCanal().getCanalVenta().getIdCanalVenta()
        ).orElseThrow( () -> new ResourceNotFoundException("Registro de stock no encontrado"));

        logger.info("Descontar stock del producto: {}", detalle.getProducto().getNombre());
        logger.info("Variante seleccionada: {}", detalle.getVariante().getNombre());
        logger.info("Stock actual de variante: {}", stock.getCantidadDisponible());

        MovimientoRequestDTO movimientoRequest = new MovimientoRequestDTO(
                TipoMovimientoStock.VENTA,
                detalle.getCantidad(),
                null,
                "Venta registrada"
        );
        movimientoStockService.registerMovimiento(stock.getIdStock(), movimientoRequest);
    }

    private void validarPagos(List<PagoDTO> pagos, BigDecimal totalVenta){
        for (PagoDTO pago : pagos){

            if(!(pago.getMedioPago().equals(MedioPago.EFECTIVO) ||
                    pago.getMedioPago().equals(MedioPago.TRANSFERENCIA))){
                throw new InvalidSaleException("Medio de pago inválido");
            }

            if(pago.getImporte().compareTo(BigDecimal.ZERO) <= 0){
                throw new InvalidSaleException("Importe de pago inválido");
            }

        }

        BigDecimal sumaImportePagos = pagos
                .stream()
                .map(pago -> pago.getImporte())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if(sumaImportePagos.compareTo(totalVenta) != 0){
            throw new InvalidSaleException("La suma de los pagos es distinta al total de la venta");
        }
    }

    private List<PagoDTO> crearPagos(List<PagoDTO> pagos, Venta venta){

        List<PagoDTO> pagosResponse = new ArrayList<>();

        for (PagoDTO pago : pagos){

            Pago nuevoPago = pagoMapper.toPago(pago, venta);

            pagoRepository.save(nuevoPago);

            pagosResponse.add(pagoMapper.toResponseDTO(nuevoPago));
        }

        return pagosResponse;
    }

    @Transactional(readOnly = true)
    public VarianteVentaResponseDTO buscarVarianteParaVenta(String codigoBarras, Integer idCanalVenta){

        if(codigoBarras == null || idCanalVenta == null){
            throw new IllegalArgumentException("El código de barras y canal de venta no pueden ser nulos");
        }

        CanalVenta canalVenta = canalVentaRepository.findById(idCanalVenta)
                .orElseThrow( () -> new ResourceNotFoundException("Canal de venta con ID "
                        + idCanalVenta + " no encontrado"));

        VarianteProducto variante = varianteProductoRepository.findByCodigoBarras(codigoBarras)
                .orElseThrow( () -> new ResourceNotFoundException("No se encontró ninguna variante"));

        if(!variante.getActivo()){
            throw new IllegalArgumentException("La variante seleccionada se encuentra inactiva");
        }

        Producto producto = variante.getProducto();

        if (!producto.getActivo()){
            throw new IllegalArgumentException("El producto asociado se encuentra inactivo");
        }

        if(!productoCanalRepository.existsByProductoIdProductoAndCanalVentaIdCanalVenta(
                producto.getIdProducto(),
                canalVenta.getIdCanalVenta())
        ){
            throw new ResourceNotFoundException("El producto " + producto.getNombre()
                    + " no tiene una configuración en el canal de venta seleccionado");
        }

        Stock stock = stockRepository.findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(
                variante.getIdVariante(), idCanalVenta)
                .orElseThrow( () -> new ResourceNotFoundException("La variante " + variante.getNombre()
                + " no tiene stock en el canal de venta seleccionado"));

        logger.info("Variante: {}", variante.getNombre());
        logger.info("Producto: {}", producto.getNombre());
        logger.info("Canal seleccionado: {}", canalVenta.getNombre());
        logger.info("Stock: {}", stock.getCantidadDisponible());

        return ventaMapper.toVarianteVenta(variante, producto, stock);
    }

    @Transactional(readOnly = true)
    public VentaResponseDTO obtenerVentaPorId(Integer idVenta){
        Venta venta = ventaRepository.findById(idVenta)
                .orElseThrow( () -> new ResourceNotFoundException("Venta con ID " +
                        idVenta + " no encontrada"));

        List<DetalleVenta> detalles = detalleVentaRepository.findByVentaIdVenta(venta.getIdVenta());

        List<Pago> pagos =pagoRepository.findByVentaIdVenta(venta.getIdVenta());

        return ventaMapper.toResponseDTO(
                venta,
                detalles.stream()
                        .map(detalleVentaMapper::toResponseDTO)
                        .toList(),
                pagos.stream()
                        .map(pagoMapper::toResponseDTO)
                        .toList()
        );
    }
}
