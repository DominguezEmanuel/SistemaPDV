package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.MovimientoCaja;
import com.sistemapdv.backend.utils.enums.TipoMovimientoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface MovimientoCajaRepository extends JpaRepository<MovimientoCaja, Integer> {

    @Query("""
    SELECT COALESCE(SUM(m.importe), 0)
    FROM MovimientoCaja m
    WHERE m.caja.idCaja = :idCaja
      AND m.tipoMovimientoCaja = :tipoMovimiento
    """)
    BigDecimal sumarMovimientos(
            @Param("idCaja") Integer idCaja,
            @Param("tipoMovimiento") TipoMovimientoCaja tipoMovimiento
    );
}
