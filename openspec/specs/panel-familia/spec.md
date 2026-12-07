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

### Requirement: Cada hijo, distinguible
Cada cosa del panel SHALL mostrar el nombre y el color de cada hijo al que pertenece, o «Familia» si es de todos. El color MUST NOT ser la única forma de saber de quién es. Una cita de dos o más hijos SHALL llevar el borde en rayas diagonales anchas con el color de cada hijo, por orden, en el calendario de la semana y en la ventana de detalle; una cita de un solo hijo lleva el borde liso de su color.

#### Scenario: Cosa de dos hijos
- **GIVEN** un cumpleaños apuntado para Lucía y Mario
- **WHEN** aparece en el panel
- **THEN** lleva los nombres de los dos, cada uno con su color

#### Scenario: Cita de varios hijos
- **GIVEN** un cumpleaños apuntado para Lucía, coral, y Mario, azul, y la natación de Mario
- **WHEN** aparecen en el calendario de la semana o se abre el cumpleaños en la ventana de detalle
- **THEN** el cumpleaños lleva el borde en rayas coral y azul
- **AND** la natación lleva el borde liso azul

### Requirement: Filtro por hijo
El inicio SHALL permitir ver todo o solo lo de un hijo, en lo que hay que preparar, en la agenda de la semana y en Importante. Al elegir un hijo SHALL mostrarse lo suyo y lo de toda la familia, y ocultarse lo que es solo de sus hermanos.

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
Si la familia tiene correos por revisar o su conexión de correo está caída, el panel SHALL avisarlo arriba con un enlace a `/conectores`. Sin nada de eso, MUST NOT mostrar ningún aviso del correo.

#### Scenario: Correos por revisar
- **GIVEN** una familia con dos correos por revisar
- **WHEN** abre el panel
- **THEN** ve un aviso de dos correos por revisar con el enlace a `/conectores`

#### Scenario: Conexión caída
- **GIVEN** una familia cuya conexión de correo está caída
- **WHEN** abre el panel
- **THEN** ve un aviso de que el correo ha dejado de leerse, con el enlace a `/conectores`

### Requirement: Sin fichas de los hijos
El inicio MUST NOT repetir las fichas de los hijos, que se ven desde Hijos en el menú.

#### Scenario: Sin fichas de los hijos
- **GIVEN** una familia con hijos, cosas en la agenda y pendientes
- **WHEN** abre el inicio
- **THEN** ve el saludo, lo que hay que preparar, lo importante y la agenda de la semana, sin un bloque Tus hijos

### Requirement: Importante desde el formulario
Los formularios de la agenda y de los pendientes SHALL permitir marcar o desmarcar «Importante» al apuntar y al editar, con el mismo efecto que la marca desde la agenda.

#### Scenario: Importante desde el formulario
- **WHEN** la familia apunta a mano una cita marcando «Importante»
- **THEN** la cita aparece en el bloque Importante
