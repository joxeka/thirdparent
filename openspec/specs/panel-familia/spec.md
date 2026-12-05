# panel-familia Specification

## Purpose

Fija qué muestra la home de la familia en `/familia`: lo de hoy, lo de la semana, los pendientes y lo importante, distinguiendo a cada hijo. Es la dueña de la marca de importante y del filtro por hijo. Qué es una cosa de la agenda o un pendiente pertenece a sus specs.

## Requirements

### Requirement: Saludo
El panel SHALL saludar a la persona por su nombre y mostrar la fecha de hoy en español y en la zona horaria de Madrid.

#### Scenario: Saludo del día
- **GIVEN** una persona llamada José Carlos con la sesión iniciada el lunes 14 de diciembre
- **WHEN** abre `/familia`
- **THEN** ve su nombre y «Lunes, 14 de diciembre»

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

### Requirement: Cada hijo, distinguible
Cada cosa del panel SHALL mostrar el nombre y el color de cada hijo al que pertenece, o «Familia» si es de todos. El color MUST NOT ser la única forma de saber de quién es.

#### Scenario: Cosa de dos hijos
- **GIVEN** un cumpleaños apuntado para Lucía y Mario
- **WHEN** aparece en el panel
- **THEN** lleva los nombres de los dos, cada uno con su color

### Requirement: Filtro por hijo
El inicio SHALL permitir ver todo o solo lo de un hijo, en los días y en Importante. Al elegir un hijo SHALL mostrarse lo suyo y lo de toda la familia, y ocultarse lo que es solo de sus hermanos.

#### Scenario: Solo Lucía
- **GIVEN** natación de Mario y el último día de cole de la familia, los dos importantes y esta semana
- **WHEN** se filtra por Lucía
- **THEN** se ve el último día de cole y no se ve natación

### Requirement: Familia sin hijos
Si la familia todavía no tiene hijos, el panel SHALL invitar a añadir el primero.

#### Scenario: Recién registrada
- **GIVEN** una familia recién registrada
- **WHEN** abre `/familia`
- **THEN** ve la invitación a añadir a su primer hijo

### Requirement: Avisos del correo
Si la familia tiene correos por revisar o su conexión de correo está caída, el panel SHALL avisarlo arriba con un enlace a `/correo`. Sin nada de eso, MUST NOT mostrar ningún aviso del correo.

#### Scenario: Correos por revisar
- **GIVEN** una familia con dos correos por revisar
- **WHEN** abre el panel
- **THEN** ve un aviso de dos correos por revisar con el enlace a `/correo`

#### Scenario: Conexión caída
- **GIVEN** una familia cuya conexión de correo está caída
- **WHEN** abre el panel
- **THEN** ve un aviso de que el correo ha dejado de leerse, con el enlace a `/correo`

### Requirement: Sin semana ni lista aparte
El inicio MUST NOT repetir en bloques aparte lo que ya enseñan sus días: ni la semana de lunes a domingo, ni la lista de pendientes, ni las fichas de los hijos, que se ven desde Hijos en el menú.

#### Scenario: Sin semana ni lista aparte
- **GIVEN** una familia con hijos, cosas en la agenda y pendientes
- **WHEN** abre el inicio
- **THEN** ve el saludo, lo importante y los días de la agenda, sin bloques Esta semana, Pendientes ni Tus hijos
