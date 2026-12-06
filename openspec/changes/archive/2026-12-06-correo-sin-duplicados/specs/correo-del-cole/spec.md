## MODIFIED Requirements

### Requirement: Qué se envía y qué se guarda
De cada correo SHALL enviarse al servicio de IA solo su fecha, su asunto, su texto y sus adjuntos en PDF o imagen de hasta el tamaño configurado, junto con la fecha de hoy, los nombres de los hijos de la familia con sus pistas y lo ya apuntado que se describe en «Lo ya apuntado que se envía». MUST NOT enviarse ningún otro dato de la familia, tampoco el remitente ni las reglas por remitente.

#### Scenario: Adjunto que no se envía
- **GIVEN** un correo con un adjunto de hoja de cálculo
- **WHEN** se procesa
- **THEN** la hoja de cálculo no se envía al servicio de IA y el historial lo indica

### Requirement: Sin duplicados
Antes de crear una cosa, ThirdParent SHALL reconocer si la familia ya la tiene apuntada aunque el correo la cuente con otras palabras o se apuntara a mano, y en ese caso MUST NOT crear otra; el historial SHALL indicar que ya estaba apuntada. Un pendiente del correo que pertenece a una cosa que ya estaba SHALL quedar ligado a ella. Aunque el servicio de IA no la reconozca, MUST NOT crearse una cosa de la agenda ni un pendiente sin hacer si ya hay otro en la misma fecha con el mismo propósito.

#### Scenario: Recordatorio del cole
- **GIVEN** la excursión del 16 de diciembre ya creada desde un correo
- **WHEN** llega otro correo que recuerda la misma excursión
- **THEN** no se crea otra excursión y el historial indica que ya estaba apuntada

#### Scenario: Recordatorio con otras palabras
- **GIVEN** «Excursión al Planetario» apuntada el 12 de diciembre para Lucía
- **WHEN** llega un correo que recuerda la «Salida al Planetario de Madrid» de ese día y pide la autorización firmada antes del 10
- **THEN** no se crea otra excursión, el historial indica que ya estaba apuntada y el pendiente de la autorización queda ligado a la excursión que ya estaba

#### Scenario: Apuntado a mano
- **GIVEN** la reunión de padres del 15 de diciembre apuntada a mano con el título «Reunión con la tutora»
- **WHEN** llega un correo que convoca la reunión de padres de ese día
- **THEN** no se crea otra reunión y el historial indica que ya estaba apuntada

## ADDED Requirements

### Requirement: Lo ya apuntado que se envía
Con cada correo SHALL enviarse lo que la familia tiene apuntado en los 120 días siguientes a hoy: cosas de la agenda y pendientes sin hacer, vengan de un correo o se apuntaran a mano, hasta 60 cosas de la agenda y 40 pendientes, las más cercanas. De cada una SHALL enviarse solo su clase, su tipo, su fecha o fecha límite, sus horas, si se repite, su título y los nombres de sus hijos; MUST NOT enviarse sus notas, su material ni sus identificadores.

#### Scenario: Lo ya apuntado viaja con el correo
- **GIVEN** hoy es 3 de diciembre y la familia tiene apuntada a mano la excursión al Planetario de Lucía el 12 de diciembre a las 9:00, con la nota «Llevar almuerzo»
- **WHEN** se procesa un correo
- **THEN** el servicio de IA recibe que hay una cosa de la agenda de tipo cole el 12 de diciembre a las 9:00, «Excursión al Planetario», para Lucía, y no recibe la nota

### Requirement: Cambios y cancelaciones por correo
Si un correo cambia la fecha o la hora de algo ya apuntado, ThirdParent SHALL corregir esa cosa en lugar de crear otra, sin tocar su título, su tipo, sus notas, sus hijos ni su material, y el historial SHALL contar el cambio. Si lo que cambia es una cosa de la agenda que se repite, MUST NOT cambiarse sola y el correo SHALL quedar por revisar. Si un correo cancela algo ya apuntado, MUST NOT borrarse solo: el correo SHALL quedar por revisar con un aviso de la cancelación.

#### Scenario: Se aplaza la excursión
- **GIVEN** «Excursión al Planetario» apuntada el 12 de diciembre a las 9:00 con la nota «Llevar almuerzo»
- **WHEN** llega un correo que la aplaza al 15 de diciembre a las 10:00
- **THEN** la excursión pasa al 15 de diciembre a las 10:00 con su título y su nota, no se crea otra y el historial cuenta que ahora es el 15 de diciembre

#### Scenario: Cambio en una serie
- **GIVEN** la natación de Mario apuntada todos los lunes
- **WHEN** llega un correo que la cambia a los martes
- **THEN** la natación sigue igual y el correo queda por revisar

#### Scenario: Se cancela
- **GIVEN** la función de Navidad apuntada el 19 de diciembre
- **WHEN** llega un correo que la cancela
- **THEN** la función sigue apuntada y el correo queda por revisar con el aviso de que se cancela
