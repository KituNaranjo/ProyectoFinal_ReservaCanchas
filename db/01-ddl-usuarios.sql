-- =====================================================================
-- E4 · Script 01 — DDL de usuarios_db  (microservicio: ms-usuarios)
-- =====================================================================
\connect usuarios_db

-- ---------------------------------------------------------------------
-- rol: catálogo de roles del sistema (3NF, evita repetir literales)
-- ---------------------------------------------------------------------
CREATE TABLE rol (
    id          BIGSERIAL    PRIMARY KEY,
    codigo      VARCHAR(30)  NOT NULL,
    descripcion VARCHAR(120) NOT NULL,
    CONSTRAINT uq_rol_codigo UNIQUE (codigo)
);

-- ---------------------------------------------------------------------
-- usuario: credenciales y datos del usuario final / administrador
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id             BIGSERIAL    PRIMARY KEY,
    nombre         VARCHAR(120) NOT NULL,
    email          VARCHAR(180) NOT NULL,
    password_hash  VARCHAR(120) NOT NULL,
    telefono       VARCHAR(30),
    activo         BOOLEAN      NOT NULL DEFAULT TRUE,
    rol_id         BIGINT       NOT NULL,
    fecha_creacion TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_usuario_email UNIQUE (email),
    CONSTRAINT fk_usuario_rol   FOREIGN KEY (rol_id) REFERENCES rol (id)
);

CREATE INDEX ix_usuario_rol    ON usuario (rol_id);
CREATE INDEX ix_usuario_activo ON usuario (activo);

COMMENT ON TABLE  usuario                IS 'Usuarios del sistema (rol ADMINISTRADOR o USUARIO_FINAL)';
COMMENT ON COLUMN usuario.password_hash  IS 'Hash BCrypt; nunca se almacena la contraseña en claro';
COMMENT ON COLUMN usuario.activo         IS 'RN: un usuario inactivo no puede autenticarse ni reservar';
