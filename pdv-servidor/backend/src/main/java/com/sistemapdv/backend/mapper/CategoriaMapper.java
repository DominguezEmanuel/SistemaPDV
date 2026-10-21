package com.sistemapdv.backend.mapper;

import com.sistemapdv.backend.dto.CategoriaDTO;
import com.sistemapdv.backend.entity.Categoria;
import org.springframework.stereotype.Component;

@Component
public class CategoriaMapper {

    public CategoriaDTO toResponseDTO(Categoria categoria){
        return CategoriaDTO.builder()
                .idCategoria(categoria.getIdCategoria())
                .nombre(categoria.getNombre())
                .build();
    }

    public Categoria toCategoria(CategoriaDTO dto){
        Categoria categoria = new Categoria();
        categoria.setNombre(dto.getNombre().trim());
        return categoria;
    }
}
