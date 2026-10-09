package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.Caja;
import com.sistemapdv.backend.utils.enums.EstadoCaja;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CajaRepository extends JpaRepository<Caja, Integer> {

    Optional<Caja> findByEstado(EstadoCaja estado);

    boolean existsByEstado(EstadoCaja estado);

    List<Caja> findByFechaAperturaBetweenOrderByFechaAperturaDesc(
            OffsetDateTime fechaInicio,
            OffsetDateTime fechaFin
    );
}
