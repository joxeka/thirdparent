# Design

## Context

Ya existen las familias y sus cuentas (spec `cuentas`); `/familia` es una bienvenida. El diseño visual está en el prototipo `docs/prototipos/familia-inicio.html` y en `static/css/familia.css`. Motivación y alcance: `proposal.md`.

## Goals / Non-Goals

**Goals:** que la home responda «¿qué tengo hoy y esta semana, y qué me falta por hacer?» en un vistazo, para todos los hijos a la vez.

**Non-Goals:**
- salud: vacunas, alergias y la ficha médica (las citas médicas sí entran, como tipo de la agenda);
- invitar a otros miembros de la familia;
- avisos;
- excepciones dentro de una serie semanal (saltarse un día suelto);
- calendario mensual;
- adjuntar archivos.

## Decisions

### D1. Paquetes por funcionalidad
`hijos`, `agenda` y `pendientes` son dueños de sus datos. El panel (`familia`) no tiene tablas: un `PanelFamiliaService` pide a los servicios de los otros paquetes lo de un rango de fechas y lo compone. Alternativa descartada: una sola tabla de «cosas» con tipo, que mezcla reglas distintas (repetición en la agenda, material y estado en los pendientes).

### D2. Familia en cada consulta
Toda tabla nueva lleva `familia_id`, y todo método de servicio recibe la familia de la sesión (`UsuarioAutenticado.familiaId()`). Los repositorios buscan siempre por `id` y `familia_id` a la vez (`findByIdAndFamiliaId`), y si no encuentran nada se responde 404. Así se cumple el requisito de acceso «Datos de cada familia» sin comprobaciones sueltas en los controladores.

### D3. Para quién: tabla de unión
`agenda_hijo` y `pendiente_hijo` relacionan cada cosa con 0..n hijos; sin filas, es de la familia. Al borrar un hijo se borran sus filas de unión y, después, las cosas que se han quedado sin hijos y que eran solo suyas. Para distinguirlas de las de la familia, se mira qué tenían antes del borrado, dentro de la misma transacción.

### D4. Repetición semanal calculada, no guardada
Una cosa repetida se guarda una vez, con sus días de la semana (máscara de bits de lunes a domingo), su fecha de inicio y su fecha de fin opcional. Las apariciones de un rango se calculan en el servicio al leer. Una consulta trae las cosas sueltas del rango y las series que lo solapan, y otra trae sus hijos, sin N+1. Alternativa descartada: guardar cada aparición, que obliga a regenerarlas al editar y no tiene fin si no hay fecha de fin.

### D5. Pendientes y su material
`pendiente` (título, tipo, fecha límite, hecho, importante, `agenda_id` opcional con `ON DELETE SET NULL`) y `pendiente_material` (texto, comprado, orden). Para el avance «2 de 3» se cuentan las filas en la misma consulta del listado. Solo se puede ligar un pendiente a una cosa que no se repita (spec `pendientes`), para que «su fecha» sea única.

### D6. Importante como columna
`importante` es un booleano en `agenda` y en `pendiente`. Marcarlo es un POST con CSRF que vuelve a la misma página. Lo importante pasado o hecho no se borra: simplemente deja de salir.

### D7. Paleta y colores
Seis colores fijos (coral, naranja, pera, menta, azul y lila), guardados por nombre y con sus tokens en `familia.css`. La unicidad entre hermanos se comprueba en el servicio (no con un índice único, porque a partir del séptimo hijo se permite repetir).

### D8. Fechas
`LocalDate` y `LocalTime` en la zona de `RelojConfig` (Europe/Madrid). La semana va de lunes a domingo, calculada con `TemporalAdjusters`. Los textos de fecha se formatean con el locale `es_ES`.

### D9. Filtro por hijo
El filtro es un parámetro `?hijo={id}` que filtra en el servidor, para que funcione sin JavaScript y se pueda enlazar. El script del prototipo no se usa.

## Risks / Trade-offs

- [Muchas series largas hacen pesado calcular el rango] → El rango del panel es de una semana y la consulta solo trae las series que lo solapan.
- [Una serie sin fecha de fin sigue apareciendo en vacaciones] → Se puede poner fecha de fin. Saltarse días sueltos queda para otro change.
- [Al borrar un hijo se pierde lo apuntado solo para él] → Confirmación explícita, que dice cuántas cosas se borrarán.

## Migration Plan

`V2__hijos_agenda_pendientes.sql` añade `hijo`, `agenda`, `agenda_hijo`, `pendiente`, `pendiente_hijo` y `pendiente_material`, todas con `familia_id`, y los índices por `(familia_id, fecha)`. No toca la V1.

## Open Questions

- ¿Hace falta ver un mes entero en la agenda? Se puede añadir sin cambiar estas specs.
