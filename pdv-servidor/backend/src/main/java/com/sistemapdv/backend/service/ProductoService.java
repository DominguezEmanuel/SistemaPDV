package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.request.ProductoRequestDTO;
import com.sistemapdv.backend.dto.response.ProductoCanalResponseDTO;
import com.sistemapdv.backend.dto.response.ProductoResponseDTO;
import com.sistemapdv.backend.dto.response.StockProductoResponseDTO;
import com.sistemapdv.backend.dto.response.VarianteProductoResponseDTO;
import com.sistemapdv.backend.entity.*;
import com.sistemapdv.backend.exception.ResourceDuplicatedException;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.ProductoCanalMapper;
import com.sistemapdv.backend.mapper.ProductoMapper;
import com.sistemapdv.backend.mapper.VarianteProductoMapper;
import com.sistemapdv.backend.repository.*;
import com.sistemapdv.backend.repository.specification.ProductoSpecification;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@AllArgsConstructor
@Service
public class ProductoService {

    private final CloudinaryService cloudinaryService;
    private final VarianteProductoService varianteService;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final StockRepository stockRepository;
    private final VarianteProductoRepository varianteRepository;
    private final ProductoCanalRepository productoCanalRepository;
    private final ProductoMapper productoMapper;
    private final VarianteProductoMapper varianteMapper;
    private final ProductoCanalMapper productoCanalMapper;

    /**
     * Busca un producto por su identificador.
     *
     * @param idProducto identificador del producto
     * @return datos del producto encontrado
     */
    @Transactional(readOnly = true)
    public ProductoResponseDTO buscarPorId(Integer idProducto){
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow( ()-> new ResourceNotFoundException("Producto con ID " + idProducto + " no encontrado"));
        return productoMapper.toResponseDTO(producto);
    }

    /**
     * Busca un producto por su nombre.
     *
     * @param nombre nombre del producto
     * @return datos del producto encontrado
     */
    @Transactional(readOnly = true)
    public ProductoResponseDTO buscarPorNombre(String nombre){

        if(nombre.isBlank()){
            throw new IllegalArgumentException("Debe ingresar el texto para realizar la búsqueda");
        }

        Producto producto = productoRepository.findByNombreIgnoreCase(nombre)
                .orElseThrow(()-> new ResourceNotFoundException("Producto con nombre " + nombre + " no encontrado"));

        return productoMapper.toResponseDTO(producto);
    }

    /**
     * Busca productos aplicando los filtros indicados.
     *
     * @param nombre nombre o texto para filtrar
     * @param idCategoria identificador de la categoría
     * @param activo estado del producto
     * @param pageable configuración de paginación
     * @return página de productos que cumplen los filtros
     */
    @Transactional(readOnly = true)
    public Page<ProductoResponseDTO> buscarPorFiltros(String nombre,
                                                     Integer idCategoria,
                                                     Boolean activo,
                                                     Pageable pageable){
        Specification<Producto> specification =
                (root, query, criteriaBuilder) -> null;

        if (nombre != null && !nombre.isBlank()) {
            specification = specification.and(
                    ProductoSpecification.contieneTexto(nombre.trim())
            );
        }

        if (idCategoria != null) {
            specification = specification.and(
                    ProductoSpecification.perteneceACategoria(idCategoria)
            );
        }

        if (activo != null) {
            specification = specification.and(
                    ProductoSpecification.tieneEstado(activo)
            );
        }

        return productoRepository
                .findAll(specification, pageable)
                .map(productoMapper::toResponseDTO);
    }

    /**
     * Obtiene productos filtrados y ordenados para generar un PDF.
     *
     * @param nombre nombre o texto para filtrar
     * @param idCategoria identificador de la categoría
     * @param activo estado del producto
     * @return lista de productos que cumplen los filtros
     */
    @Transactional(readOnly = true)
    public List<ProductoResponseDTO> filtrarParaPdf(String nombre, Integer idCategoria, Boolean activo){
        Specification<Producto> specification = (root, query, cb) -> null;

        if(nombre != null && !nombre.isBlank()){
            specification = specification.and(ProductoSpecification.contieneTexto(nombre.trim()));
        }

        if (idCategoria != null) {
            specification = specification.and(ProductoSpecification.perteneceACategoria(idCategoria));
        }

        if (activo != null) {
            specification = specification.and(ProductoSpecification.tieneEstado(activo));
        }

        return productoRepository
                .findAll(specification,
                        Sort.by(Sort.Direction.ASC,
                                "nombre"))
                .stream()
                .map(productoMapper::toResponseDTO)
                .toList();
    }

    /**
     * Busca productos activos que coinciden con el nombre indicado.
     *
     * @param nombre nombre o texto para filtrar
     * @param pageable configuración de paginación
     * @return página de productos coincidentes
     */
    @Transactional(readOnly = true)
    public Page<ProductoResponseDTO> filtrarPorNombre(String nombre, Pageable pageable){
        Specification<Producto> specification =
                (root, query, cb) -> null;

        // Filtra por nombre y 'activo' == true
        if(nombre != null && !nombre.isBlank()){
            specification = specification.and(
                    ProductoSpecification.contieneNombre(nombre.trim())
            );
            specification = specification.and(
                    ProductoSpecification.tieneEstado(true)
            );
        }

        return productoRepository
                .findAll(specification, pageable)
                .map(productoMapper::toResponseDTO);
    }

    /**
     * Obtiene el stock registrado para un producto.
     *
     * @param idProducto identificador del producto
     * @return lista de existencias del producto
     */
    @Transactional(readOnly = true)
    public List<StockProductoResponseDTO> obtenerStockProducto(Integer idProducto){
        if(!productoRepository.existsById(idProducto))
            throw new ResourceNotFoundException("El producto con ID " +
                    idProducto + " no existe");

        List<Stock> stocksProducto = stockRepository.findByProductoId(idProducto);

        return stocksProducto
                .stream()
                .map(productoMapper::toStockProductoDTO)
                .toList();
    }

    /**
     * Obtiene los productos paginados.
     *
     * @param pageable configuración de paginación
     * @return página de productos
     */
    @Transactional(readOnly = true)
    public Page<ProductoResponseDTO> obtenerProductos(Pageable pageable){
        Page<Producto> productos = productoRepository.findAll(pageable);
        return productos.map(productoMapper::toResponseDTO);
    }

    /**
     * Obtiene las variantes asociadas a un producto.
     *
     * @param idProducto identificador del producto
     * @return lista de variantes del producto
     */
    @Transactional(readOnly = true)
    public List<VarianteProductoResponseDTO> obtenerVariantesProducto(Integer idProducto){

        if(!productoRepository.existsById(idProducto)){
            throw new ResourceNotFoundException("Producto con ID " + idProducto + " no encontrado");
        }

        // Buscar las variantes del producto
        List<VarianteProducto> variantes = varianteRepository.findByProductoIdProducto(idProducto);

        return variantes.stream()
                .map(varianteMapper::toResponseDTO)
                .toList();
    }

    /**
     * Crea un producto y, si corresponde, su variante única.
     *
     * @param request datos para crear el producto
     * @return datos del producto creado
     */
    @Transactional
    public ProductoResponseDTO crearProducto(ProductoRequestDTO request){
        // Validar Categoria existente
        Categoria categoria = categoriaRepository.findById(request.getIdCategoria())
                .orElseThrow(()-> new ResourceNotFoundException(
                        "Categoria con ID " + request.getIdCategoria()
                                + " no encontrada"));

        // Asegurar que el precio mayorista sea menor al minorista
        if(request.getPrecioMayorista().compareTo(request.getPrecioMinorista()) > 0)
            throw new IllegalArgumentException("El precio mayorista no puede ser mayor " +
                    "al precio minorista");

        if(productoRepository.existsByNombreIgnoreCase(request.getNombre()))
            throw new IllegalArgumentException("Ya existe un producto con el nombre ingresado");

        // Para la creación, la imagen es obligatoria
        if(request.getImagen() == null || request.getImagen().isEmpty()) {
            throw new IllegalArgumentException("La imagen es obligatoria para crear el producto");
        }

        String codigoBarras = request.getCodigoBarras();
        if(codigoBarras != null && codigoBarras.isBlank()){
            codigoBarras = null;
        }

        // Validar que para un producto CON VARIANTES, no se ingrese un código de barras para registrarlo
        if (Boolean.TRUE.equals(request.getTieneVariantes()) && codigoBarras != null) {
            throw new IllegalArgumentException("El código de barras debe registrarse individualmente en cada variante");
        }

        String imagenUrl = cloudinaryService.subirImagen(request.getImagen());

        Producto nuevoProducto = productoMapper.toProducto(request, categoria, imagenUrl);

        productoRepository.save(nuevoProducto);

        // Crear variante 'UNICA' si corresponde
        if(!nuevoProducto.getTieneVariantes()){
            crearVarianteUnica(nuevoProducto, codigoBarras);
        }

        return productoMapper.toResponseDTO(nuevoProducto);
    }

    /**
     * Crea la variante única de un producto.
     *
     * @param producto producto al que pertenece la variante
     * @param codigoBarras código de barras de la variante
     */
    private void crearVarianteUnica(Producto producto, String codigoBarras){

        if(codigoBarras != null && !codigoBarras.isBlank()){
            if(varianteRepository.existsByCodigoBarras(codigoBarras)){
                throw new ResourceDuplicatedException("El código de barras ya se encuentra registrado");
            }
        }

        VarianteProducto varianteUnica = VarianteProducto.builder()
                .nombre("Unica")
                .codigoBarras(codigoBarras)
                .codigoInterno(" ")
                .activo(true)
                .producto(producto)
                .build();

        varianteUnica = varianteRepository.save(varianteUnica);

        varianteUnica.setCodigoInterno(varianteService.generarCodigoInterno(varianteUnica.getIdVariante()));

        varianteRepository.save(varianteUnica);
    }

    /**
     * Cambia el estado de un producto.
     *
     * @param idProducto identificador del producto
     * @param activo nuevo estado del producto
     * @return datos del producto actualizado
     */
    @Transactional
    public ProductoResponseDTO cambiarEstado(Integer idProducto, boolean activo){
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(() -> new ResourceNotFoundException("Producto con ID "
                        + idProducto + " no encontrado"));

        // Comprobar que el producto un estado diferente al enviado
        if(producto.getActivo().equals(activo)){
            throw new IllegalArgumentException("El producto ya se encuentra "
                    + (activo ? "activo" : "inactivo"));
        }

        producto.setActivo(activo);

        return productoMapper.toResponseDTO(producto);
    }


    /**
     * Actualiza los datos de un producto existente.
     *
     * @param idProducto identificador del producto
     * @param request nuevos datos del producto
     * @return datos del producto actualizado
     */
    @Transactional
    public ProductoResponseDTO actualizarProducto(Integer idProducto, ProductoRequestDTO request){

        // Buscar el producto
        Producto producto = productoRepository.findById(idProducto)
                .orElseThrow(()-> new ResourceNotFoundException("Producto con ID "
                        + idProducto + " no encontrado"));

        // Buscar la categoría
        Categoria categoria = categoriaRepository.findById(request.getIdCategoria())
                .orElseThrow(()-> new ResourceNotFoundException("Categoria con ID "
                        + request.getIdCategoria() + " no encontrada"));

        // Validar que NO exista otro producto con el mismo nombre
        Optional<Producto> productoExistente =
                productoRepository.findByNombreIgnoreCase(request.getNombre());

        if(productoExistente.isPresent() && !productoExistente.get().getIdProducto().equals(idProducto)){
            throw new ResourceDuplicatedException("Ya existe un producto con ese nombre");
        }

        // Validar precios
        if (request.getPrecioMayorista().compareTo(request.getPrecioMinorista()) > 0) {
            throw new IllegalArgumentException("El precio mayorista no puede ser mayor al precio minorista");
        }

        if (!producto.getTieneVariantes().equals(request.getTieneVariantes())) {
            throw new IllegalArgumentException("No se puede modificar si un producto posee variantes después de su creación");
        }

        // Actualizar datos editables
        producto.setNombre(request.getNombre().trim());
        
        // Actualizar imagen solo si se proporciona una nueva
        if(request.getImagen() != null && !request.getImagen().isEmpty()) {
            String imagenUrl = cloudinaryService.subirImagen(request.getImagen());
            producto.setImagen(imagenUrl);
        }
        
        producto.setPrecioMinorista(request.getPrecioMinorista());
        producto.setPrecioMayorista(request.getPrecioMayorista());
        producto.setMinimoMayorista(request.getMinimoMayorista());
        producto.setCategoria(categoria);

        return productoMapper.toResponseDTO(producto);
    }

    /**
     * Devuelve todas las configuraciones ProductoCanal del producto enviado
     *
     * @param idProducto Identificador del producto
     * @return Listado de todas las configuraciones asociadas al producto
     */
    @Transactional(readOnly = true)
    public List<ProductoCanalResponseDTO> obtenerConfiguracionesProducto(Integer idProducto){

        if(!productoRepository.existsById(idProducto)){
            throw new ResourceNotFoundException("El producto con ID " +
                    idProducto + " no existe");
        }

        return productoCanalRepository.findByProductoIdProducto(idProducto)
                .stream()
                .map(productoCanalMapper::toResponseDTO)
                .toList();
    }
}
