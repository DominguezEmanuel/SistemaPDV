package com.sistemapdv.backend.dto.request;

import com.sistemapdv.backend.utils.enums.TipoDetalle;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DetalleVentaRequestDTOValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void crearValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void cerrarValidator() {
        validatorFactory.close();
    }

    @Test
    void productoValidoNoGeneraViolaciones() {
        assertThat(validator.validate(producto(10))).isEmpty();
    }

    @Test
    void productoRequiereIdVariante() {
        assertThat(violaciones(producto(null)))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("ID de la variante"));
    }

    @Test
    void productoRechazaIdVarianteNoPositivo() {
        assertThat(violaciones(producto(0)))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("ID de la variante"));
    }

    @Test
    void productoRechazaDescripcion() {
        DetalleVentaRequestDTO detalle = producto(10);
        detalle.setDescripcion("descripcion no permitida");

        assertThat(violaciones(detalle))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje)
                        .contains("solo se permiten para detalles de tipo PRODUCTO_VARIO"));
    }

    @Test
    void productoRechazaPrecioUnitario() {
        DetalleVentaRequestDTO detalle = producto(10);
        detalle.setPrecioUnitario(new BigDecimal("10.00"));

        assertThat(violaciones(detalle))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje)
                        .contains("solo se permiten para detalles de tipo PRODUCTO_VARIO"));
    }

    @Test
    void productoVarioValidoNoGeneraViolaciones() {
        assertThat(validator.validate(productoVario("Servicio", "2500.00", 1))).isEmpty();
    }

    @Test
    void productoVarioPermiteDescripcionNula() {
        assertThat(validator.validate(productoVario(null, "2500.00", 1))).isEmpty();
    }

    @Test
    void productoVarioRechazaIdVariante() {
        DetalleVentaRequestDTO detalle = productoVario("Servicio", "2500.00", 1);
        detalle.setIdVariante(5);

        assertThat(violaciones(detalle))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("ID de la variante"));
    }

    @Test
    void productoVarioRequierePrecioUnitario() {
        assertThat(violaciones(productoVario("Servicio", null, 1)))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("precio unitario"));
    }

    @Test
    void productoVarioRechazaPrecioCero() {
        assertThat(violaciones(productoVario("Servicio", "0.00", 1)))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("precio unitario"));
    }

    @Test
    void productoVarioRechazaPrecioNegativo() {
        assertThat(violaciones(productoVario("Servicio", "-1.00", 1)))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("precio unitario"));
    }

    @Test
    void productoVarioRechazaPrecioConMasDeDosDecimales() {
        assertThat(violaciones(productoVario("Servicio", "10.001", 1)))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("precio unitario"));
    }

    @Test
    void productoVarioRechazaPrecioConMasDeOchoEnteros() {
        assertThat(violaciones(productoVario("Servicio", "100000000.00", 1)))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("precio unitario"));
    }

    @Test
    void productoVarioAceptaPrecioEnElLimite() {
        assertThat(validator.validate(productoVario("Servicio", "99999999.99", 1))).isEmpty();
    }

    @Test
    void productoVarioAceptaDecimalesConCerosFinales() {
        assertThat(validator.validate(productoVario("Servicio", "10.2300", 1))).isEmpty();
    }

    @Test
    void productoVarioRechazaDescripcionMayorA150Caracteres() {
        String descripcion = "a".repeat(151);

        assertThat(violaciones(productoVario(descripcion, "10.00", 1)))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("150 caracteres"));
    }

    @Test
    void productoVarioAceptaDescripcionDe150Caracteres() {
        String descripcion = "a".repeat(150);

        assertThat(validator.validate(productoVario(descripcion, "10.00", 1))).isEmpty();
    }

    @Test
    void tipoDetalleEsObligatorio() {
        DetalleVentaRequestDTO detalle = new DetalleVentaRequestDTO();
        detalle.setCantidad(1);

        assertThat(violaciones(detalle))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("tipo de detalle"));
    }

    @Test
    void cantidadEsObligatoria() {
        DetalleVentaRequestDTO detalle = producto(10);
        detalle.setCantidad(null);

        assertThat(violaciones(detalle))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("cantidad"));
    }

    @Test
    void cantidadDebeSerMayorACero() {
        DetalleVentaRequestDTO detalle = producto(10);
        detalle.setCantidad(0);

        assertThat(violaciones(detalle))
                .hasSize(1)
                .allSatisfy(mensaje -> assertThat(mensaje).contains("cantidad"));
    }

    private DetalleVentaRequestDTO producto(Integer idVariante) {
        DetalleVentaRequestDTO detalle = new DetalleVentaRequestDTO();
        detalle.setTipoDetalle(TipoDetalle.PRODUCTO);
        detalle.setIdVariante(idVariante);
        detalle.setCantidad(1);
        return detalle;
    }

    private DetalleVentaRequestDTO productoVario(String descripcion, String precio, Integer cantidad) {
        DetalleVentaRequestDTO detalle = new DetalleVentaRequestDTO();
        detalle.setTipoDetalle(TipoDetalle.PRODUCTO_VARIO);
        detalle.setDescripcion(descripcion);
        detalle.setPrecioUnitario(precio == null ? null : new BigDecimal(precio));
        detalle.setCantidad(cantidad);
        return detalle;
    }

    private Set<String> violaciones(DetalleVentaRequestDTO detalle) {
        return validator.validate(detalle)
                .stream()
                .map(ConstraintViolation::getMessage)
                .collect(java.util.stream.Collectors.toSet());
    }
}
