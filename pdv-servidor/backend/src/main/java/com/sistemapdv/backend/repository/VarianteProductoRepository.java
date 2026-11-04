package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.VarianteProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VarianteProductoRepository extends JpaRepository<VarianteProducto, Integer> {

    @Query("""
        SELECT v
        FROM VarianteProducto v
        JOIN FETCH v.producto p
        WHERE p.idProducto = :idProducto
    """)
    List<VarianteProducto> findByProductoIdProducto(@Param("idProducto") Integer idProducto);

    Optional<VarianteProducto> findByCodigoBarras(String codigoBarras);

    boolean existsByCodigoBarras(String codigoBarras);

    @Query("""
        SELECT v
        FROM VarianteProducto v
        JOIN FETCH v.producto
        WHERE v.idVariante IN :ids
    """)
    List<VarianteProducto> findAllByIdWithProducto(@Param("ids") Collection<Integer> ids);

    @Query("""
        SELECT v
        FROM VarianteProducto v
        JOIN FETCH v.producto p
        WHERE p.idProducto IN :idsProductos
          AND v.activo = true
    """)
    List<VarianteProducto> findActivasByProductoIdsWithProducto(
            @Param("idsProductos") Collection<Integer> idsProductos
    );
}
