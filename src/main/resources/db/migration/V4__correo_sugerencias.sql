-- Lo que la IA sacó de un correo y no se pudo apuntar solo (falta la fecha, algo no cuadra), para que la familia
-- lo apunte desde la revisión con los campos ya rellenos. JSON; se vacía al dar el correo por revisado.
ALTER TABLE correo_leido ADD COLUMN sugerencias VARCHAR(4000);
