\connect reservas_db

CREATE TABLE estado_reserva (
    id          BIGINT       PRIMARY KEY,
    codigo      VARCHAR(20)  NOT NULL,
    descripcion VARCHAR(120) NOT NULL,
    CONSTRAINT uq_estado_reserva_codigo UNIQUE (codigo)
);

CREATE TABLE reserva (
    id                BIGSERIAL    PRIMARY KEY,
    cancha_id         BIGINT       NOT NULL,
    cancha_nombre     VARCHAR(80)  NOT NULL,
    deporte_codigo    VARCHAR(20)  NOT NULL,
    usuario_id        BIGINT       NOT NULL,
    usuario_email     VARCHAR(180) NOT NULL,
    fecha             DATE         NOT NULL,
    hora_inicio       TIME         NOT NULL,
    hora_fin          TIME         NOT NULL,
    estado_id         BIGINT       NOT NULL,
    fecha_creacion    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cancelacion TIMESTAMP,
    cancelada_por     VARCHAR(180),
    motivo_cancelacion VARCHAR(200),
    CONSTRAINT fk_reserva_estado FOREIGN KEY (estado_id) REFERENCES estado_reserva (id),
    CONSTRAINT chk_reserva_rango CHECK (hora_fin > hora_inicio)
);

CREATE UNIQUE INDEX ux_reserva_bloque_confirmado
    ON reserva (cancha_id, fecha, hora_inicio)
    WHERE estado_id = 1;

CREATE INDEX ix_reserva_usuario       ON reserva (usuario_id, estado_id);
CREATE INDEX ix_reserva_cancha_fecha  ON reserva (cancha_id, fecha);
CREATE INDEX ix_reserva_fecha_estado  ON reserva (fecha, estado_id);

COMMENT ON INDEX ux_reserva_bloque_confirmado IS 'RN-02 / RN-05: unicidad del bloque solo mientras la reserva está CONFIRMADA';
COMMENT ON COLUMN reserva.cancha_id     IS 'Referencia lógica a canchas_db.cancha.id (sin FK física: bases separadas)';
COMMENT ON COLUMN reserva.usuario_id    IS 'Referencia lógica a usuarios_db.usuario.id (sin FK física: bases separadas)';
COMMENT ON COLUMN reserva.cancelada_por IS 'Email de quien canceló: el propio usuario (RN-03) o un administrador';
