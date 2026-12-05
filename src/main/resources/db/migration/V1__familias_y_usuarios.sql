-- Familias y personas usuarias. La familia es la dueña de los datos; cada persona
-- pertenece a una familia.
CREATE TABLE familia (
    id         BIGSERIAL PRIMARY KEY,
    creada_en  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE usuario (
    id                      BIGSERIAL PRIMARY KEY,
    familia_id              BIGINT       NOT NULL REFERENCES familia (id),
    nombre                  VARCHAR(80)  NOT NULL,
    correo                  VARCHAR(254) NOT NULL,
    contrasena_hash         VARCHAR(255) NOT NULL,
    rol                     VARCHAR(20)  NOT NULL,
    privacidad_aceptada_en  TIMESTAMPTZ  NOT NULL,
    creado_en               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_usuario_correo UNIQUE (correo),
    CONSTRAINT ck_usuario_correo_minusculas CHECK (correo = lower(correo)),
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('FAMILIA', 'ADMIN'))
);

CREATE INDEX ix_usuario_familia ON usuario (familia_id);
