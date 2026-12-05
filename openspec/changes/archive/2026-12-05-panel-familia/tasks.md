# Tasks

## 1. Hijos

- [x] 1.1 Migración `V2__hijos_agenda_pendientes.sql` con todas las tablas del change e índices por `(familia_id, fecha)`; la app arranca con `ddl-auto: validate`
- [x] 1.2 Modelo, repositorio y `HijosService` con alta, edición, color único entre hermanos (salvo con los seis en uso), edad y baja con confirmación; pruebas unitarias de color y edad
- [x] 1.3 Páginas de hijos (lista, formulario y confirmación de baja) con la paleta del prototipo; pruebas MockMvc de «Alta de un hijo», «Fecha de nacimiento futura» y «Color de un hermano»

## 2. Agenda

- [x] 2.1 Modelo y `AgendaService` con validaciones, para quién y series semanales calculadas por rango sin N+1; pruebas unitarias del cálculo («Natación dos días»)
- [x] 2.2 Formulario de alta y edición y `/agenda` por semanas; pruebas MockMvc de «Cita con hora», «Hora de fin anterior», «Cosa de la familia» y «Semana siguiente»

## 3. Pendientes

- [x] 3.1 Modelo y `PendientesService` con material, enlace a la agenda (fecha propuesta y límite), hecho y vencido; pruebas unitarias de «Fecha límite posterior» y «Pendiente vencido»
- [x] 3.2 Formulario con lista de material y marcado de comprado y hecho; pruebas MockMvc de «Trabajo con fecha límite», «Material del trabajo» y «Disfraz para la actuación»

## 4. Panel

- [x] 4.1 `PanelFamiliaService` que compone Hoy, Esta semana, Pendientes e Importantes para la familia y el filtro; pruebas unitarias de «Actividad repetida hoy», «Pendiente en su día», «Importante resuelto» y «Solo Lucía»
- [x] 4.2 Plantilla `familia/inicio.html` a partir del prototipo, con el bloque de Pendientes, el estado sin hijos y el marcado de importante y hecho por POST; pruebas MockMvc de «Saludo del día», «Sin importantes», «Cosa de dos hijos», «Marcar hecho desde el panel» y «Recién registrada»

## 5. Acceso y cierre

- [x] 5.1 Prueba `PanelFamiliaIT` contra PostgreSQL de pruebas con dos familias: «Pendiente de otra familia», «Cosa compartida» (baja de un hijo) y un recorrido completo
- [x] 5.2 Revisión en local a 1280 y en móvil con capturas; `./gradlew build` y `openspec validate panel-familia --strict` sin errores; actualizar la tabla de paquetes de `AGENTS.md`

## Workflow follow-up

- Archivar sincronizando `hijos`, `agenda`, `pendientes`, `panel-familia` y `acceso`.
- Changes siguientes: salud (vacunas y alergias), otro progenitor en la familia, avisos por correo, lo que toca según la edad.
