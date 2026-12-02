package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.DetalleVenta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface DetalleVentaRepository extends JpaRepository<DetalleVenta, Integer> {

    @Query("""
            SELECT d
            FROM DetalleVenta d
            LEFT JOIN FETCH d.variante v
            LEFT JOIN FETCH v.producto
            WHERE d.venta.idVenta = :idVenta
    """)
    List<DetalleVenta> findByVentaIdVentaWithVarianteAndProducto(@Param("idVenta") Integer idVenta);

    @Query("""
        SELECT d
        FROM DetalleVenta d
        LEFT JOIN FETCH d.variante v
        LEFT JOIN FETCH v.producto
        WHERE d.venta.idVenta IN :idsVentas
    """)
    List<DetalleVenta> findAllByVentaIdsWithVarianteAndProducto(
            @Param("idsVentas") Collection<Integer> idsVentas
    );
}
