package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.PagoDTO;
import com.sistemapdv.backend.dto.StockAlertDTO;
import com.sistemapdv.backend.dto.request.MovimientoCajaRequestDTO;
import com.sistemapdv.backend.dto.request.MovimientoStockRequestDTO;
import com.sistemapdv.backend.dto.request.VentaRequestDTO;
import com.sistemapdv.backend.dto.response.VarianteVentaResponseDTO;
import com.sistemapdv.backend.dto.response.VentaResponseDTO;
import com.sistemapdv.backend.entity.*;
import com.sistemapdv.backend.exception.ClosedCashException;
import com.sistemapdv.backend.exception.InvalidSaleException;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.*;
import com.sistemapdv.backend.model.venta.DetalleVentaProcesado;
import com.sistemapdv.backend.repository.*;
import com.sistemapdv.backend.repository.projection.StockTotalProductoProjection;
import com.sistemapdv.backend.repository.specification.ProductoSpecification;
import com.sistemapdv.backend.utils.StockCambioEstadoEvent;
import com.sistemapdv.backend.utils.enums.EstadoCaja;
import com.sistemapdv.backend.utils.enums.MedioPago;
import com.sistemapdv.backend.utils.enums.TipoMovimientoCaja;
import com.sistemapdv.backend.utils.enums.TipoMovimientoStock;
import lombok.AllArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class VentaService {

    private final AuthenticationService authenticationService;
    private final MovimientoStockService movimientoStockService;
    private final MovimientoCajaService movimientoCajaService;
    private final StockService stockService;
    private final VentaRepository ventaRepository;
    private final CajaRepository cajaRepository;
    private final VarianteProductoRepository varianteProductoRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final CanalVentaRepository canalVentaRepository;
    private final StockRepository stockRepository;
    private final ProductoCanalRepository productoCanalRepository;
    private final ProductoRepository productoRepository;
    private final PagoRepository pagoRepository;
    private final MovimientoStockRepository movimientoRepository;
    private final DetalleVentaMapper detalleVentaMapper;
    private final VentaMapper ventaMapper;
    private final PagoMapper pagoMapper;
    private final StockMapper stockMapper;
    private final MovimientoStockMapper movimientoMapper;

    private final ApplicationEventPublisher eventPublisher;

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
        if(caja.getEstado().equals(EstadoCaja.CERRADA)) {
            throw new ClosedCashException("La caja se encuentra cerrada");
        }

        // Validar usuario logueado
        Usuario usuarioAutenticado = authenticationService.obtenerUsuarioAutenticado();

        List<DetalleVentaDTO> detallesAgrupados = agruparDetalles(request.getDetalles());

        // Procesar los detalles de venta
        List<DetalleVentaProcesado> detallesProcesados = procesarDetallesVenta(detallesAgrupados, canalVenta);

        // Agrupar detalles por producto
        Map<Producto, List<DetalleVentaProcesado>> grupos =
                detallesProcesados.stream()
                        .collect(Collectors.groupingBy(DetalleVentaProcesado::getProducto));

        verificarTipoVenta(grupos, canalVenta);

        BigDecimal subtotalVenta = obtenerTotalVenta(grupos);

        validarDescuento(request.getDescuento(), subtotalVenta);

        Venta nuevaVenta = ventaMapper.toVenta(caja, usuarioAutenticado, subtotalVenta, request.getDescuento());

        validarPagos(request.getPagos(), nuevaVenta.getTotal());

        BigDecimal vuelto = calcularVuelto(request.getPagos(), request.getMontoRecibidoEfectivo());

        ventaRepository.save(nuevaVenta);

        List<DetalleVentaDTO> detallesResponse = crearDetallesVenta(grupos, nuevaVenta, usuarioAutenticado);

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
    @Transactional(readOnly = true)
    public List<DetalleVentaProcesado> procesarDetallesVenta(List<DetalleVentaDTO> detalles,
                                                             CanalVenta canalVenta){

        // 1er etapa: Carga de datos necesarios mediante consultas en lote y
        // crear mapas para acceder a ellos

        Set<Integer> idsVariantes = detalles.stream()
                .map(DetalleVentaDTO::getIdVariante)
                .collect(Collectors.toSet());

        Map<Integer, VarianteProducto> variantesPorId =
                varianteProductoRepository.findAllByIdWithProducto(idsVariantes)
                        .stream()
                        .collect(Collectors.toMap(
                                VarianteProducto::getIdVariante,
                                Function.identity()
                        ));

        Set<Integer> idsProductos = variantesPorId.values()
                .stream()
                .map(variante -> variante.getProducto().getIdProducto())
                .collect(Collectors.toSet());

        Map<Integer, ProductoCanal> configuracionesPorProductoId =
                productoCanalRepository
                        .findByProductoIdProductoInAndCanalVentaIdCanalVenta(
                                idsProductos,
                                canalVenta.getIdCanalVenta()
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                pc -> pc.getProducto().getIdProducto(),
                                Function.identity()
                        ));

        Map<Integer, Stock> stocksPorVarianteId =
                stockRepository
                        .findByVarianteProductoIdVarianteInAndCanalVentaIdCanalVenta(
                                idsVariantes,
                                canalVenta.getIdCanalVenta()
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                stock -> stock.getVarianteProducto().getIdVariante(),
                                Function.identity()
                        ));

        // 2da etapa: Procesar los detalles y ejecutar validaciones

        List<DetalleVentaProcesado> detallesProcesados = new ArrayList<>();

        for(DetalleVentaDTO detalle: detalles) {

            VarianteProducto variante = variantesPorId.get(detalle.getIdVariante());

            if(variante == null){
                throw new ResourceNotFoundException("Variante con ID "
                        + detalle.getIdVariante() + " no encontrada");
            }

            if (!variante.getActivo()) {
                throw new InvalidSaleException(
                        "La variante con ID " + variante.getIdVariante()
                                + " se encuentra inactiva"
                );
            }

            // Obtener producto de la variante
            Producto producto = variante.getProducto();

            if(!producto.getActivo()){
                throw new InvalidSaleException("El producto "
                        + producto.getNombre() + " se encuentra inactivo");
            }

            // Verificar que exista una configuración para Producto + Canal
            ProductoCanal productoCanal =
                    configuracionesPorProductoId.get(
                            producto.getIdProducto()
                    );

            if (productoCanal == null) {
                throw new ResourceNotFoundException(
                        "El producto " + producto.getNombre()
                                + " no se encuentra configurado para "
                                + "el canal de venta seleccionado"
                );
            }

            // Verificar existencia de stock
            Stock stock =
                    stocksPorVarianteId.get(
                            variante.getIdVariante()
                    );

            if (stock == null) {
                throw new ResourceNotFoundException(
                        "La variante con ID " + variante.getIdVariante()
                                + " no tiene un stock en el canal de venta seleccionado"
                );
            }

            // Validar cantidad disponible
            if(detalle.getCantidad().compareTo(
                    stock.getCantidadDisponible()) > 0){
                throw new InvalidSaleException(
                        "El producto " + producto.getNombre()
                        + " no tiene stock suficiente en "
                                + canalVenta.getNombre());
            }

            DetalleVentaProcesado procesado = new DetalleVentaProcesado();

            procesado.setVariante(variante);
            procesado.setProducto(producto);
            procesado.setProductoCanal(productoCanal);
            procesado.setStock(stock);
            procesado.setCantidad(detalle.getCantidad());

            // Se aplica el precio minorista inicialmente
            BigDecimal precioMinorista = producto.getPrecioMinorista();
            procesado.setPrecioUnitario(precioMinorista);
            procesado.setSubtotal(
                    precioMinorista.multiply(
                            BigDecimal.valueOf(detalle.getCantidad())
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
    public void verificarTipoVenta(Map<Producto, List<DetalleVentaProcesado>> grupos, CanalVenta canalVenta){

        BigDecimal totalVenta = obtenerTotalVenta(grupos);

        // Monto mínimo que debe alcanzar la compra para poder acceder a precios mayoristas
        if(totalVenta.compareTo(MONTO_MINIMO) >= 0){

            Set<Integer> idsProductos = grupos.keySet().stream()
                    .map(Producto::getIdProducto)
                    .collect(Collectors.toSet());

            Map<Integer, Long> stockTotalPorProducto =
                    stockRepository.findStockTotalByProductosAndCanal(
                                    idsProductos,
                                    canalVenta.getIdCanalVenta()
                            )
                            .stream()
                            .collect(Collectors.toMap(
                                    StockTotalProductoProjection::getIdProducto,
                                    StockTotalProductoProjection::getStockTotal
                            ));

            // Procesar agrupación de detalles por producto
            for (Map.Entry<Producto, List<DetalleVentaProcesado>> entry : grupos.entrySet()){

                Producto producto = entry.getKey();

                List<DetalleVentaProcesado> detalles = entry.getValue();

                ProductoCanal productoCanal = detalles.getFirst().getProductoCanal();

                long stockActualProducto = stockTotalPorProducto.getOrDefault(
                        producto.getIdProducto(),
                        0L
                );

                int cantidadSolicitada = detalles.stream()
                        .mapToInt(DetalleVentaProcesado::getCantidad)
                        .sum();

                // Calcular en qué estado quedará el producto una vez hecha la venta
                long stockResultante = stockActualProducto - cantidadSolicitada;

                // Verificar si el producto sigue habilitado para venderse por mayor
                if(stockResultante >= productoCanal.getLimiteMayorista()){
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

        // Verificar tipo de producto: 'con variantes' o 'sin variantes'
        if(producto.getTieneVariantes()){
            // Calcular la cantidad de variantes diferentes
            int cantidadVariantesDiferentes =
                    (int) detalles.stream()
                            .map(detalle -> detalle.getVariante().getIdVariante())
                            .distinct()
                            .count();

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
        return grupos.values()
                .stream()
                .flatMap(List::stream)
                .map(detalle -> detalle.getPrecioUnitario()
                        .multiply(BigDecimal.valueOf(detalle.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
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
     * Valida los medios e importes de pago y que su suma coincida con el total; termina sin error si son válidos.
     *
     * @param pagos pagos ingresados para la venta
     * @param totalVenta importe total que deben cubrir los pagos
     */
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
                .map(PagoDTO::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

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

        return montoRecibidoEfectivo.subtract(importeAplicadoEnEfectivo);
    }

    /**
     * Persiste los detalles de la venta, descuenta el stock y prepara sus datos de respuesta.
     *
     * @param grupos detalles procesados agrupados por producto
     * @param venta venta a la que se asociarán los detalles
     * @return detalles de venta persistidos en formato DTO
     */
    private List<DetalleVentaDTO> crearDetallesVenta(Map<Producto, List<DetalleVentaProcesado>> grupos,
                                                     Venta venta,
                                                     Usuario usuario){

        List<DetalleVentaDTO> detallesResponse = new ArrayList<>();

        for (Map.Entry<Producto, List<DetalleVentaProcesado>> entry : grupos.entrySet()){

            List<DetalleVentaProcesado> detalles = entry.getValue();

            for (DetalleVentaProcesado detalle : detalles){

                DetalleVenta nuevoDetalleVenta = detalleVentaMapper.toDetalleVenta(detalle, venta);

                detalleVentaRepository.save(nuevoDetalleVenta);

                descontarStock(detalle, usuario);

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
    private void descontarStock(DetalleVentaProcesado detalle, Usuario usuario){

        MovimientoStockRequestDTO movimientoRequest = new MovimientoStockRequestDTO(
                TipoMovimientoStock.VENTA,
                detalle.getCantidad(),
                null,
                "Venta registrada en el sistema"
        );

        movimientoStockService.validarCantidades(movimientoRequest);

        movimientoStockService.validarMotivo(movimientoRequest.getTipo(), movimientoRequest.getMotivo());

        Stock stock = detalle.getStock();

        int stockAnterior = stock.getCantidadDisponible();

        int cantidadMovimiento = movimientoStockService.calcularCantidad(movimientoRequest, stockAnterior);

        int stockResultante = stockAnterior + cantidadMovimiento;

        stock.setCantidadDisponible(stockResultante);

        if(!stockService.tieneMismoEstado(stock)){

            stock.setEstado(stockService.obtenerEstadoStock(
                    stock.getCantidadDisponible(),
                    stock.getStockMinimo()
            ));

            StockAlertDTO alerta = stockMapper.toStockAlertDTO(stock);

            eventPublisher.publishEvent(
                    new StockCambioEstadoEvent(alerta)
            );
        }

        MovimientoStock nuevoMovimiento = movimientoMapper.toMovimiento(
                movimientoRequest, usuario, stock, stockAnterior, cantidadMovimiento
        );

        movimientoRepository.save(nuevoMovimiento);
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
        MovimientoCajaRequestDTO entrada = MovimientoCajaRequestDTO.builder()
                .idCaja(venta.getCaja().getIdCaja())
                .tipoMovimiento(TipoMovimientoCaja.ENTRADA)
                .importe(montoRecibidoEfectivo)
                .build();

        movimientoCajaService.registrarMovimientoCaja(entrada);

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
