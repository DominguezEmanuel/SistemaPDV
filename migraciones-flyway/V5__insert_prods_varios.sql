----------------------------------------------------------------------------
-- Agregar columnas 'descripcion' y 'tipo_detalle' a la tabla detalle_ventas
----------------------------------------------------------------------------

ALTER TABLE detalle_ventas
    ADD COLUMN descripcion VARCHAR(150),
    ADD COLUMN tipo_detalle VARCHAR(20) NOT NULL DEFAULT 'PRODUCTO';

-- Permitir variante nula
ALTER TABLE detalle_ventas
    ALTER COLUMN id_variante DROP NOT NULL;

-- Agregar restricciones de integridad
ALTER TABLE detalle_ventas
    ADD CONSTRAINT chk_detalle_ventas_tipo
        CHECK (tipo_detalle IN ('PRODUCTO', 'PRODUCTO_VARIO')),
    ADD CONSTRAINT chk_detalle_ventas_tipo_variante
        CHECK (
            (tipo_detalle = 'PRODUCTO' AND id_variante IS NOT NULL)
            OR
            (tipo_detalle = 'PRODUCTO_VARIO' AND id_variante IS NULL)
        ),
    ADD CONSTRAINT chk_detalle_ventas_vario_precio
        CHECK (tipo_detalle <> 'PRODUCTO_VARIO' OR precio_unitario > 0),
    ADD CONSTRAINT chk_detalle_ventas_vario_descripcion
        CHECK (tipo_detalle <> 'PRODUCTO_VARIO'
               OR descripcion IS NULL
               OR length(trim(descripcion)) > 0);