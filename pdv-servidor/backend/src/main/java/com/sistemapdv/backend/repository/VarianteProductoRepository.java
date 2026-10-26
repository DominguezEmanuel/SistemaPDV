package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.VarianteProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VarianteProductoRepository extends JpaRepository<VarianteProducto, Integer> {

    List<VarianteProducto> findByProductoIdProducto(Integer idProducto);

    Optional<VarianteProducto> findByCodigoBarras(String codigoBarras);

    Optional<VarianteProducto> findByCodigoInterno(String codigoInterno);

    boolean existsByCodigoBarras(String codigoBarras);
}
