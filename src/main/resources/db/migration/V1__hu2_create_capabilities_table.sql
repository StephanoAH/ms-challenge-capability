-- HU 2: Registrar capacidades
-- Creación inicial del catálogo de capacidades tecnológicas con nombre único
-- y descripción obligatoria.

CREATE TABLE IF NOT EXISTS capabilities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL COMMENT 'Nombre único de la capacidad',
    description VARCHAR(90) NOT NULL COMMENT 'Descripción de la capacidad',
    CONSTRAINT uk_capabilities_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
