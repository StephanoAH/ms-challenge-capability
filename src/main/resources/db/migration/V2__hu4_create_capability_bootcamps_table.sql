-- HU 4: Registrar bootcamp
-- Tabla de relación entre bootcamps y capacidades.
-- Evita asociar la misma capacidad más de una vez al mismo bootcamp.

CREATE TABLE IF NOT EXISTS capability_bootcamps (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_capability BIGINT NOT NULL COMMENT 'Identificador de la capacidad asociada',
    id_bootcamp BIGINT NOT NULL COMMENT 'Identificador del bootcamp asociado',
    CONSTRAINT uk_bootcamp_capability UNIQUE (id_bootcamp, id_capability),
    CONSTRAINT fk_cap_boot_capability
        FOREIGN KEY (id_capability) REFERENCES capabilities (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
