package com.sistemapdv.backend.controller;

import com.sistemapdv.backend.dto.request.UsuarioRequestDTO;
import com.sistemapdv.backend.dto.response.UsuarioResponseDTO;
import com.sistemapdv.backend.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/buscar/{username}")
    public ResponseEntity<UsuarioResponseDTO> buscarPorUsername(@PathVariable String username) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(usuarioService.buscarPorUsername(username));
    }

    @GetMapping("/{idUsuario}")
    public ResponseEntity<UsuarioResponseDTO> buscarPorId(@PathVariable Integer idUsuario){
        return ResponseEntity.status(HttpStatus.OK)
                .body(usuarioService.buscarPorId(idUsuario));
    }

    @GetMapping("/")
    public ResponseEntity<List<UsuarioResponseDTO>> obtenerUsuarios(){
        return ResponseEntity.status(HttpStatus.OK)
                .body(usuarioService.obtenerUsuarios());
    }

    @PostMapping("/")
    public ResponseEntity<UsuarioResponseDTO> crearUsuario(@Valid @RequestBody UsuarioRequestDTO request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(usuarioService.crearUsuario(request));
    }

    @PatchMapping("/estado/{idUsuario}")
    public ResponseEntity<UsuarioResponseDTO> cambiarEstado(@PathVariable Integer idUsuario,
                                                            @RequestParam boolean activo){
        return ResponseEntity.status(HttpStatus.OK)
                .body(usuarioService.cambiarEstadoUsuario(idUsuario, activo));
    }
}
