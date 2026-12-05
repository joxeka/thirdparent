-- Correo del cole: la conexión con el buzón de cada familia y el historial de correos leídos.
-- Del correo solo se guardan asunto, fecha, identificador y enlace; nunca el cuerpo ni los adjuntos.
CREATE TABLE correo_conexion (
    id                  BIGSERIAL PRIMARY KEY,
    familia_id          BIGINT        NOT NULL UNIQUE REFERENCES familia (id),
    tipo                VARCHAR(20)   NOT NULL,
    direccion           VARCHAR(254)  NOT NULL,
    -- Contraseña de aplicación cifrada con AES-GCM (clave en CORREO_CLAVE_CIFRADO) y su sal, en hexadecimal.
    contrasena_cifrada  VARCHAR(512)  NOT NULL,
    sal                 VARCHAR(32)   NOT NULL,
    -- Nula hasta que la familia elige la etiqueta; sin ella no se lee nada.
    etiqueta            VARCHAR(200),
    estado              VARCHAR(20)   NOT NULL,
    uid_validity        BIGINT,
    ultimo_uid          BIGINT,
    ultima_lectura      TIMESTAMPTZ,
    creado_en           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_correo_conexion_tipo CHECK (tipo IN ('IMAP_GMAIL')),
    CONSTRAINT ck_correo_conexion_estado CHECK (estado IN ('ACTIVA', 'CAIDA'))
);

CREATE TABLE correo_leido (
    id            BIGSERIAL PRIMARY KEY,
    familia_id    BIGINT         NOT NULL REFERENCES familia (id),
    mensaje_id    VARCHAR(500)   NOT NULL,
    asunto        VARCHAR(300)   NOT NULL,
    fecha         TIMESTAMPTZ    NOT NULL,
    enlace        VARCHAR(500),
    estado        VARCHAR(20)    NOT NULL,
    -- Títulos de lo creado y motivos o avisos, una línea por elemento.
    creado        VARCHAR(1000),
    motivos       VARCHAR(2000),
    intentos      INT            NOT NULL DEFAULT 0,
    procesado_en  TIMESTAMPTZ,
    CONSTRAINT uq_correo_leido_mensaje UNIQUE (familia_id, mensaje_id),
    CONSTRAINT ck_correo_leido_estado CHECK (estado IN ('PENDIENTE', 'CREADO', 'SIN_NADA', 'POR_REVISAR', 'YA_ESTABA', 'REVISADO'))
);
CREATE INDEX ix_correo_leido_familia_fecha ON correo_leido (familia_id, fecha DESC);

ALTER TABLE agenda ADD COLUMN correo_id BIGINT REFERENCES correo_leido (id) ON DELETE SET NULL;
ALTER TABLE pendiente ADD COLUMN correo_id BIGINT REFERENCES correo_leido (id) ON DELETE SET NULL;
CREATE INDEX ix_agenda_correo ON agenda (correo_id);
CREATE INDEX ix_pendiente_correo ON pendiente (correo_id);
