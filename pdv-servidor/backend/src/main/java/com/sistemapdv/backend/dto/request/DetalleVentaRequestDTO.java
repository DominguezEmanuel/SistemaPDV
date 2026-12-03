package com.sistemapdv.backend.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sistemapdv.backend.utils.enums.TipoDetalle;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DetalleVentaRequestDTO {

    private static final int DESCRIPCION_MAX_LENGTH = 150;
    private static final int PRECIO_MAX_ENTEROS = 8;
    private static final int PRECIO_MAX_DECIMALES = 2;
    private static final BigDecimal PRECIO_MAX_ENTERO =
            BigDecimal.TEN.pow(PRECIO_MAX_ENTEROS).subtract(BigDecimal.ONE);

    @NotNull(message = "El tipo de detalle es obligatorio")
    private TipoDetalle tipoDetalle;

    private Integer idVariante;

    private String descripcion;

    private BigDecimal precioUnitario;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(message = "La cantidad no debe ser menor a 1", value = 1)
    private Integer cantidad;

    /**
     * Valida el identificador de variante según el tipo de detalle:
     * PRODUCTO exige una variante positiva y PRODUCTO_VARIO no admite variante.
     */
    @AssertTrue(message = "El ID de la variante es obligatorio y debe ser mayor a cero para detalles de tipo PRODUCTO, y debe estar ausente para detalles de tipo PRODUCTO_VARIO")
    @JsonIgnore
    public boolean isIdVarianteValidoParaTipoDetalle() {
        if (tipoDetalle == null) {
            return true;
        }

        if (tipoDetalle == TipoDetalle.PRODUCTO) {
            return idVariante != null && idVariante > 0;
        }

        return idVariante == null;
    }

    /**
     * Impide que un detalle de catálogo transporte datos que solo pertenecen a un producto vario.
     */
    @AssertTrue(message = "La descripción y el precio unitario solo se permiten para detalles de tipo PRODUCTO_VARIO")
    @JsonIgnore
    public boolean isDatosProductoVarioValidosParaTipoDetalle() {
        if (tipoDetalle == null) {
            return true;
        }

        if (tipoDetalle == TipoDetalle.PRODUCTO) {
            return descripcion == null && precioUnitario == null;
        }

        return true;
    }

    /**
     * Valida la longitud de la descripción únicamente para los productos varios,
     * que son los únicos que pueden transportarla.
     */
    @AssertTrue(message = "La descripción no puede superar los 150 caracteres")
    @JsonIgnore
    public boolean isDescripcionValidaParaTipoDetalle() {
        if (tipoDetalle != TipoDetalle.PRODUCTO_VARIO) {
            return true;
        }

        return descripcion == null || descripcion.length() <= DESCRIPCION_MAX_LENGTH;
    }

    /**
     * Valida que un PRODUCTO_VARIO tenga un precio positivo con el formato monetario
     * admitido por la base de datos (máximo 8 enteros y 2 decimales).
     */
    @AssertTrue(message = "El precio unitario es obligatorio, debe ser mayor a cero y tener como máximo 8 dígitos enteros y 2 decimales para detalles de tipo PRODUCTO_VARIO")
    @JsonIgnore
    public boolean isPrecioUnitarioValidoParaTipoDetalle() {
        if (tipoDetalle != TipoDetalle.PRODUCTO_VARIO) {
            return true;
        }

        return tieneFormatoMonetarioValido(precioUnitario);
    }

    private boolean tieneFormatoMonetarioValido(BigDecimal valor) {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }

        BigDecimal normalizado = valor.stripTrailingZeros();
        int decimales = Math.max(normalizado.scale(), 0);

        if (decimales > PRECIO_MAX_DECIMALES) {
            return false;
        }

        BigDecimal parteEntera = normalizado.setScale(0, RoundingMode.DOWN);

        return parteEntera.compareTo(PRECIO_MAX_ENTERO) <= 0;
    }
}
