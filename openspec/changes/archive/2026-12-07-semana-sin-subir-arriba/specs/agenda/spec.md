## MODIFIED Requirements

### Requirement: Agenda de la semana
Debajo de lo que hay que preparar, el inicio SHALL enseñar la agenda como un calendario de lunes a domingo con la semana de hoy, el día de hoy marcado. Cada día SHALL tener sus cosas (primero lo de todo el día y después por hora, incluidas las repetidas), cada una con su hora, su título con enlace, de quién es y sus pendientes sin hacer. La familia SHALL poder pasar a la semana anterior, a la siguiente y a la de hoy sin que la página vuelva al principio.

#### Scenario: Calendario de la semana
- **GIVEN** hoy es lunes 14 de diciembre, Lucía tiene pediatra hoy a las 17:00 y la actuación de Navidad el viernes 18, con el disfraz de pastor ligado
- **WHEN** la familia abre el inicio
- **THEN** ve el calendario del 14 al 20 de diciembre, con el pediatra el lunes a las 17:00 y la actuación el viernes con «1 cosa que preparar» y el disfraz

#### Scenario: Otra semana
- **GIVEN** hoy es lunes 14 de diciembre
- **WHEN** la familia pasa a la semana siguiente
- **THEN** ve el calendario del 21 al 27 de diciembre, con un enlace para volver a esta semana
- **AND** la página sigue en el calendario, sin volver al principio
