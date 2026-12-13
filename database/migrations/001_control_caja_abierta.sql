-- Sistema Gestion de Almacen
-- Migracion 001: Control de apertura de caja
--
-- Requisitos:
-- La tabla cajas debe existir.
-- No debe haber mas de una caja abierta.
-- Ejecutar una sola vez si la restriccion no existe.

USE almacen_db;

ALTER TABLE cajas
    ADD COLUMN control_caja_abierta INT
        GENERATED ALWAYS AS (
            CASE
                WHEN estado = 'ABIERTA' THEN 1
                ELSE NULL
                END
            ) STORED,
ADD UNIQUE INDEX uk_caja_abierta (control_caja_abierta);