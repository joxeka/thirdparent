# Spec Delta

## Purpose

Fija qué muestra la home de la familia en `/familia`: lo de hoy, lo de la semana, los pendientes y lo importante, distinguiendo a cada hijo. Es la dueña de la marca de importante y del filtro por hijo. Qué es una cosa de la agenda o un pendiente pertenece a sus specs.

## ADDED Requirements

### Requirement: Saludo
El panel SHALL saludar a la persona por su nombre y mostrar la fecha de hoy en español y en la zona horaria de Madrid.

#### Scenario: Saludo del día
- **GIVEN** una persona llamada José Carlos con la sesión iniciada el lunes 14 de diciembre
- **WHEN** abre `/familia`
- **THEN** ve su nombre y «Lunes, 14 de diciembre»

### Requirement: Hoy
El bloque Hoy SHALL listar las cosas de la agenda de hoy, incluidas las que tocan por repetición, y los pendientes sin hacer que vencen hoy: primero lo de todo el día y los pendientes, y después lo demás por hora.

#### Scenario: Actividad repetida hoy
- **GIVEN** natación los lunes a las 17:30 para Mario
- **WHEN** la familia abre el panel un lunes
- **THEN** natación aparece en Hoy a las 17:30

### Requirement: Esta semana
El bloque Esta semana SHALL mostrar los siete días de la semana actual, de lunes a domingo, con hoy resaltado. Cada día SHALL listar sus cosas de la agenda y los pendientes sin hacer que vencen ese día.

#### Scenario: Pendiente en su día
- **GIVEN** un pendiente sin hacer que vence el viernes de esta semana
- **WHEN** la familia abre el panel
- **THEN** el pendiente aparece en el viernes de Esta semana

### Requirement: Pendientes en el panel
El bloque Pendientes SHALL listar los pendientes sin hacer de la familia por fecha límite, con los vencidos primero, y el avance de su material cuando lo tengan. SHALL permitir marcarlos como hechos desde el propio panel.

#### Scenario: Marcar hecho desde el panel
- **GIVEN** el pendiente «Comprar disfraz de pastor» sin hacer
- **WHEN** se marca como hecho desde el panel
- **THEN** deja de aparecer en Pendientes, en Hoy y en Esta semana

### Requirement: Importantes
Cualquier cosa de la agenda y cualquier pendiente SHALL poder marcarse y desmarcarse como importante. El bloque Importantes SHALL mostrar las cosas importantes de la agenda de hoy en adelante y los pendientes importantes sin hacer, por fecha. Sin ninguna, SHALL explicar que lo que se marque como importante aparecerá ahí.

#### Scenario: Importante resuelto
- **GIVEN** un pendiente importante
- **WHEN** se marca como hecho
- **THEN** deja de aparecer en Importantes

#### Scenario: Sin importantes
- **GIVEN** una familia sin nada marcado como importante
- **WHEN** abre el panel
- **THEN** el bloque Importantes explica que lo que marque como importante saldrá ahí

### Requirement: Cada hijo, distinguible
Cada cosa del panel SHALL mostrar el nombre y el color de cada hijo al que pertenece, o «Familia» si es de todos. El color MUST NOT ser la única forma de saber de quién es.

#### Scenario: Cosa de dos hijos
- **GIVEN** un cumpleaños apuntado para Lucía y Mario
- **WHEN** aparece en el panel
- **THEN** lleva los nombres de los dos, cada uno con su color

### Requirement: Filtro por hijo
El panel SHALL permitir ver todo o solo lo de un hijo. Al elegir un hijo SHALL mostrarse lo suyo y lo de toda la familia, y ocultarse lo que es solo de sus hermanos.

#### Scenario: Solo Lucía
- **GIVEN** natación de Mario y el último día de cole de la familia, los dos esta semana
- **WHEN** se filtra por Lucía
- **THEN** se ve el último día de cole y no se ve natación

### Requirement: Familia sin hijos
Si la familia todavía no tiene hijos, el panel SHALL invitar a añadir el primero.

#### Scenario: Recién registrada
- **GIVEN** una familia recién registrada
- **WHEN** abre `/familia`
- **THEN** ve la invitación a añadir a su primer hijo
