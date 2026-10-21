package com.sistemapdv.backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CategoriaDTO {

    private Integer idCategoria;

    @NotBlank(message = "El nombre de la categoria es obligatorio")
    private String nombre;
}
