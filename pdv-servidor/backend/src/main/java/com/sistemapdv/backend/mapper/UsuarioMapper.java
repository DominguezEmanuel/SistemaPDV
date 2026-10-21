package com.sistemapdv.backend.mapper;

import com.sistemapdv.backend.dto.request.UsuarioRequestDTO;
import com.sistemapdv.backend.dto.response.UsuarioResponseDTO;
import com.sistemapdv.backend.entity.Usuario;
import org.springframework.stereotype.Component;

@Component
public class UsuarioMapper {

    public Usuario toUsuario(UsuarioRequestDTO dto){
        return Usuario.builder()
                .nombre(dto.getNombre().trim())
                .apellido(dto.getApellido().trim())
                .username(dto.getUsername().trim())
                .rol(dto.getRol())
                .build();
    }

    public UsuarioResponseDTO toResponseDTO(Usuario usuario){
        return UsuarioResponseDTO.builder()
                .idUsuario(usuario.getIdUsuario())
                .nombre(usuario.getNombre())
                .apellido(usuario.getApellido())
                .username(usuario.getUsername())
                .activo(usuario.getActivo())
                .rol(usuario.getRol())
                .build();
    }
}
