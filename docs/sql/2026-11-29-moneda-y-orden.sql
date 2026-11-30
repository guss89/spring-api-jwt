-- Cambios de base de datos del 2026-11-29: moneda (currency) y orden de ejercicios (position).
--
-- CUÁNDO USARLO:
--   Solo si la base de datos TIENE DATOS y la app ya creó (o creará) las tablas con ddl-auto=update.
--   Si borras el esquema y dejas que la app cree las tablas desde cero, NO ejecutes este script:
--   Hibernate ya crea las columnas nuevas (currency y position NOT NULL) y los ALTER fallarían.
--
-- CÓMO USARLO:
--   1. Haz un respaldo de la base de datos.
--   2. Ejecuta este archivo completo en MySQL 8 o superior (ROW_NUMBER requiere MySQL 8).
--   3. Arranca la aplicación.
--
-- Es repetible: cada paso comprueba antes si el cambio ya existe, así que puedes volver a ejecutarlo.

USE calisthenics;

-- ---------------------------------------------------------------------------
-- 1. Moneda en membership_plan
-- ---------------------------------------------------------------------------
SET @existe = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'membership_plan' AND COLUMN_NAME = 'currency'
);
SET @sql = IF(@existe = 0,
    'ALTER TABLE membership_plan ADD COLUMN currency CHAR(3) NOT NULL DEFAULT ''MXN''',
    'SELECT ''membership_plan.currency ya existe'' AS aviso');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 2. Moneda en client_payment
--    Si la columna existía sin NOT NULL o sin DEFAULT, se corrige aquí.
-- ---------------------------------------------------------------------------
SET @existe = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'client_payment' AND COLUMN_NAME = 'currency'
);
SET @sql = IF(@existe = 0,
    'ALTER TABLE client_payment ADD COLUMN currency CHAR(3) NOT NULL DEFAULT ''MXN''',
    'SELECT ''client_payment.currency ya existe'' AS aviso');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE client_payment SET currency = 'MXN' WHERE currency IS NULL OR TRIM(currency) = '';
ALTER TABLE client_payment MODIFY COLUMN currency CHAR(3) NOT NULL DEFAULT 'MXN';

UPDATE membership_plan SET currency = 'MXN' WHERE currency IS NULL OR TRIM(currency) = '';

-- ---------------------------------------------------------------------------
-- 3. Orden de ejercicios: position en routine_exercise
-- ---------------------------------------------------------------------------
SET @existe = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'routine_exercise' AND COLUMN_NAME = 'position'
);
SET @sql = IF(@existe = 0,
    'ALTER TABLE routine_exercise ADD COLUMN position INT NULL',
    'SELECT ''routine_exercise.position ya existe'' AS aviso');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Numera 1..n dentro de cada rutina, ordenando por id, para TODAS las filas.
-- Se renumera todo (no solo las inválidas) para no mezclar posiciones válidas con las recién asignadas.
-- Úsalo solo sobre datos anteriores al cambio: si después usaste reordenar, este paso reinicia ese orden.
UPDATE routine_exercise r
JOIN (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY routine_id ORDER BY id) AS rn
    FROM routine_exercise
) t ON r.id = t.id
SET r.position = t.rn;

ALTER TABLE routine_exercise MODIFY COLUMN position INT NOT NULL;

-- ---------------------------------------------------------------------------
-- Verificación (opcional): los tres conteos deben ser 0.
-- ---------------------------------------------------------------------------
SELECT 'membership_plan sin moneda válida' AS problema, COUNT(*) AS filas FROM membership_plan WHERE currency IS NULL OR currency NOT IN ('MXN', 'USD')
UNION ALL
SELECT 'client_payment sin moneda válida', COUNT(*) FROM client_payment WHERE currency IS NULL OR currency NOT IN ('MXN', 'USD')
UNION ALL
SELECT 'routine_exercise sin posición válida', COUNT(*) FROM routine_exercise WHERE position IS NULL OR position < 1;
