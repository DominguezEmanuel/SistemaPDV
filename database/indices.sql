-- =====================================
-- Indices para optimizar consultas
-- =====================================

----------------------------------------
-- Indices para Productos / Variantes
----------------------------------------

CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Búsqueda parcial por nombre de producto
CREATE INDEX idx_productos_nombre_trgm
    ON productos USING GIN (lower(nombre) gin_trgm_ops);

-- Búsqueda parcial por nombre de variante
CREATE INDEX idx_variantes_nombre_trgm
    ON variantes_producto USING GIN (lower(nombre_variante) gin_trgm_ops);

-- Optimiza búsqueda por categoría
CREATE INDEX idx_productos_categoria
    ON productos (id_categoria);

-- Acelera consultas por producto padre
CREATE INDEX idx_variantes_producto_producto
    ON variantes_producto (id_producto);

---------------------------------------
-- Indices para Producto-Canal
---------------------------------------

-- Optimiza búsquedas por producto asociado.
CREATE INDEX idx_productos_canales_producto
    ON productos_canales (id_producto);

-- Optimiza búsquedas por canal de venta asociado.
CREATE INDEX idx_productos_canales_canal
    ON productos_canales (id_canal_venta);

---------------------------------------
-- Indices para Stock
---------------------------------------

-- Optimiza búsquedas por variante de producto.
CREATE INDEX idx_stock_variante
    ON stock (id_variante);

-- Optimiza búsquedas por canal de venta.
CREATE INDEX idx_stock_canal
    ON stock (id_canal_venta);

-- Optimiza búsquedas por estado de stock.
CREATE INDEX idx_stock_estado
    ON stock (estado);

---------------------------------------
-- Indices para Caja
---------------------------------------

-- Optimiza consultas de caja por usuario
CREATE INDEX idx_cajas_usuario
    ON cajas (id_usuario);

-- Optimiza consulta de caja abierta
CREATE UNIQUE INDEX uq_cajas_abierta
    ON cajas (estado)
    WHERE estado = 'ABIERTA';

-- Optimiza búsqueda por rango de fechas
CREATE INDEX idx_cajas_fecha_apertura
    ON cajas (fecha_apertura);