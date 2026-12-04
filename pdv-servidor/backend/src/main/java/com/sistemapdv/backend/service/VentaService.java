package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.DetalleVentaDTO;
import com.sistemapdv.backend.dto.PagoDTO;
import com.sistemapdv.backend.dto.request.DetalleVentaRequestDTO;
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
import com.sistemapdv.backend.model.venta.ProductoVarioProcesado;
import com.sistemapdv.backend.repository.*;
import com.sistemapdv.backend.repository.projection.StockTotalProductoProjection;
import com.sistemapdv.backend.repository.specification.ProductoSpecification;
import com.sistemapdv.backend.utils.enums.*;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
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

    private static final BigDecimal MONTO_MINIMO = BigDecimal.valueOf(15000);
    private static final int MINIMO_VARIANTES_DIFERENTES = 3;
    private static final BigDecimal MAX_MONETARIO = new BigDecimal("99999999.99");

    /**
     * Registra una venta, valida sus detalles y pagos, actualiza el stock y registra
     * los movimientos de caja asociados al efectivo recibido y al vuelto.
     *
     * @param request datos de la venta, incluidos canal, caja, detalles, descuento,
     *                pagos y monto recibido en efectivo
     * @return venta registrada con sus detalles y pagos
     */
    @Transactional
    public VentaResponseDTO registrarVenta(VentaRequestDTO request) {

        // Validar canal de venta seleccionado
        CanalVenta canalVenta = canalVentaRepository.findById(request.getIdCanalVenta())
                .orElseThrow(() -> new ResourceNotFoundException("Canal con ID "
                        + request.getIdCanalVenta() + " no encontrado"));

        // Validar caja
        Caja caja = cajaRepository.findById(request.getIdCaja())
                .orElseThrow(() -> new ResourceNotFoundException("Caja con ID "
                        + request.getIdCaja() + " no encontrada"));

        // Verificar que la sesión de caja no se encuentre cerrada
        if (caja.getEstado().equals(EstadoCaja.CERRADA)) {
            throw new ClosedCashException("La caja se encuentra cerrada");
        }

        // Validar usuario logueado
        Usuario usuarioAutenticado = authenticationService.obtenerUsuarioAutenticado();

        List<DetalleVentaRequestDTO> detalles = request.getDetalles();

        List<DetalleVentaRequestDTO> productos = filtrarProductos(detalles);
        List<ProductoVarioProcesado> productosVarios = procesarProductosVarios(detalles);

        List<DetalleVentaRequestDTO> productosAgrupados = agruparDetalles(productos);

        // Procesar los detalles de venta y agruparlos por producto
        Map<Producto, List<DetalleVentaProcesado>> grupos =
                procesarDetallesVenta(productosAgrupados, canalVenta).stream()
                                .collect(Collectors.groupingBy(DetalleVentaProcesado::getProducto));

        BigDecimal totalProductosVarios = obtenerTotalProductosVarios(productosVarios);
        BigDecimal subtotalUmbralMayorista = obtenerTotalVenta(grupos).add(totalProductosVarios);
        verificarTipoVenta(grupos, canalVenta, subtotalUmbralMayorista);

        BigDecimal subtotalVenta = obtenerTotalVenta(grupos).add(totalProductosVarios);

        if(subtotalVenta.compareTo(MAX_MONETARIO) > 0){
            throw new InvalidSaleException("El subtotal de la venta supera el máximo permitido");
        }

        validarDescuento(request.getDescuento(), subtotalVenta);

        Venta nuevaVenta = ventaMapper.toVenta(caja, usuarioAutenticado, subtotalVenta, request.getDescuento());

        if(nuevaVenta.getTotal().compareTo(MAX_MONETARIO) > 0){
            throw new InvalidSaleException("El total de la venta supera el máximo permitido");
        }

        validarPagos(request.getPagos(), nuevaVenta.getTotal());

        BigDecimal vuelto = calcularVuelto(request.getPagos(), request.getMontoRecibidoEfectivo());

        ventaRepository.save(nuevaVenta);

        List<DetalleVentaDTO> detallesResponse = crearDetallesVenta(grupos, productosVarios, nuevaVenta, usuarioAutenticado);

        List<PagoDTO> pagosResponse = crearPagos(request.getPagos(), nuevaVenta);

        registrarMovimientosCaja(caja, request.getMontoRecibidoEfectivo(), vuelto);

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
    public List<DetalleVentaRequestDTO> agruparDetalles(List<DetalleVentaRequestDTO> detalles) {
        Map<Integer, DetalleVentaRequestDTO> detallesAgrupados = new HashMap<>();

        for (DetalleVentaRequestDTO detalle : detalles) {

            if (detalle.getCantidad().compareTo(0) <= 0) {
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
     * Obtiene el tipo del detalle de venta y rechaza los detalles que no lo especifican.
     *
     * @param detalle detalle cuyo tipo se resolverá
     * @return tipo de detalle indicado en la solicitud
     */
    private TipoDetalle resolverTipo(DetalleVentaRequestDTO detalle){
        if(detalle.getTipoDetalle() == null){
            throw new InvalidSaleException("El tipo de detalle es obligatorio");
        }
        return detalle.getTipoDetalle();
    }

    /**
     * Selecciona los detalles de productos del catálogo y valida sus identificadores de variante.
     *
     * @param detalles detalles de venta que se filtrarán
     * @return detalles correspondientes a productos del catálogo
     */
    public List<DetalleVentaRequestDTO> filtrarProductos(List<DetalleVentaRequestDTO> detalles){
        List<DetalleVentaRequestDTO> productos = new ArrayList<>();

        for(DetalleVentaRequestDTO detalle : detalles){
            if(resolverTipo(detalle).equals(TipoDetalle.PRODUCTO)){
                validarDetalleProducto(detalle);
                productos.add(detalle);
            }
        }

        return productos;
    }

    /**
     * Comprueba que un detalle de producto del catálogo tenga un identificador de variante válido.
     *
     * @param detalle detalle de producto que se validará
     */
    private void validarDetalleProducto(DetalleVentaRequestDTO detalle){
        if(detalle.getIdVariante() == null || detalle.getIdVariante() <= 0){
            throw new InvalidSaleException("El ID de la variante es obligatorio para " +
                    "un producto del catálogo");
        }
    }

    /**
     * Procesa los detalles que representan productos varios, sin variante del catálogo.
     *
     * @param detalles detalles de venta que se revisarán
     * @return productos varios validados y calculados
     */
    public List<ProductoVarioProcesado> procesarProductosVarios(List<DetalleVentaRequestDTO> detalles){
        List<ProductoVarioProcesado> productosVarios = new ArrayList<>();

        for (DetalleVentaRequestDTO detalle : detalles){
            if(resolverTipo(detalle).equals(TipoDetalle.PRODUCTO_VARIO)){
                productosVarios.add(procesarProductoVario(detalle));
            }
        }

        return  productosVarios;
    }

    /**
     * Valida un producto vario y calcula su precio y subtotal.
     *
     * @param detalle detalle de producto vario recibido en la solicitud
     * @return producto vario procesado
     */
    private ProductoVarioProcesado procesarProductoVario(DetalleVentaRequestDTO detalle) {

        if (detalle.getIdVariante() != null) {
            throw new InvalidSaleException(
                    "Un producto vario no debe tener una variante asociada");
        }

        if (detalle.getCantidad() == null || detalle.getCantidad() < 1) {
            throw new InvalidSaleException("La cantidad debe ser un entero positivo");
        }

        if (detalle.getPrecioUnitario() == null) {
            throw new InvalidSaleException("El precio unitario es obligatorio");
        }

        BigDecimal precioUnitario = detalle.getPrecioUnitario()
                .setScale(2, RoundingMode.HALF_UP);

        if (precioUnitario.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidSaleException("El precio unitario debe ser mayor a cero");
        }

        if (precioUnitario.compareTo(MAX_MONETARIO) > 0) {
            throw new InvalidSaleException("El precio unitario supera el máximo permitido");
        }

        BigDecimal subtotal = precioUnitario
                .multiply(BigDecimal.valueOf(detalle.getCantidad()))
                .setScale(2, RoundingMode.HALF_UP);

        if (subtotal.compareTo(MAX_MONETARIO) > 0) {
            throw new InvalidSaleException(
                    "El subtotal del producto vario supera el máximo permitido");
        }

        ProductoVarioProcesado procesado = new ProductoVarioProcesado();
        procesado.setDescripcion(normalizarDescripcion(detalle.getDescripcion()));
        procesado.setCantidad(detalle.getCantidad());
        procesado.setPrecioUnitario(precioUnitario);
        procesado.setSubtotal(subtotal);

        return procesado;
    }

    /**
     * Recorta los espacios de una descripción y convierte los valores vacíos en {@code null}.
     *
     * @param descripcion descripción que se normalizará
     * @return descripción recortada o {@code null} si no contiene texto
     */
    private String normalizarDescripcion(String descripcion){
        if(descripcion == null){
            return null;
        }

        String recortada = descripcion.trim();

        return recortada.isEmpty() ? null : recortada;
    }

    /**
     * Suma los subtotales de los productos varios procesados.
     *
     * @param productosVarios productos cuyos subtotales se sumarán
     * @return importe total de los productos varios
     */
    public BigDecimal obtenerTotalProductosVarios(List<ProductoVarioProcesado> productosVarios){
        return productosVarios.stream()
                .map(ProductoVarioProcesado::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Valida las variantes, configuración de canal y disponibilidad de stock, y calcula sus subtotales.
     *
     * @param detalles   detalles agrupados que se procesarán
     * @param canalVenta canal en el que se registra la venta
     * @return detalles validados con sus productos, precios y subtotales calculados
     */
    public List<DetalleVentaProcesado> procesarDetallesVenta(List<DetalleVentaRequestDTO> detalles,
                                                             CanalVenta canalVenta) {

        // 1er etapa: Carga de datos necesarios mediante consultas en lote y
        // crear mapas para acceder a ellos

        Set<Integer> idsVariantes = detalles.stream()
                .map(DetalleVentaRequestDTO::getIdVariante)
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

        for (DetalleVentaRequestDTO detalle : detalles) {

            VarianteProducto variante = variantesPorId.get(detalle.getIdVariante());

            if (variante == null) {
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

            if (!producto.getActivo()) {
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
            if (detalle.getCantidad().compareTo(
                    stock.getCantidadDisponible()) > 0) {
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
     * Evalúa el monto de la venta y el stock restante de cada producto en el canal
     * seleccionado para aplicar precios mayoristas cuando se cumplen las condiciones.
     *
     * @param grupos detalles procesados agrupados por producto
     * @param canalVenta canal cuyos límites mayoristas y stock se tendrán en cuenta
     * @param totalConProductosVarios subtotal de la venta incluyendo productos varios
     */
    public void verificarTipoVenta(Map<Producto, List<DetalleVentaProcesado>> grupos,
                                   CanalVenta canalVenta,
                                   BigDecimal totalConProductosVarios) {

        if(grupos.isEmpty() || totalConProductosVarios.compareTo(MONTO_MINIMO) < 0){
            return;
        }

        // Monto mínimo que debe alcanzar la compra para poder acceder a precios mayoristas
        if (totalConProductosVarios.compareTo(MONTO_MINIMO) >= 0) {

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
            for (Map.Entry<Producto, List<DetalleVentaProcesado>> entry : grupos.entrySet()) {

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
                if (stockResultante >= productoCanal.getLimiteMayorista()) {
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
    private void verificarTipoProducto(Producto producto, List<DetalleVentaProcesado> detalles) {

        // Sumar las cantidades que se están comprando
        int cantidadTotal = detalles.stream()
                .mapToInt(DetalleVentaProcesado::getCantidad)
                .sum();

        // Verificar tipo de producto: 'con variantes' o 'sin variantes'
        if (producto.getTieneVariantes()) {
            // Calcular la cantidad de variantes diferentes
            int cantidadVariantesDiferentes =
                    (int) detalles.stream()
                            .map(detalle -> detalle.getVariante().getIdVariante())
                            .distinct()
                            .count();

            if (cantidadTotal >= producto.getMinimoMayorista() &&
                    cantidadVariantesDiferentes >= MINIMO_VARIANTES_DIFERENTES) {
                // Se aplica precio mayorista para todos los detalles del producto
                aplicarPrecioDetalle(producto.getPrecioMayorista(), detalles);
            }
        } else {
            if (cantidadTotal >= producto.getMinimoMayorista()) {
                // Se aplica precio mayorista para el detalle del producto
                aplicarPrecioDetalle(producto.getPrecioMayorista(), detalles);
            }
        }
    }

    /**
     * Asigna un mismo precio unitario y recalcula el subtotal de cada detalle recibido.
     *
     * @param precio   precio unitario que se aplicará
     * @param detalles detalles cuyo precio se actualizará
     */
    private void aplicarPrecioDetalle(BigDecimal precio, List<DetalleVentaProcesado> detalles) {
        for (DetalleVentaProcesado detalle : detalles) {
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
    public BigDecimal obtenerTotalVenta(Map<Producto, List<DetalleVentaProcesado>> grupos) {
        return grupos.values()
                .stream()
                .flatMap(List::stream)
                .map(DetalleVentaProcesado::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Valida que el descuento sea válido con respecto al subtotal; termina sin error si lo es.
     *
     * @param descuento     importe del descuento aplicado
     * @param subtotalVenta subtotal de los productos antes del descuento
     */
    private void validarDescuento(BigDecimal descuento, BigDecimal subtotalVenta) {

        if (descuento == null || subtotalVenta == null) {
            throw new InvalidSaleException("El descuento y el subtotal no pueden ser nulos");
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
     * @param pagos      pagos ingresados para la venta
     * @param totalVenta importe total que deben cubrir los pagos
     */
    private void validarPagos(List<PagoDTO> pagos, BigDecimal totalVenta) {
        for (PagoDTO pago : pagos) {

            if (!(pago.getMedioPago().equals(MedioPago.EFECTIVO) ||
                    pago.getMedioPago().equals(MedioPago.TRANSFERENCIA))) {
                throw new InvalidSaleException("Medio de pago inválido");
            }

            if (pago.getImporte().compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidSaleException("Importe de pago inválido");
            }
        }

        BigDecimal sumaImportePagos = pagos
                .stream()
                .map(PagoDTO::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (sumaImportePagos.compareTo(totalVenta) != 0) {
            throw new InvalidSaleException("La suma de los pagos es distinta al total de la venta");
        }
    }

    /**
     * Calcula el vuelto a partir del efectivo recibido y del importe aplicado a pagos en efectivo.
     * Rechaza efectivo recibido cuando no hay pago en efectivo o cuando no alcanza para cubrirlo.
     *
     * @param pagos pagos registrados para la venta
     * @param montoRecibidoEfectivo importe total recibido en efectivo
     * @return vuelto que debe entregarse; cero si no hay pago en efectivo
     */
    private BigDecimal calcularVuelto(List<PagoDTO> pagos, BigDecimal montoRecibidoEfectivo) {
        boolean hayPagoEnEfectivo = pagos
                .stream()
                .anyMatch(pago -> pago.getMedioPago().equals(MedioPago.EFECTIVO));

        if (!hayPagoEnEfectivo) {
            if (montoRecibidoEfectivo != null
                    && montoRecibidoEfectivo.compareTo(BigDecimal.ZERO) > 0) {
                throw new InvalidSaleException("No corresponde recibir efectivo para una venta sin pago en efectivo");
            }
            return BigDecimal.ZERO;
        }

        BigDecimal importeAplicadoEnEfectivo = pagos.stream()
                .filter(pago -> pago.getMedioPago().equals(MedioPago.EFECTIVO))
                .map(PagoDTO::getImporte)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // montoRecibidoEnEfectivo < ImporteEfectivoVenta
        if (montoRecibidoEfectivo == null
                || montoRecibidoEfectivo.compareTo(importeAplicadoEnEfectivo) < 0) {
            throw new InvalidSaleException("El efectivo recibido no cubre el importe asignado al pago en efectivo");
        }

        return montoRecibidoEfectivo.subtract(importeAplicadoEnEfectivo);
    }

    /**
     * Persiste los detalles de la venta, descuenta el stock y prepara sus datos de respuesta.
     *
     * @param grupos detalles procesados agrupados por producto
     * @param productosVarios productos varios procesados que se incluirán en la venta
     * @param venta  venta a la que se asociarán los detalles
     * @param usuario usuario que realiza la venta y queda asociado a los movimientos de stock
     * @return detalles de venta persistidos en formato DTO
     */
    private List<DetalleVentaDTO> crearDetallesVenta(Map<Producto, List<DetalleVentaProcesado>> grupos,
                                                     List<ProductoVarioProcesado> productosVarios,
                                                     Venta venta,
                                                     Usuario usuario) {

        List<DetalleVentaDTO> detallesResponse = new ArrayList<>();

        for (Map.Entry<Producto, List<DetalleVentaProcesado>> entry : grupos.entrySet()) {
            for (DetalleVentaProcesado detalle : entry.getValue()) {
                DetalleVenta nuevoDetalleVenta = detalleVentaMapper.toDetalleVenta(detalle, venta);
                detalleVentaRepository.save(nuevoDetalleVenta);
                descontarStock(detalle, usuario);
                detallesResponse.add(DetalleVentaMapper.toResponseDTO(nuevoDetalleVenta));
            }
        }

        for(ProductoVarioProcesado vario : productosVarios){
            DetalleVenta nuevoDetalleVenta = detalleVentaMapper.toDetalleVenta(vario, venta);
            detalleVentaRepository.save(nuevoDetalleVenta);
            detallesResponse.add(DetalleVentaMapper.toResponseDTO(nuevoDetalleVenta));
        }

        return detallesResponse;
    }

    /**
     * Registra el movimiento de salida de stock correspondiente al detalle vendido.
     *
     * @param detalle detalle procesado cuyo stock debe descontarse
     * @param usuario usuario que realiza la venta y queda asociado al movimiento de stock
     */
    private void descontarStock(DetalleVentaProcesado detalle, Usuario usuario) {

        MovimientoStockRequestDTO movimientoRequest = new MovimientoStockRequestDTO(
                TipoMovimientoStock.VENTA,
                detalle.getCantidad(),
                null,
                "Venta registrada en el sistema"
        );

        movimientoStockService.verificarMovimiento(detalle.getStock(), usuario, movimientoRequest);
    }

    /**
     * Persiste los pagos de una venta y prepara sus datos de respuesta.
     *
     * @param pagos pagos ingresados para la venta
     * @param venta venta a la que se asociarán los pagos
     * @return pagos persistidos en formato DTO
     */
    private List<PagoDTO> crearPagos(List<PagoDTO> pagos, Venta venta) {

        List<PagoDTO> pagosResponse = new ArrayList<>();

        for (PagoDTO pago : pagos) {

            Pago nuevoPago = pagoMapper.toPago(pago, venta);

            pagoRepository.save(nuevoPago);

            pagosResponse.add(PagoMapper.toResponseDTO(nuevoPago));
        }

        return pagosResponse;
    }

    /**
     * Registra en caja el efectivo recibido y, si corresponde, la salida del vuelto.
     *
     * @param caja caja a la que se imputarán los movimientos
     * @param montoRecibidoEfectivo importe recibido en efectivo
     * @param vuelto importe de vuelto que se entrega, si es mayor que cero
     */
    private void registrarMovimientosCaja(Caja caja,
                                          BigDecimal montoRecibidoEfectivo,
                                          BigDecimal vuelto) {
        // Si no hubo pago en efectivo, no se registra movimiento en efectivo
        if (montoRecibidoEfectivo == null || montoRecibidoEfectivo.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        // Registrar entrada del efectivo recibido
        MovimientoCajaRequestDTO entrada = MovimientoCajaRequestDTO.builder()
                .tipoMovimiento(TipoMovimientoCaja.ENTRADA)
                .importe(montoRecibidoEfectivo)
                .build();

        movimientoCajaService.registrarMovimientoCaja(caja, entrada);

        // Registrar salida solamente si existe vuelto
        if (vuelto != null && vuelto.compareTo(BigDecimal.ZERO) > 0) {
            MovimientoCajaRequestDTO salida = MovimientoCajaRequestDTO.builder()
                    .tipoMovimiento(TipoMovimientoCaja.SALIDA)
                    .importe(vuelto)
                    .build();

            movimientoCajaService.registrarMovimientoCaja(caja, salida);
        }
    }

    /**
     * Busca productos que coincidan con el texto indicado y devuelve sus variantes
     * activas con stock disponible en el canal seleccionado.
     *
     * @param busqueda patrón que debe tener el nombre del producto y/o nombre o código de barras de variantes
     * @param idCanalVenta identificador del canal de venta
     * @return variantes disponibles para la venta
     */
    @Transactional(readOnly = true)
    public List<VarianteVentaResponseDTO> buscarSugerenciasParaVenta(String busqueda, Integer idCanalVenta) {

        if (!canalVentaRepository.existsById(idCanalVenta)) {
            throw new ResourceNotFoundException("Canal de venta con ID "
                    + idCanalVenta + " no encontrado");
        }

        String texto = busqueda.trim();

        // 1) Escaneo de código de barras: coincidencia exacta y única.
        //    Devuelve solo la variante escaneada, nunca las demás del producto.
        Optional<VarianteProducto> variantePorCodigo =
                varianteProductoRepository.findByCodigoBarras(texto);

        if (variantePorCodigo.isPresent()) {
            return buscarPorCodigoBarrasExacto(variantePorCodigo.get(), idCanalVenta);
        }

        // 2) Búsqueda por nombre de producto o variante
        Specification<Producto> specification =
                ProductoSpecification.tieneCanalVenta(idCanalVenta)
                        .and(ProductoSpecification.contieneTexto(busqueda.trim()))
                        .and(ProductoSpecification.tieneEstado(true));

        Pageable limite = PageRequest.of(0, 10);

        // Realiza una búsqueda de hasta 10 productos que complan con los criterios
        List<Integer> idsProductos = productoRepository.findAll(specification, limite)
                .getContent()
                .stream()
                .map(Producto::getIdProducto)
                .toList();

        if (idsProductos.isEmpty()) {
            return List.of();
        }

        // Busca las variantes activas de los productos filtrados
        List<VarianteProducto> variantes =
                varianteProductoRepository.findActivasByProductoIdsWithProducto(idsProductos);

        return filtrarVariantes(variantes, idCanalVenta);
    }

    /**
     * Resuelve una búsqueda por código de barras exacto. Solo devuelve la
     * variante escaneada si está activa, su producto está activo y pertenece
     * al canal de venta. Si existe stock, se informa el disponible; si no hay
     * stock, se devuelve con stock 0 para que el frontend distinga el caso
     * "sin stock" del caso "no encontrado".
     */
    private List<VarianteVentaResponseDTO> buscarPorCodigoBarrasExacto(
            VarianteProducto variante, Integer idCanalVenta) {

        Producto producto = variante.getProducto();

        boolean vendible = Boolean.TRUE.equals(variante.getActivo())
                && Boolean.TRUE.equals(producto.getActivo())
                && productoCanalRepository
                        .existsByProductoIdProductoAndCanalVentaIdCanalVenta(
                                producto.getIdProducto(),
                                idCanalVenta);

        if (!vendible) {
            return List.of();
        }

        Integer stockDisponible = stockRepository
                .findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(
                        variante.getIdVariante(),
                        idCanalVenta)
                .map(Stock::getCantidadDisponible)
                .orElse(0);

        return List.of(ventaMapper.toVarianteVenta(variante, stockDisponible));
    }

    /**
     * Filtra las variantes activas que tienen stock disponible en el canal indicado
     * y las transforma en sugerencias para la venta.
     *
     * @param variantes    variantes activas que se evaluarán
     * @param idCanalVenta identificador del canal de venta
     * @return variantes disponibles para la venta en el canal
     */
    private List<VarianteVentaResponseDTO> filtrarVariantes(List<VarianteProducto> variantes, Integer idCanalVenta) {

        if (variantes.isEmpty()) {
            return List.of();
        }

        List<Integer> idsVariantes = variantes.stream()
                .map(VarianteProducto::getIdVariante)
                .toList();

        Map<Integer, Stock> stocksPorVarianteId =
                stockRepository.findByVarianteProductoIdVarianteInAndCanalVentaIdCanalVentaAndCantidadDisponibleGreaterThan(
                                idsVariantes,
                                idCanalVenta,
                                0
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                stock -> stock.getVarianteProducto().getIdVariante(),
                                Function.identity()
                        ));

        return variantes.stream()
                .filter(variante -> stocksPorVarianteId.containsKey(variante.getIdVariante()))
                .map(variante -> ventaMapper.toVarianteVenta(
                        variante,
                        stocksPorVarianteId.get(variante.getIdVariante())
                ))
                .toList();
    }

    /**
     * Obtiene una venta por su identificador junto con sus detalles y pagos.
     *
     * @param idVenta identificador de la venta buscada
     * @return venta encontrada con sus detalles y pagos en formato DTO
     */
    @Transactional(readOnly = true)
    public VentaResponseDTO obtenerPorId(Integer idVenta) {

        Venta venta = ventaRepository.findById(idVenta)
                .orElseThrow(() -> new ResourceNotFoundException("Venta con ID " +
                        idVenta + " no encontrada"));

        List<DetalleVenta> detalles =
                detalleVentaRepository.findByVentaIdVentaWithVarianteAndProducto(venta.getIdVenta());

        List<Pago> pagos = pagoRepository.findByVentaIdVenta(venta.getIdVenta());

        return ventaMapper.toResponseDTO(
                venta,
                detalles.stream()
                        .map(DetalleVentaMapper::toResponseDTO)
                        .toList(),
                pagos.stream()
                        .map(PagoMapper::toResponseDTO)
                        .toList()
        );
    }
}
