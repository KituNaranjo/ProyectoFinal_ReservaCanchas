-- =====================================================================
-- E4 · Script 00 — Creación de las bases de datos por microservicio
-- Sistema de Reserva de Canchas Deportivas
-- Motor: PostgreSQL 16
-- ---------------------------------------------------------------------
-- Cada microservicio es dueño exclusivo de su base de datos (patrón
-- "Database per Service"). Ningún microservicio accede a las tablas de
-- otro: la integración se realiza siempre vía API REST.
-- =====================================================================

CREATE DATABASE usuarios_db;
CREATE DATABASE canchas_db;
CREATE DATABASE reservas_db;

COMMENT ON DATABASE usuarios_db IS 'Propietario: ms-usuarios';
COMMENT ON DATABASE canchas_db  IS 'Propietario: ms-canchas';
COMMENT ON DATABASE reservas_db IS 'Propietario: ms-reservas (ms-reportes NO accede aquí, consume su API)';
