ALTER TABLE tipo_cita
    MODIFY COLUMN nombre VARCHAR(255) NOT NULL,
    ADD CONSTRAINT uk_tipo_cita_nombre UNIQUE (nombre);
