package com.sistemapdv.backend.service;

import com.sistemapdv.backend.dto.CategoriaDTO;
import com.sistemapdv.backend.entity.Categoria;
import com.sistemapdv.backend.exception.ResourceDuplicatedException;
import com.sistemapdv.backend.exception.ResourceNotFoundException;
import com.sistemapdv.backend.mapper.CategoriaMapper;
import com.sistemapdv.backend.repository.CategoriaRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@AllArgsConstructor
@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final CategoriaMapper categoriaMapper;

    @Transactional(readOnly = true)
    public List<CategoriaDTO> obtenerCategorias(){
        return categoriaRepository.findAll()
                .stream()
                .map(categoriaMapper::toResponseDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoriaDTO buscarPorId(Integer idCategoria){
        Categoria categoria = categoriaRepository.findById(idCategoria)
                .orElseThrow(()-> new ResourceNotFoundException("Categoria con ID " +
                        idCategoria + " no encontrada"));
        return categoriaMapper.toResponseDTO(categoria);
    }

    @Transactional
    public CategoriaDTO crearCategoria(CategoriaDTO request){
        if(categoriaRepository.existsByNombreIgnoreCase(request.getNombre()))
            throw new ResourceDuplicatedException("El nombre " + request.getNombre() +
                    " ya se encuentra registrado");

        Categoria categoria = categoriaMapper.toCategoria(request);

        categoriaRepository.save(categoria);

        return categoriaMapper.toResponseDTO(categoria);
    }
}
