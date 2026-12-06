## MODIFIED Requirements

### Requirement: Lo que hay que preparar, en la cita
El detalle de una cosa de la agenda que no se repite SHALL enseñar sus pendientes ligados (primero los sin hacer, por fecha límite, y después los hechos), cada uno con su aviso de plazo, de quién es y su casilla de hecho, y SHALL ofrecer añadir algo que preparar para ella. Marcar hecho, añadir o cambiar algo que preparar desde ahí SHALL volver al detalle de la cita. En una cosa que se repite SHALL explicar que no puede tener cosas que preparar ligadas.

#### Scenario: Autorización de la excursión
- **GIVEN** la «Excursión al Museo de Ciencias» con «Firmar la autorización» y «Pagar la excursión» ligados
- **WHEN** la familia abre el detalle de la excursión
- **THEN** ve los dos pendientes y un enlace para añadir algo que preparar ligado a la excursión

#### Scenario: Cita sin nada que preparar
- **GIVEN** una cita sin pendientes ligados
- **WHEN** la familia abre su detalle
- **THEN** ve que todavía no hay nada que preparar y el enlace para añadirlo

#### Scenario: Añadir desde la cita
- **GIVEN** la familia está en el detalle de la «Excursión al Museo de Ciencias»
- **WHEN** añade «Llevar almuerzo» desde ahí y lo guarda
- **THEN** vuelve al detalle de la excursión, donde ya sale «Llevar almuerzo»
