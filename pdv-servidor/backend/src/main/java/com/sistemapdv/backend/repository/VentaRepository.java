package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Integer> {

    List<Venta> findByFechaHoraGreaterThanEqualAndFechaHoraLessThan(
            OffsetDateTime desde,
            OffsetDateTime hasta
    );
}
