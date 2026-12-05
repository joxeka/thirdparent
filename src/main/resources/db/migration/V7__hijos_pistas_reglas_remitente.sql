-- Pistas de cada hijo para que la IA reconozca de quién es un correo, remitente de cada correo leído y
-- reglas de la familia que dicen de quién son los correos de un remitente.
ALTER TABLE hijo
    ADD COLUMN curso       VARCHAR(60),
    ADD COLUMN tutor       VARCHAR(100),
    ADD COLUMN actividades VARCHAR(200),
    ADD COLUMN otra_pista  VARCHAR(200);

ALTER TABLE correo_leido ADD COLUMN remitente VARCHAR(320);

-- para_todos: los correos del remitente son de toda la familia. Si no, de los hijos de regla_remitente_hijo;
-- si se dan de baja todos, la regla deja de aplicarse.
CREATE TABLE regla_remitente (
    id          BIGSERIAL    PRIMARY KEY,
    familia_id  BIGINT       NOT NULL REFERENCES familia (id),
    remitente   VARCHAR(320) NOT NULL,
    para_todos  BOOLEAN      NOT NULL DEFAULT FALSE,
    creado_en   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_regla_remitente UNIQUE (familia_id, remitente)
);

CREATE TABLE regla_remitente_hijo (
    regla_id BIGINT NOT NULL REFERENCES regla_remitente (id) ON DELETE CASCADE,
    hijo_id  BIGINT NOT NULL REFERENCES hijo (id) ON DELETE CASCADE,
    PRIMARY KEY (regla_id, hijo_id)
);
