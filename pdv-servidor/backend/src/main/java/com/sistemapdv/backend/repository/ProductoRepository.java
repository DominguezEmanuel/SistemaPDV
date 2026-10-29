package com.sistemapdv.backend.repository;

import com.sistemapdv.backend.entity.Producto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Integer>,
                                            JpaSpecificationExecutor<Producto> {

    Optional<Producto> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    @Override
    @EntityGraph(attributePaths = "categoria")
    Page<Producto> findAll(Specification<Producto> specification, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "categoria")
    List<Producto> findAll(Specification<Producto> specification, Sort sort);

    @Override
    @EntityGraph(attributePaths = "categoria")
    List<Producto> findAll(Specification<Producto> specification);

    @Override
    @EntityGraph(attributePaths = "categoria")
    Page<Producto> findAll(Pageable pageable);
}
