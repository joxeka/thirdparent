-- Hijos, agenda y pendientes. Todas las tablas llevan familia_id: cada consulta se
-- limita a la familia de la sesión.
CREATE TABLE hijo (
    id                BIGSERIAL PRIMARY KEY,
    familia_id        BIGINT      NOT NULL REFERENCES familia (id),
    nombre            VARCHAR(40) NOT NULL,
    fecha_nacimiento  DATE        NOT NULL,
    color             VARCHAR(10) NOT NULL,
    creado_en         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_hijo_color CHECK (color IN ('CORAL', 'NARANJA', 'PERA', 'MENTA', 'AZUL', 'LILA'))
);
CREATE INDEX ix_hijo_familia ON hijo (familia_id);

-- dias_semana: máscara de lunes (1) a domingo (64); NULL si no se repite.
CREATE TABLE agenda (
    id           BIGSERIAL PRIMARY KEY,
    familia_id   BIGINT        NOT NULL REFERENCES familia (id),
    titulo       VARCHAR(100)  NOT NULL,
    tipo         VARCHAR(20)   NOT NULL,
    fecha        DATE          NOT NULL,
    hora_inicio  TIME,
    hora_fin     TIME,
    notas        VARCHAR(1000),
    dias_semana  SMALLINT,
    fecha_fin    DATE,
    importante   BOOLEAN       NOT NULL DEFAULT FALSE,
    creado_en    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_agenda_tipo CHECK (tipo IN ('MEDICO', 'COLE', 'EXTRAESCOLAR', 'CUMPLEANOS', 'TRAMITE', 'OTRO')),
    CONSTRAINT ck_agenda_horas CHECK (hora_fin IS NULL OR (hora_inicio IS NOT NULL AND hora_fin > hora_inicio)),
    CONSTRAINT ck_agenda_dias CHECK (dias_semana IS NULL OR dias_semana BETWEEN 1 AND 127),
    CONSTRAINT ck_agenda_fin CHECK (fecha_fin IS NULL OR (dias_semana IS NOT NULL AND fecha_fin >= fecha))
);
CREATE INDEX ix_agenda_familia_fecha ON agenda (familia_id, fecha);

CREATE TABLE agenda_hijo (
    agenda_id  BIGINT NOT NULL REFERENCES agenda (id) ON DELETE CASCADE,
    hijo_id    BIGINT NOT NULL REFERENCES hijo (id) ON DELETE CASCADE,
    PRIMARY KEY (agenda_id, hijo_id)
);
CREATE INDEX ix_agenda_hijo_hijo ON agenda_hijo (hijo_id);

CREATE TABLE pendiente (
    id            BIGSERIAL PRIMARY KEY,
    familia_id    BIGINT        NOT NULL REFERENCES familia (id),
    titulo        VARCHAR(100)  NOT NULL,
    tipo          VARCHAR(20)   NOT NULL,
    fecha_limite  DATE          NOT NULL,
    notas         VARCHAR(1000),
    hecho         BOOLEAN       NOT NULL DEFAULT FALSE,
    importante    BOOLEAN       NOT NULL DEFAULT FALSE,
    agenda_id     BIGINT        REFERENCES agenda (id) ON DELETE SET NULL,
    creado_en     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_pendiente_tipo CHECK (tipo IN ('TRABAJO', 'MATERIAL', 'DISFRAZ', 'PAGO', 'TRAMITE', 'OTRO'))
);
CREATE INDEX ix_pendiente_familia_fecha ON pendiente (familia_id, fecha_limite);
CREATE INDEX ix_pendiente_agenda ON pendiente (agenda_id);

CREATE TABLE pendiente_hijo (
    pendiente_id  BIGINT NOT NULL REFERENCES pendiente (id) ON DELETE CASCADE,
    hijo_id       BIGINT NOT NULL REFERENCES hijo (id) ON DELETE CASCADE,
    PRIMARY KEY (pendiente_id, hijo_id)
);
CREATE INDEX ix_pendiente_hijo_hijo ON pendiente_hijo (hijo_id);

CREATE TABLE pendiente_material (
    id            BIGSERIAL PRIMARY KEY,
    pendiente_id  BIGINT       NOT NULL REFERENCES pendiente (id) ON DELETE CASCADE,
    texto         VARCHAR(80)  NOT NULL,
    comprado      BOOLEAN      NOT NULL DEFAULT FALSE,
    orden         INT          NOT NULL
);
CREATE INDEX ix_pendiente_material_pendiente ON pendiente_material (pendiente_id);
