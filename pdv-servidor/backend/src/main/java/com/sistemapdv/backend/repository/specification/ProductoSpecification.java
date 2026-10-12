package com.sistemapdv.backend.repository.specification;

import com.sistemapdv.backend.entity.Producto;
import com.sistemapdv.backend.entity.ProductoCanal;
import com.sistemapdv.backend.entity.VarianteProducto;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.springframework.boot.autoconfigure.rsocket.RSocketProperties;
import org.springframework.data.jpa.domain.Specification;

public class ProductoSpecification {

    /**
     * Crea un criterio de búsqueda que busca el texto en el nombre del producto,
     * el nombre de sus variantes y el código de barras de estas, sin distinguir
     * mayúsculas de minúsculas. Si el texto es nulo o está vacío, no restringe
     * los resultados.
     *
     * @param texto texto que se desea buscar
     * @return especificación para filtrar productos por nombre o datos de sus variantes
     */
    public static Specification<Producto> contieneTexto(String texto){
        Specification<Producto> busqueda = (root, query, cb) -> {

            if(texto == null || texto.trim().isEmpty()){
                return cb.conjunction();
            }

            query.distinct(true);

            Join<Producto, VarianteProducto> variante = root.join("variantes", JoinType.LEFT);

            String valor = "%" + texto.toLowerCase() + "%";
            String codigoBarras = texto.trim();

            return cb.or(
                    cb.like(
                            cb.lower(root.get("nombre")),
                            valor
                    ),

                    cb.like(
                            cb.lower(variante.get("nombre")),
                            valor
                    ),

                    cb.equal(
                            variante.get("codigoBarras"),
                            codigoBarras
                    )
            );
        };

        return busqueda;
    }

    /**
     * Crea un criterio que selecciona los productos pertenecientes a la categoría indicada.
     *
     * @param idCategoria identificador de la categoría
     * @return especificación para filtrar productos por categoría
     */
    public static Specification<Producto> perteneceACategoria(Integer idCategoria) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(
                        root.get("categoria").get("idCategoria"),
                        idCategoria
                );
    }

    /**
     * Crea un criterio que busca si un producto tiene una configuración Producto-Canal para
     * el canal de venta seleccionado
     *
     * @param idCanalVenta identificador del canal de venta
     * @return especificación para filtrar productos con configuración en el canal seleccionado
     */
    public static Specification<Producto> tieneCanalVenta(Integer idCanalVenta){
        return (root, query, cb) -> {
            Join<Producto, ProductoCanal> productoCanal =
                    root.join("productosCanales");

            return cb.equal(
                    productoCanal
                            .get("canalVenta")
                            .get("idCanalVenta"),
                    idCanalVenta
            );
        };
    }

    /**
     * Crea un criterio que busca el nombre indicado dentro del nombre del producto,
     * sin distinguir mayúsculas de minúsculas.
     *
     * @param nombre texto que se desea encontrar en el nombre del producto
     * @return especificación para filtrar productos por coincidencia parcial de nombre
     */
    public static Specification<Producto> contieneNombre(String nombre){
        return (root, query, cb) ->
                cb.like(
                        cb.lower(root.get("nombre")),
                        "%" + nombre.toLowerCase() + "%"
                );
    }

    /**
     * Crea un criterio que selecciona los productos según su estado de actividad.
     *
     * @param activo estado de actividad que deben tener los productos
     * @return especificación para filtrar productos por estado
     */
    public static Specification<Producto> tieneEstado(Boolean activo) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(
                        root.get("activo"),
                        activo
                );
    }
}
