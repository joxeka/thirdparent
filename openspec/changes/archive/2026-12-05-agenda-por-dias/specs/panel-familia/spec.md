# Spec Delta

## MODIFIED Requirements

### Requirement: Hoy
El inicio en `/familia` SHALL ser la agenda de la familia, como la describe la spec de la agenda: empieza por lo que se quedó sin preparar a tiempo y por Hoy, con las cosas de la agenda de hoy, incluidas las que tocan por repetición, y los pendientes sin hacer que vencen hoy.

#### Scenario: Actividad repetida hoy
- **GIVEN** natación los lunes a las 17:30 para Mario
- **WHEN** la familia abre el inicio un lunes
- **THEN** natación aparece en Hoy, en lo que pasa, a las 17:30

### Requirement: Importantes
Cualquier cosa de la agenda y cualquier pendiente SHALL poder marcarse y desmarcarse como importante. El bloque Importante SHALL salir encima de los días cuando la agenda del inicio empieza hoy, con las cosas importantes de la agenda de hoy en adelante (de cada serie, solo su próxima vez) y los pendientes importantes sin hacer, por fecha, cada uno con su botón para quitarlo. Sin ninguna, SHALL explicar que lo que se marque como importante aparecerá ahí.

#### Scenario: Importante resuelto
- **GIVEN** un pendiente importante
- **WHEN** se marca como hecho
- **THEN** deja de aparecer en Importante

#### Scenario: Sin importantes
- **GIVEN** una familia sin nada marcado como importante
- **WHEN** abre el inicio
- **THEN** el bloque Importante explica que lo que marque como importante saldrá ahí

### Requirement: Filtro por hijo
El inicio SHALL permitir ver todo o solo lo de un hijo, en los días y en Importante. Al elegir un hijo SHALL mostrarse lo suyo y lo de toda la familia, y ocultarse lo que es solo de sus hermanos.

#### Scenario: Solo Lucía
- **GIVEN** natación de Mario y el último día de cole de la familia, los dos importantes y esta semana
- **WHEN** se filtra por Lucía
- **THEN** se ve el último día de cole y no se ve natación

## ADDED Requirements

### Requirement: Sin semana ni lista aparte
El inicio MUST NOT repetir en bloques aparte lo que ya enseñan sus días: ni la semana de lunes a domingo, ni la lista de pendientes, ni las fichas de los hijos, que se ven desde Hijos en el menú.

#### Scenario: Sin semana ni lista aparte
- **GIVEN** una familia con hijos, cosas en la agenda y pendientes
- **WHEN** abre el inicio
- **THEN** ve el saludo, lo importante y los días de la agenda, sin bloques Esta semana, Pendientes ni Tus hijos

## REMOVED Requirements

### Requirement: Esta semana
**Reason**: José Carlos quiere que el inicio sea la agenda, con hoy y lo importante; los días de la agenda ya enseñan esta semana.
**Migration**: los días de esta semana salen en el inicio, en el tramo Esta semana de la agenda.

### Requirement: Pendientes en el panel
**Reason**: lo que hay que preparar sale en la agenda del inicio, en su carril y con su casilla de hecho.
**Migration**: los pendientes se ven y se marcan hechos en el carril de lo que hay que preparar del inicio.
