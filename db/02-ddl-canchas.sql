-- =====================================================================
-- E4 · Script 02 — DDL de canchas_db  (microservicio: ms-canchas)
-- =====================================================================
\connect canchas_db

-- ---------------------------------------------------------------------
-- deporte: catálogo de deportes soportados (pádel, tenis, básquet)
-- ---------------------------------------------------------------------
CREATE TABLE deporte (
    id     BIGSERIAL   PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL,
    nombre VARCHAR(60) NOT NULL,
    CONSTRAINT uq_deporte_codigo UNIQUE (codigo)
);

-- ---------------------------------------------------------------------
-- cancha: catálogo de canchas y su horario de atención (RN-07)
-- ---------------------------------------------------------------------
CREATE TABLE cancha (
    id                      BIGSERIAL    PRIMARY KEY,
    nombre                  VARCHAR(80)  NOT NULL,
    deporte_id              BIGINT       NOT NULL,
    hora_apertura           TIME         NOT NULL,
    hora_cierre             TIME         NOT NULL,
    duracion_bloque_minutos INTEGER      NOT NULL DEFAULT 60,
    ubicacion               VARCHAR(120),
    activa                  BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_creacion          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_cancha_nombre   UNIQUE (nombre),
    CONSTRAINT fk_cancha_deporte  FOREIGN KEY (deporte_id) REFERENCES deporte (id),
    CONSTRAINT chk_cancha_horario CHECK (hora_cierre > hora_apertura),
    CONSTRAINT chk_cancha_bloque  CHECK (duracion_bloque_minutos IN (30, 60, 90, 120))
);

CREATE INDEX ix_cancha_deporte ON cancha (deporte_id);
CREATE INDEX ix_cancha_activa  ON cancha (activa);

-- ---------------------------------------------------------------------
-- bloqueo_mantenimiento: franjas en que la cancha no admite reservas
-- ---------------------------------------------------------------------
CREATE TABLE bloqueo_mantenimiento (
    id             BIGSERIAL    PRIMARY KEY,
    cancha_id      BIGINT       NOT NULL,
    fecha          DATE         NOT NULL,
    hora_inicio    TIME         NOT NULL,
    hora_fin       TIME         NOT NULL,
    motivo         VARCHAR(200) NOT NULL,
    fecha_creacion TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bloqueo_cancha FOREIGN KEY (cancha_id) REFERENCES cancha (id) ON DELETE CASCADE,
    CONSTRAINT chk_bloqueo_rango CHECK (hora_fin > hora_inicio)
);

CREATE INDEX ix_bloqueo_cancha_fecha ON bloqueo_mantenimiento (cancha_id, fecha);

COMMENT ON TABLE  cancha                       IS 'Catálogo administrado exclusivamente por el rol ADMINISTRADOR (RN-07)';
COMMENT ON COLUMN cancha.duracion_bloque_minutos IS 'RN-01: tamaño del bloque horario reservable (por defecto 60 min)';
COMMENT ON COLUMN cancha.activa                IS 'Inactivar en lugar de borrar preserva la trazabilidad histórica';
COMMENT ON TABLE  bloqueo_mantenimiento        IS 'Franjas de mantenimiento: el bloque se reporta como BLOQUEADO y no es reservable';
