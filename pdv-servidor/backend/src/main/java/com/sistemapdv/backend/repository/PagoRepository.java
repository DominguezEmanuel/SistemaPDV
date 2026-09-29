package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.DetalleVenta;
import com.sistemapdv.backend.entity.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    List<Pago> findByVentaIdVenta(Integer idVenta);
}
