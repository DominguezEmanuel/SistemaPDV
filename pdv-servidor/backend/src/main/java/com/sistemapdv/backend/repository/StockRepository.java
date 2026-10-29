package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.Stock;
import com.sistemapdv.backend.repository.projection.StockTotalProductoProjection;
import com.sistemapdv.backend.utils.enums.EstadoStock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockRepository extends JpaRepository<Stock, Integer>,
                                         JpaSpecificationExecutor<Stock> {

    @Query("""
        SELECT s
        FROM Stock s
        JOIN FETCH s.varianteProducto v
        JOIN FETCH v.producto p
        JOIN FETCH s.canalVenta c
        WHERE v.idVariante = :idVariante
    """)
    List<Stock> findByVarianteProductoIdVariante(@Param("idVariante") Integer idVariante);

    List<Stock> findByCanalVentaIdCanalVenta(Integer idCanal);

    Optional<Stock> findByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(
            Integer idVariante,
            Integer idCanal
    );

    List<Stock> findByVarianteProductoIdVarianteInAndCanalVentaIdCanalVenta(
            Collection<Integer> idsVariantes,
            Integer idCanalVenta
    );

    List<Stock> findByVarianteProductoIdVarianteInAndCanalVentaIdCanalVentaAndCantidadDisponibleGreaterThan(
            Collection<Integer> idsVariantes,
            Integer idCanalVenta,
            Integer cantidadDisponible
    );

    boolean existsByVarianteProductoIdVarianteAndCanalVentaIdCanalVenta(
            Integer idVariante,
            Integer idCanal
    );

    @Query("""
        SELECT s
        FROM Stock s
        JOIN FETCH s.varianteProducto v
        JOIN FETCH v.producto p
        JOIN FETCH s.canalVenta c
    """)
    Page<Stock> findAllWithDetails(Pageable pageable);

    @EntityGraph(attributePaths = {"varianteProducto", "varianteProducto.producto", "canalVenta"})
    Page<Stock> findAll(Specification<Stock> specification, Pageable pageable);

    @Query("""
        SELECT s
        FROM Stock s
        JOIN FETCH s.varianteProducto v
        JOIN FETCH s.canalVenta c
        WHERE v.producto.idProducto = :idProducto
    """)
    List<Stock> findByProductoId(Integer idProducto);

    @Query("""
        SELECT s
        FROM Stock s
        WHERE s.estado IN :estados
    """)
    List<Stock> findAllSinStockOrStockBajo(@Param("estados") Collection<EstadoStock> estados);

    @Query("""
        SELECT s.varianteProducto.producto.idProducto AS idProducto,
               SUM(s.cantidadDisponible) AS stockTotal
        FROM Stock s
        WHERE s.varianteProducto.producto.idProducto IN :idsProductos
          AND s.canalVenta.idCanalVenta = :idCanalVenta
        GROUP BY s.varianteProducto.producto.idProducto
    """)
    List<StockTotalProductoProjection> findStockTotalByProductosAndCanal(
            @Param("idsProductos") Collection<Integer> idsProductos,
            @Param("idCanalVenta") Integer idCanalVenta
    );
}
