package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.PagoDTO;
import com.sistemapdv.backend.dto.request.MovimientoCajaRequestDTO;
import com.sistemapdv.backend.dto.request.MovimientoStockRequestDTO;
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
import com.sistemapdv.backend.repository.specification.ProductoSpecification;
import com.sistemapdv.backend.utils.enums.EstadoCaja;
import com.sistemapdv.backend.utils.enums.MedioPago;
import com.sistemapdv.backend.utils.enums.TipoMovimientoCaja;
import com.sistemapdv.backend.utils.enums.TipoMovimientoStock;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class VentaService {

    private final AuthenticationService authenticationService;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoCajaService movimientoCajaService;
    private final VentaRepository ventaRepository;
    private final CajaRepository cajaRepository;
    private final VarianteProductoRepository varianteProductoRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final CanalVentaRepository canalVentaRepository;
    private final StockRepository stockRepository;
    private final ProductoCanalRepository productoCanalRepository;
    private final ProductoRepository productoRepository;
    private final PagoRepository pagoRepository;
    private final DetalleVentaMapper detalleVentaMapper;
    private final VentaMapper ventaMapper;
    private final PagoMapper pagoMapper;

    private static final Logger logger = LoggerFactory.getLogger(VentaService.class);

    private final BigDecimal MONTO_MINIMO = BigDecimal.valueOf(15000);

    /**
     * Registra una venta, validando sus datos, procesando detalles y pagos, y actualizando el stock.
     *
     * @param request datos de la venta, incluidos canal, caja, detalles, descuento y pagos
     * @return venta registrada con sus detalles y pagos
     */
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

        BigDecimal vuelto = calcularVuelto(request.getPagos(), request.getMontoRecibidoEfectivo());

        ventaRepository.save(nuevaVenta);

        List<DetalleVentaDTO> detallesResponse = crearDetallesVenta(grupos, nuevaVenta);

        List<PagoDTO> pagosResponse = crearPagos(request.getPagos(), nuevaVenta);

        registrarMovimientosCaja(nuevaVenta, request.getMontoRecibidoEfectivo(), vuelto);

        return ventaMapper.toResponseDTO(
                nuevaVenta,
                detallesResponse,
                pagosResponse,
                vuelto
        );
    }

    /**
     * Agrupa los detalles repetidos por variante y valida que sus cantidades sean positivas.
     *
     * @param detalles detalles de venta solicitados
     * @return detalles agrupados por variante con sus cantidades acumuladas
     */
    public List<DetalleVentaDTO> agruparDetalles(List<DetalleVentaDTO> detalles){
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

    /**
     * Valida las variantes, configuración de canal y disponibilidad de stock, y calcula sus subtotales.
     *
     * @param detalles detalles agrupados que se procesarán
     * @param canalVenta canal en el que se registra la venta
     * @return detalles validados con sus productos, precios y subtotales calculados
     */
    public List<DetalleVentaProcesado> procesarDetallesVenta(List<DetalleVentaDTO> detalles,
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

    /**
     * Determina si los productos cumplen las condiciones para aplicar precios mayoristas y actualiza los precios correspondientes.
     *
     * @param grupos detalles procesados agrupados por producto
     */
    public void verificarTipoVenta(Map<Producto, List<DetalleVentaProcesado>> grupos){

        BigDecimal totalVenta = obtenerTotalVenta(grupos);

        // Monto mínimo que debe alcanzar la compra para poder acceder a precios mayoristas
        if(totalVenta.compareTo(MONTO_MINIMO) >= 0){
            // Procesar agrupación de detalles por producto
            for (Map.Entry<Producto, List<DetalleVentaProcesado>> entry : grupos.entrySet()){

                Producto producto = entry.getKey();

                List<DetalleVentaProcesado> detalles = entry.getValue();

                ProductoCanal productoCanal = detalles.getFirst().getProductoCanal();

                CanalVenta canalVenta = productoCanal.getCanalVenta();

                Integer stockActualProducto = stockRepository.findStockTotalByProductoIdAndCanalVentaId(
                        producto.getIdProducto(),
                        canalVenta.getIdCanalVenta()
                );

                int cantidadSolicitada = detalles.stream()
                        .mapToInt(DetalleVentaProcesado::getCantidad)
                        .sum();

                logger.info("Agrupación del producto: {}", producto.getNombre());
                logger.info("Stock actual del producto: {}", stockActualProducto);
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

    /**
     * Evalúa las condiciones mayoristas de un producto y actualiza sus precios cuando corresponda.
     *
     * @param producto producto cuyos detalles se evaluarán
     * @param detalles detalles procesados correspondientes al producto
     */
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

            int MINIMO_VARIANTES_DIFERENTES = 3;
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

    /**
     * Asigna un mismo precio unitario y recalcula el subtotal de cada detalle recibido.
     *
     * @param precio precio unitario que se aplicará
     * @param detalles detalles cuyo precio se actualizará
     */
    private void aplicarPrecioDetalle(BigDecimal precio, List<DetalleVentaProcesado> detalles){
        logger.info("Precio mayorista aplicado: ${}", precio);
        for(DetalleVentaProcesado detalle : detalles){
            detalle.setPrecioUnitario(precio);
            detalle.setSubtotal(
                    precio.multiply(BigDecimal.valueOf(detalle.getCantidad()))
            );
        }
    }

    /**
     * Calcula el importe total sumando los subtotales de los detalles procesados.
     *
     * @param grupos detalles procesados agrupados por producto
     * @return importe total de los detalles
     */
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

    /**
     * Valida que el descuento sea válido con respecto al subtotal; termina sin error si lo es.
     *
     * @param descuento importe del descuento aplicado
     * @param subtotalVenta subtotal de los productos antes del descuento
     */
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

    /**
     * Persiste los detalles de la venta, descuenta el stock y prepara sus datos de respuesta.
     *
     * @param grupos detalles procesados agrupados por producto
     * @param venta venta a la que se asociarán los detalles
     * @return detalles de venta persistidos en formato DTO
     */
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

    /**
     * Registra el movimiento de salida de stock correspondiente al detalle vendido.
     *
     * @param detalle detalle procesado cuyo stock debe descontarse
     */
    private void descontarStock(DetalleVentaProcesado detalle){
        logger.info("Descontando stock...");

        Stock stock = stockRepository.findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(
                detalle.getVariante().getIdVariante(),
                detalle.getProductoCanal().getCanalVenta().getIdCanalVenta()
        ).orElseThrow( () -> new ResourceNotFoundException("Registro de stock no encontrado"));

        logger.info("Descontar stock del producto: {}", detalle.getProducto().getNombre());
        logger.info("Variante seleccionada: {}", detalle.getVariante().getNombre());
        logger.info("Stock actual de variante: {}", stock.getCantidadDisponible());

        MovimientoStockRequestDTO movimientoRequest = new MovimientoStockRequestDTO(
                TipoMovimientoStock.VENTA,
                detalle.getCantidad(),
                null,
                "Venta registrada"
        );
        movimientoStockService.registerMovimiento(stock.getIdStock(), movimientoRequest);
    }

    /**
     * Valida los medios e importes de pago y que su suma coincida con el total; termina sin error si son válidos.
     *
     * @param pagos pagos ingresados para la venta
     * @param totalVenta importe total que deben cubrir los pagos
     */
    private void validarPagos(List<PagoDTO> pagos, BigDecimal totalVenta){
        logger.info("Validando pagos...");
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
                .map(PagoDTO::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        logger.info("Importe de la venta: ${}", sumaImportePagos);
        logger.info("Total de la venta: ${}", totalVenta);

        if(sumaImportePagos.compareTo(totalVenta) != 0){
            throw new InvalidSaleException("La suma de los pagos es distinta al total de la venta");
        }
    }

    private BigDecimal calcularVuelto(List<PagoDTO> pagos, BigDecimal montoRecibidoEfectivo){
        boolean hayPagoEnEfectivo = pagos
                .stream()
                .anyMatch(pago -> pago.getMedioPago().equals(MedioPago.EFECTIVO));

        if(!hayPagoEnEfectivo){
            if(montoRecibidoEfectivo != null
                    && montoRecibidoEfectivo.compareTo(BigDecimal.ZERO) > 0){
                throw new InvalidSaleException("No corresponde recibir efectivo para una venta sin pago en efectivo");
            }
            return BigDecimal.ZERO;
        }

        BigDecimal importeAplicadoEnEfectivo = pagos.stream()
                .filter(pago -> pago.getMedioPago().equals(MedioPago.EFECTIVO))
                .map(PagoDTO::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // montoRecibidoEnEfectivo < ImporteEfectivoVenta
        if(montoRecibidoEfectivo == null
                || montoRecibidoEfectivo.compareTo(importeAplicadoEnEfectivo) < 0){
            throw new InvalidSaleException("El efectivo recibido no cubre el importe asignado al pago en efectivo");
        }

        logger.info("Monto recibido: ${}", montoRecibidoEfectivo);
        logger.info("Importe en efectivo de la venta: ${}", importeAplicadoEnEfectivo);

        return montoRecibidoEfectivo.subtract(importeAplicadoEnEfectivo);
    }

    /**
     * Persiste los pagos de una venta y prepara sus datos de respuesta.
     *
     * @param pagos pagos ingresados para la venta
     * @param venta venta a la que se asociarán los pagos
     * @return pagos persistidos en formato DTO
     */
    private List<PagoDTO> crearPagos(List<PagoDTO> pagos, Venta venta){

        List<PagoDTO> pagosResponse = new ArrayList<>();

        for (PagoDTO pago : pagos){

            Pago nuevoPago = pagoMapper.toPago(pago, venta);

            pagoRepository.save(nuevoPago);

            pagosResponse.add(pagoMapper.toResponseDTO(nuevoPago));
        }

        return pagosResponse;
    }

    private void registrarMovimientosCaja(Venta venta, BigDecimal montoRecibidoEfectivo, BigDecimal vuelto){
        // Si no hubo pago en efectivo, no se registra movimiento en efectivo
        if(montoRecibidoEfectivo == null || montoRecibidoEfectivo.compareTo(BigDecimal.ZERO) <= 0){
            return;
        }

        // Registrar entrada del efectivo recibido
        /*MovimientoCajaRequestDTO entrada = MovimientoCajaRequestDTO.builder()
                .idCaja(venta.getCaja().getIdCaja())
                .tipoMovimiento(TipoMovimientoCaja.ENTRADA)
                .importe(montoRecibidoEfectivo)
                .build();

        movimientoCajaService.registrarMovimientoCaja(entrada);*/

        // Registrar salida solamente si existe vuelto
        if(vuelto != null && vuelto.compareTo(BigDecimal.ZERO) > 0){
            MovimientoCajaRequestDTO salida = MovimientoCajaRequestDTO.builder()
                    .idCaja(venta.getCaja().getIdCaja())
                    .tipoMovimiento(TipoMovimientoCaja.SALIDA)
                    .importe(vuelto)
                    .build();

            movimientoCajaService.registrarMovimientoCaja(salida);
        }
    }

    /**
     * Busca productos que concuerden con 'busqueda' para filtrarlos junto con sus variantes
     *
     * @param busqueda patrón que debe tener el nombre del producto y/o nombre o código de barras de variantes
     * @param idCanalVenta identificador del canal de venta
     * @return listado de productos filtrados
     */
    @Transactional(readOnly = true)
    public List<VarianteVentaResponseDTO> buscarSugerenciasParaVenta(String busqueda, Integer idCanalVenta){

        if(!canalVentaRepository.existsById(idCanalVenta)) {
                throw new ResourceNotFoundException("Canal de venta con ID "
                        + idCanalVenta + " no encontrado");
        }

        Specification<Producto> specification =
                ProductoSpecification.tieneCanalVenta(idCanalVenta)
                        .and(ProductoSpecification.contieneTexto(busqueda.trim()))
                        .and(ProductoSpecification.tieneEstado(true));

        List<Producto> productos = productoRepository.findAll(specification);

        return filtrarVariantes(productos, idCanalVenta);
    }

    /**
     * Reúne las variantes activas de los productos que tienen stock disponible en el canal indicado.
     *
     * @param productos productos cuyas variantes se evaluarán
     * @param idCanalVenta identificador del canal de venta
     * @return variantes disponibles para la venta en el canal
     */
    private List<VarianteVentaResponseDTO> filtrarVariantes(List<Producto> productos, Integer idCanalVenta){

        List<VarianteVentaResponseDTO> variantes = new ArrayList<>();

        for (Producto p : productos){
            List<VarianteVentaResponseDTO> variantesFiltradas =
                    p.getVariantes()
                    .stream()
                    .filter(VarianteProducto::getActivo)
                    .map(variante ->
                            obtenerVarianteConStock(
                                    variante,
                                    idCanalVenta)
                    )
                    .filter(Objects::nonNull)
                    .toList();

            variantes.addAll(variantesFiltradas);
        }

        return variantes;
    }

    /**
     * Obtiene los datos de una variante junto con su stock cuando está disponible en el canal.
     *
     * @param variante variante que se consultará
     * @param idCanalVenta identificador del canal de venta
     * @return datos de la variante y su stock, o {@code null} si no hay stock disponible
     */
    private VarianteVentaResponseDTO obtenerVarianteConStock(VarianteProducto variante, Integer idCanalVenta){

        Optional<Stock> stock = stockRepository
                .findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(
                        variante.getIdVariante(),
                        idCanalVenta
                );

        if(stock.isEmpty()){
            return null;
        }

        if(stock.get().getCantidadDisponible() <= 0){
            return null;
        }

        return ventaMapper.toVarianteVenta(variante, stock.get());
    }

    /**
     * Obtiene una venta por su identificador junto con sus detalles y pagos.
     *
     * @param idVenta identificador de la venta buscada
     * @return venta encontrada con sus detalles y pagos en formato DTO
     */
    @Transactional(readOnly = true)
    public VentaResponseDTO obtenerVentaPorId(Integer idVenta){
        Venta venta = ventaRepository.findById(idVenta)
                .orElseThrow( () -> new ResourceNotFoundException("Venta con ID " +
                        idVenta + " no encontrada"));

        List<DetalleVenta> detalles = detalleVentaRepository.findByVentaIdVenta(venta.getIdVenta());

        List<Pago> pagos = pagoRepository.findByVentaIdVenta(venta.getIdVenta());

        return ventaMapper.toResponseSinVuelto(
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
