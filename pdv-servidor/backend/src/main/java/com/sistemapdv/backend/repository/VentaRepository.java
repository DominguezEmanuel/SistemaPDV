package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.Venta;
import com.sistemapdv.backend.dto.response.RkgProductoDTO;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Integer> {

    List<Venta> findByFechaHoraGreaterThanEqualAndFechaHoraLessThan(
            OffsetDateTime desde,
            OffsetDateTime hasta
    );

    @Query("""
        SELECT new com.sistemapdv.backend.dto.response.RkgProductoDTO(
            p.idProducto,
            p.nombre,
            vp.nombre,
            SUM(d.cantidad),
            SUM(d.cantidad * d.precioUnitario)
        )
        FROM Venta v
        JOIN v.detalles d
        JOIN d.variante vp
        JOIN vp.producto p
        WHERE v.fechaHora >= :desde
          AND v.fechaHora < :hasta
        GROUP BY p.idProducto, p.nombre, vp.idVariante, vp.nombre
        ORDER BY SUM(d.cantidad) DESC
    """)
    List<RkgProductoDTO> buscarMasVendidos(
            @Param("desde") OffsetDateTime desde,
            @Param("hasta") OffsetDateTime hasta,
            Pageable pageable
    );

    @Query("""
        SELECT new com.sistemapdv.backend.dto.response.RkgProductoDTO(
            p.idProducto,
            p.nombre,
            vp.nombre,
            SUM(d.cantidad),
            SUM(d.cantidad * d.precioUnitario)
        )
        FROM Venta v
        JOIN v.detalles d
        JOIN d.variante vp
        JOIN vp.producto p
        WHERE v.fechaHora >= :desde
          AND v.fechaHora < :hasta
        GROUP BY p.idProducto, p.nombre, vp.idVariante, vp.nombre
        ORDER BY SUM(d.cantidad) ASC
    """)
    List<RkgProductoDTO> buscarMenosVendidos(
            @Param("desde") OffsetDateTime desde,
            @Param("hasta") OffsetDateTime hasta,
            Pageable pageable
    );
}
