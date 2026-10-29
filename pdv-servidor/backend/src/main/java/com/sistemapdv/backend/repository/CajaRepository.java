package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.Caja;
import com.sistemapdv.backend.utils.enums.EstadoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CajaRepository extends JpaRepository<Caja, Integer> {


    Optional<Caja> findByEstado(EstadoCaja estado);

    boolean existsByEstado(EstadoCaja estado);

    @Query("""
        SELECT c
        FROM Caja c
        JOIN FETCH c.usuario
        WHERE c.fechaApertura BETWEEN :fechaInicio AND :fechaFin
        ORDER BY c.fechaApertura DESC
    """)
    List<Caja> findByFechaAperturaBetweenWithUsuario(
            @Param("fechaInicio") OffsetDateTime fechaInicio,
            @Param("fechaFin") OffsetDateTime fechaFin
    );

    @Query("""
        SELECT c
        FROM Caja c
        JOIN FETCH c.usuario
        WHERE c.idCaja = :idCaja
    """)
    Optional<Caja> findByIdWithUsuario(@Param("idCaja") Integer idCaja);
}
