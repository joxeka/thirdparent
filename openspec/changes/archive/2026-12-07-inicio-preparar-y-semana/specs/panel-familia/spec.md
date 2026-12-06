## MODIFIED Requirements

### Requirement: Hoy
El inicio en `/familia` SHALL empezar por lo que hay que preparar y seguir con la agenda de la semana de hoy, como las describe la spec de la agenda; el día de hoy SHALL tener sus cosas de la agenda, incluidas las que tocan por repetición.

#### Scenario: Actividad repetida hoy
- **GIVEN** natación los lunes a las 17:30 para Mario
- **WHEN** la familia abre el inicio un lunes
- **THEN** natación aparece en el día de hoy de la agenda de la semana, a las 17:30

### Requirement: Importantes
Cualquier cosa de la agenda y cualquier pendiente SHALL poder marcarse y desmarcarse como importante. El bloque Importante SHALL salir entre lo que hay que preparar y la agenda de la semana cuando se ve la semana de hoy, con las cosas importantes de la agenda de hoy en adelante (de cada serie, solo su próxima vez) y los pendientes importantes sin hacer, por fecha, cada uno con su botón para quitarlo. Sin ninguna, SHALL explicar que lo que se marque como importante aparecerá ahí.

#### Scenario: Importante resuelto
- **GIVEN** un pendiente importante
- **WHEN** se marca como hecho
- **THEN** deja de aparecer en Importante

#### Scenario: Sin importantes
- **GIVEN** una familia sin nada marcado como importante
- **WHEN** abre el inicio
- **THEN** el bloque Importante explica que lo que marque como importante saldrá ahí

### Requirement: Filtro por hijo
El inicio SHALL permitir ver todo o solo lo de un hijo, en lo que hay que preparar, en la agenda de la semana y en Importante. Al elegir un hijo SHALL mostrarse lo suyo y lo de toda la familia, y ocultarse lo que es solo de sus hermanos.

#### Scenario: Solo Lucía
- **GIVEN** natación de Mario y el último día de cole de la familia, los dos importantes y esta semana
- **WHEN** se filtra por Lucía
- **THEN** se ve el último día de cole y no se ve natación

## REMOVED Requirements

### Requirement: Sin semana ni lista aparte
**Reason**: El inicio enseña ahora la lista de lo que hay que preparar y la semana de lunes a domingo.
**Migration**: Ver «Hoy» y las specs de la agenda.

## ADDED Requirements

### Requirement: Sin fichas de los hijos
El inicio MUST NOT repetir las fichas de los hijos, que se ven desde Hijos en el menú.

#### Scenario: Sin fichas de los hijos
- **GIVEN** una familia con hijos, cosas en la agenda y pendientes
- **WHEN** abre el inicio
- **THEN** ve el saludo, lo que hay que preparar, lo importante y la agenda de la semana, sin un bloque Tus hijos
