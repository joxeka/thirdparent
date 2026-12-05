-- Cuántos días por delante enseña el inicio en su bloque de pendientes (los vencidos salen siempre).
ALTER TABLE familia ADD COLUMN dias_pendientes_inicio INT NOT NULL DEFAULT 7;
ALTER TABLE familia ADD CONSTRAINT ck_familia_dias_pendientes CHECK (dias_pendientes_inicio BETWEEN 1 AND 60);
