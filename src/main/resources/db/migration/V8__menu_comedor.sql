-- Menús del comedor que manda el cole, sus días y el menú de cada hijo.
CREATE TABLE menu_comedor (
    id          BIGSERIAL    PRIMARY KEY,
    familia_id  BIGINT       NOT NULL REFERENCES familia (id),
    nombre      VARCHAR(60)  NOT NULL,
    creado_en   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_menu_comedor UNIQUE (familia_id, nombre)
);

-- Un día de un menú; leer otra vez o un cambio puntual lo sustituye.
CREATE TABLE menu_dia (
    id          BIGSERIAL    PRIMARY KEY,
    menu_id     BIGINT       NOT NULL REFERENCES menu_comedor (id) ON DELETE CASCADE,
    fecha       DATE         NOT NULL,
    primero     VARCHAR(150),
    segundo     VARCHAR(150),
    postre      VARCHAR(150),
    correo_id   BIGINT       REFERENCES correo_leido (id) ON DELETE SET NULL,
    CONSTRAINT uq_menu_dia UNIQUE (menu_id, fecha)
);
CREATE INDEX ix_menu_dia_correo ON menu_dia (correo_id);

-- Sin fila, el hijo come en el cole el menú que mande el cole (menu_id nulo).
CREATE TABLE comedor_hijo (
    hijo_id       BIGINT   PRIMARY KEY REFERENCES hijo (id) ON DELETE CASCADE,
    menu_id       BIGINT   REFERENCES menu_comedor (id) ON DELETE SET NULL,
    come_en_cole  BOOLEAN  NOT NULL DEFAULT TRUE
);
