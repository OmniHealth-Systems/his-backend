CREATE TABLE direccion (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    departamento VARCHAR(255) NOT NULL,
    ciudad VARCHAR(255) NOT NULL,
    provincia VARCHAR(255) NOT NULL
);

CREATE TABLE aseguradora (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    telefono VARCHAR(255),
    email VARCHAR(255),
    CONSTRAINT uk_aseguradora_nombre UNIQUE (nombre)
);

CREATE TABLE paciente (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(255) NOT NULL,
    apellidos VARCHAR(255) NOT NULL,
    edad INT,
    email VARCHAR(255) NOT NULL,
    fecha_nacimiento DATE NOT NULL,
    sexo ENUM('FEMENINO', 'MASCULINO') NOT NULL,
    estado_civil ENUM('SOLTERO', 'CASADO', 'DIVORCIADO', 'VIUDo') NOT NULL,
    telefono VARCHAR(255) NOT NULL,
    nacionalidad VARCHAR(255) NOT NULL,
    id_direccion BIGINT NOT NULL,
    tipo_documento VARCHAR(255) NOT NULL,
    dni VARCHAR(255) NOT NULL,
    contacto_emergencia VARCHAR(255) NOT NULL,
    id_seguro_medico BIGINT NOT NULL,
    CONSTRAINT uk_paciente_email UNIQUE (email),
    CONSTRAINT uk_paciente_dni UNIQUE (dni),
    CONSTRAINT fk_paciente_direccion FOREIGN KEY (id_direccion) REFERENCES direccion(id),
    CONSTRAINT fk_paciente_aseguradora FOREIGN KEY (id_seguro_medico) REFERENCES aseguradora(id)
);
