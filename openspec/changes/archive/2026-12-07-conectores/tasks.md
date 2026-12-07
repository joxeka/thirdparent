# Tasks

Petición literal de José Carlos:

> En lugar de Correo, que ponga una descripción más general, como Conectores o algo así, por si luego vamos añadiendo mas cosas a parte del correo...y que salga por secciones, de momento solo una Correo.

Concreta lo que no decía: la página pasa a `/conectores`, `/correo` lleva a ella para no romper enlaces guardados, y las acciones del correo (conectar, leer, revisar…) siguen bajo `/correo/…` y vuelven a `/conectores`.

- [x] 1.1 Página `/conectores` con la sección «Correo», menú «Conectores» y `/correo` como dirección antigua; pruebas de «Correo como sección», «Dirección antigua del correo» y «Solo con sesión»
- [x] 1.2 Enlaces y vueltas que iban a `/correo` (avisos del inicio, cancelar, apuntar desde la revisión) llevan a `/conectores`; pruebas actualizadas
- [x] 1.3 `openspec validate --strict`, pruebas y archivo del change
