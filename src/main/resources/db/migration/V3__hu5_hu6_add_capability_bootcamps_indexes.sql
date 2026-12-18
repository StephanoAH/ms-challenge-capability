-- HU 5 y HU 6: Listar bootcamps y eliminar capacidades sin referencias
-- Índices para consultar capacidades por bootcamp y validar rápidamente
-- si una capacidad pertenece a otros bootcamps antes de eliminarla.

ALTER TABLE capability_bootcamps
    ADD INDEX idx_cap_boot_bootcamp (id_bootcamp),
    ADD INDEX idx_cap_boot_capability (id_capability);
