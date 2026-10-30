package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.Pago;
import com.sistemapdv.backend.utils.enums.MedioPago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    List<Pago> findByVentaIdVenta(Integer idVenta);

    @Query("""
        SELECT p
        FROM Pago p
        WHERE p.venta.idVenta IN :idsVentas
    """)
    List<Pago> findAllByVentaIds(@Param("idsVentas") Collection<Integer> idsVentas);

    @Query("""
        SELECT COALESCE(SUM(p.importe), 0)
        FROM Pago p
        JOIN p.venta v
        WHERE v.caja.idCaja = :idCaja
          AND p.medioPago = :medioPago
    """)
    BigDecimal sumarPagosPorCajaYMedio(
            @Param("idCaja") Integer idCaja,
            @Param("medioPago") MedioPago medioPago
    );
}
