-- =========================================================
-- SISTEMA PDV
-- Archivo: V3__create_indexes.sql
-- Propósito: concentrar todos los índices del esquema.
--
-- Se ejecuta después de V1__create_schema_initial.sql y
-- V2__create_schema_final.sql. Las tablas ya deben existir.
-- =========================================================

-- Necesaria para las búsquedas parciales (%texto%) con GIN.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- =========================================================
-- TABLA: productos
-- =========================================================

-- Orden por nombre (listado por defecto del catálogo).
CREATE INDEX idx_productos_nombre
    ON productos (nombre);

-- Filtros por categoría y estado (productos activos/inactivos).
CREATE INDEX idx_productos_categoria_activo
    ON productos (id_categoria, activo);

-- Búsquedas parciales: lower(nombre) LIKE '%texto%'.
CREATE INDEX idx_productos_nombre_trgm
    ON productos USING GIN (lower(nombre) gin_trgm_ops);

-- Igualdad case-insensitive: findByNombreIgnoreCase / existsByNombreIgnoreCase.
CREATE INDEX idx_productos_nombre_lower
    ON productos (lower(nombre));

-- =========================================================
-- TABLA: variantes_producto
-- =========================================================

-- Variantes por producto, filtrando las activas.
CREATE INDEX idx_variantes_producto_activo
    ON variantes_producto (id_producto, activo);

-- Búsquedas parciales por nombre de variante.
CREATE INDEX idx_variantes_nombre_trgm
    ON variantes_producto USING GIN (lower(nombre_variante) gin_trgm_ops);

-- Búsquedas parciales por código de barras.
CREATE INDEX idx_variantes_codigo_barras_trgm
    ON variantes_producto USING GIN (lower(codigo_barras) gin_trgm_ops);

-- =========================================================
-- TABLA: productos_canales
-- =========================================================

-- Consultas por canal de venta y soporte de FK.
CREATE INDEX idx_productos_canales_canal
    ON productos_canales (id_canal_venta);

-- =========================================================
-- TABLA: stock
-- =========================================================

-- Filtros por canal y estado (DISPONIBLE, STOCK_BAJO, SIN_STOCK).
CREATE INDEX idx_stock_canal_estado
    ON stock (id_canal_venta, estado);

-- Alertas de stock y filtros solo por estado.
CREATE INDEX idx_stock_estado
    ON stock (estado);

-- =========================================================
-- TABLA: cajas
-- =========================================================

-- Historial de cajas por usuario y soporte de FK.
CREATE INDEX idx_cajas_usuario
    ON cajas (id_usuario);

-- Solo puede existir una caja abierta a la vez.
CREATE UNIQUE INDEX uk_cajas_abierta
    ON cajas (estado)
    WHERE estado = 'ABIERTA';

-- Historial de cajas por rango de fechas.
CREATE INDEX idx_cajas_fecha_apertura
    ON cajas (fecha_apertura);

-- =========================================================
-- TABLA: ventas
-- =========================================================

-- Ventas por caja y soporte de FK.
CREATE INDEX idx_ventas_caja
    ON ventas (id_caja);

-- Reportes y dashboard por rango de fechas.
CREATE INDEX idx_ventas_fecha_hora
    ON ventas (fecha_hora);

-- Ventas por usuario y soporte de FK.
CREATE INDEX idx_ventas_usuario
    ON ventas (id_usuario);

-- =========================================================
-- TABLA: detalle_ventas
-- =========================================================

-- Detalle por venta (reportes y obtención de una venta).
CREATE INDEX idx_detalle_ventas_venta
    ON detalle_ventas (id_venta);

-- Variantes vendidas y soporte de FK.
CREATE INDEX idx_detalle_ventas_variante
    ON detalle_ventas (id_variante);

-- =========================================================
-- TABLA: pagos
-- =========================================================

-- Pagos por venta, filtrando por medio de pago (arqueo de caja).
CREATE INDEX idx_pagos_venta_medio
    ON pagos (id_venta, medio_pago);

-- =========================================================
-- TABLA: movimientos_caja
-- =========================================================

-- Suma de movimientos por caja y tipo (arqueo de caja).
CREATE INDEX idx_movimientos_caja_caja_tipo
    ON movimientos_caja (id_caja, tipo_movimiento)
    INCLUDE (importe);

-- =========================================================
-- TABLA: movimientos_stock
-- =========================================================

-- Últimos movimientos de un registro de stock.
CREATE INDEX idx_movimientos_stock_stock_fecha
    ON movimientos_stock (id_stock, fecha_hora DESC);

-- Movimientos por usuario y soporte de FK.
CREATE INDEX idx_movimientos_stock_usuario
    ON movimientos_stock (id_usuario);
