-- =====================================================================
-- E4 · Script 03 — DDL de reservas_db  (microservicio: ms-reservas)
-- =====================================================================
\connect reservas_db

-- ---------------------------------------------------------------------
-- estado_reserva: catálogo de estados (RN-08)
--   1 = CONFIRMADA   2 = CANCELADA   3 = FINALIZADA
--   Los ids son fijos y forman parte del contrato del esquema porque
--   el índice parcial ux_reserva_bloque_confirmado los referencia.
-- ---------------------------------------------------------------------
CREATE TABLE estado_reserva (
    id          BIGINT       PRIMARY KEY,
    codigo      VARCHAR(20)  NOT NULL,
    descripcion VARCHAR(120) NOT NULL,
    CONSTRAINT uq_estado_reserva_codigo UNIQUE (codigo)
);

-- ---------------------------------------------------------------------
-- reserva
--
--   cancha_id y usuario_id son *referencias lógicas* a canchas_db y
--   usuarios_db. No existe FK física entre bases de datos: cada
--   microservicio es dueño de su esquema y la integridad referencial
--   entre contextos se valida en ms-reservas vía API REST.
--
--   cancha_nombre / deporte_codigo / usuario_email se copian en el
--   momento de la reserva (data locality). Es una desnormalización
--   deliberada del patrón "Database per Service": evita llamadas
--   remotas al listar e informar, y congela el dato tal como estaba al
--   reservar, que es lo correcto para un registro histórico.
-- ---------------------------------------------------------------------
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

-- RN-02 — Garantía a nivel de motor: no pueden coexistir dos reservas
-- CONFIRMADAS para la misma cancha, fecha y hora de inicio. El índice es
-- PARCIAL: al cancelar (estado 2) la fila sale del índice y el bloque
-- queda libre automáticamente, que es exactamente lo que pide la RN-05.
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
