# Tasks

## 1. Agenda por días

- [x] 1.1 `AgendaPorDias` (dos carriles, tramos, vencidos, más adelante) y `Plazos`; prueba de «Lo que pasa y lo que hay que preparar», «Sin preparar a tiempo» y «Diez días cada vez»
- [x] 1.2 `AgendaPorDiasService` y `AgendaPorDiasController` con filtro por hijo y por carril; CSS; pruebas MockMvc de los escenarios de la agenda
- [x] 1.3 Quitar la vista semanal y la lista de pendientes; `/pendientes` lleva a la agenda; volver tras guardar con `RutaAgenda`; menú sin Pendientes; pruebas de «En la agenda»

## 2. La agenda es el inicio

Petición: «La agenda, que sea la página de inicio...fusionalas, porque quiero que salga el espacio de hoy, y lo importante. Lo de Esta semana y lo de los niños no hace falta, se puede ir mediante el menú Hijos».

- [x] 2.1 `/familia` con la agenda por días, el saludo, los avisos del correo y lo importante (plantilla `familia/inicio`); `/agenda` redirige; `RutaAgenda` y las vueltas van a `/familia`; menú sin Agenda; pruebas de «Actividad repetida hoy», «Sin importantes», «Solo Lucía», «Sin semana ni lista aparte» y «Direcciones de antes»
- [x] 2.2 Quitar Esta semana, Tus hijos, el bloque Pendientes y su ajuste de días (`AjustesFamiliaService`, formulario de ajustes, `PendientesPorFecha` y su fragmento); `/familia/ajustes` se queda con las reglas por remitente, enlazadas desde `/correo`

## 3. Cierre

- [x] 3.1 `./gradlew build` contra la base de pruebas y `openspec validate agenda-por-dias --strict`
- [x] 3.2 Visto bueno de José Carlos en la app; archivar el change
