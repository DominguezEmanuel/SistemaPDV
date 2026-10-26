-- =====================================
-- Indices para optimizar consultas
-- =====================================

-- Indices para Productos / Variantes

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