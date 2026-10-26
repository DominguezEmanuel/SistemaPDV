package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.request.VarianteProductoRequestDTO;
import com.sistemapdv.backend.dto.response.VarianteProductoResponseDTO;
import com.sistemapdv.backend.entity.Producto;
import com.sistemapdv.backend.entity.VarianteProducto;
import com.sistemapdv.backend.exception.ResourceDuplicatedException;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.VarianteProductoMapper;
import com.sistemapdv.backend.repository.ProductoRepository;
import com.sistemapdv.backend.repository.VarianteProductoRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@AllArgsConstructor
@Slf4j
@Service
public class VarianteProductoService {

    private final VarianteProductoRepository varianteProductoRepository;
    private final ProductoRepository productoRepository;
    private final VarianteProductoMapper varianteMapper;

    /**
     * Obtiene todas las variantes de producto.
     *
     * @return lista de variantes
     */
    @Transactional(readOnly = true)
    public List<VarianteProductoResponseDTO> obtenerVariantes(){
        List<VarianteProducto> variantes = varianteProductoRepository.findAll();
        return variantes.stream()
                .map(varianteMapper::toResponseDTO)
                .toList();
    }

    /**
     * Busca una variante por su identificador.
     *
     * @param idVariante identificador de la variante
     * @return datos de la variante encontrada
     */
    @Transactional(readOnly = true)
    public VarianteProductoResponseDTO obtenerPorId(Integer idVariante){
        VarianteProducto variante = varianteProductoRepository.findById(idVariante)
                .orElseThrow(()-> new ResourceNotFoundException("Variante con ID "
                        + idVariante + " no encontrada"));
        return varianteMapper.toResponseDTO(variante);
    }

    /**
     * Busca una variante por su código de barras.
     *
     * @param codigoBarras código de barras de la variante
     * @return datos de la variante encontrada
     */
    @Transactional(readOnly = true)
    public VarianteProductoResponseDTO obtenerPorCodigoBarras(String codigoBarras){
        VarianteProducto variante = varianteProductoRepository.findByCodigoBarras(codigoBarras)
                .orElseThrow(()-> new ResourceNotFoundException("Variante con código "
                        + codigoBarras + " no encontrada"));
        return varianteMapper.toResponseDTO(variante);
    }

    /**
     * Crea una variante para un producto.
     *
     * @param request datos para crear la variante
     * @return datos de la variante creada
     */
    @Transactional
    public VarianteProductoResponseDTO crearVariante(VarianteProductoRequestDTO request){
        Producto producto = productoRepository.findById(request.getIdProducto())
                .orElseThrow(()-> new ResourceNotFoundException("Producto con ID "
                        + request.getIdProducto() + " no encontrado"));

        if(!producto.getTieneVariantes())
            throw new IllegalArgumentException("Este producto está configurado para no aceptar variantes");


        if (varianteProductoRepository.existsByCodigoBarras(request.getCodigoBarras())) {
            throw new ResourceDuplicatedException("El código de barras "
                    + request.getCodigoBarras() + " ya se encuentra registrado");
        }

        VarianteProducto variante = varianteMapper.toVariante(request, producto);

        varianteProductoRepository.save(variante);

        variante.setCodigoInterno(generarCodigoInterno(variante.getIdVariante()));

        return varianteMapper.toResponseDTO(variante);
    }

    /**
     * Genera el código interno de una variante.
     *
     * @param idVariante identificador de la variante
     * @return código interno generado
     */
    public String generarCodigoInterno(Integer idVariante){
        return String.format("VAR-%06d", idVariante);
    }

    /**
     * Actualiza los datos permitidos de una variante existente.
     *
     * @param idVariante identificador de la variante
     * @param request nuevos datos de la variante
     * @return datos de la variante actualizada
     */
    @Transactional
    public VarianteProductoResponseDTO actualizarVariante(Integer idVariante, VarianteProductoRequestDTO request) {
        // Validar que exista la variante
        VarianteProducto variante = varianteProductoRepository.findById(idVariante)
                .orElseThrow(() -> new ResourceNotFoundException("Variante con ID "
                        + idVariante + " no encontrada"));

        if (!productoRepository.existsById(request.getIdProducto()))
            throw new ResourceNotFoundException("Producto con ID " +
                    request.getIdProducto() + " no encontrado");

        // Verificar que la variante le sigue perteneciendo al mismo producto
        if (!variante.getProducto().getIdProducto().equals(request.getIdProducto()))
            throw new IllegalArgumentException("No es posible cambiar el producto asociado a la variante");

        // Verificar que el código de barras no se encuentre registrado
        if (varianteProductoRepository.existsByCodigoBarras(request.getCodigoBarras())
                && !variante.getCodigoBarras().equals(request.getCodigoBarras())) {
            throw new ResourceDuplicatedException("El código de barras " +
                    request.getCodigoBarras() + " ya se encuentra registrado");
        }

        // Editar solamente datos permitidos
        variante.setNombre(request.getNombre().trim());
        variante.setCodigoBarras(request.getCodigoBarras());

        return varianteMapper.toResponseDTO(variante);
    }

    /**
     * Cambia el estado de una variante.
     *
     * @param idVariante identificador de la variante
     * @param activo nuevo estado de la variante
     * @return datos de la variante actualizada
     */
    @Transactional
    public VarianteProductoResponseDTO cambiarEstado(Integer idVariante, boolean activo){

        VarianteProducto variante = varianteProductoRepository.findById(idVariante)
                .orElseThrow(()-> new ResourceNotFoundException("Variante con ID "
                        + idVariante + " no encontrada"));

        if(variante.getActivo().equals(activo))
            throw new IllegalArgumentException("La variante ya se encuentra "
                        + (activo ? "activa" : "inactiva"));

        variante.setActivo(activo);

        return varianteMapper.toResponseDTO(variante);
    }
}
