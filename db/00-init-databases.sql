CREATE DATABASE usuarios_db;
CREATE DATABASE canchas_db;
CREATE DATABASE reservas_db;

COMMENT ON DATABASE usuarios_db IS 'Propietario: ms-usuarios';
COMMENT ON DATABASE canchas_db  IS 'Propietario: ms-canchas';
COMMENT ON DATABASE reservas_db IS 'Propietario: ms-reservas (ms-reportes NO accede aquí, consume su API)';
