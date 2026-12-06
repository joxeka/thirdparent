## ADDED Requirements

### Requirement: Lo que corre prisa
Cuando la agenda del inicio empieza hoy, SHALL salir encima de todo, antes de Importante, un bloque con los pendientes sin hacer vencidos o cuya fecha límite es hoy o cae en los dos días siguientes, ordenados por fecha límite (primero lo que vence antes). Cada uno SHALL decir en palabras cuánto queda, su cita si está ligado, de quién es y SHALL poder marcarse hecho desde ahí. El filtro por hijo SHALL aplicarse también a este bloque. Sin ninguno, el bloque MUST NOT salir.

#### Scenario: Lo urgente, primero
- **GIVEN** hoy es lunes 14 de diciembre; el libro de la biblioteca venció el 12; pagar la excursión vence el 15, ligado a la «Excursión al Museo de Ciencias» del viernes 18; firmar la autorización vence el 16; y la inscripción en el campamento vence el 18
- **WHEN** la familia abre el inicio
- **THEN** ve arriba, en este orden, el libro con «Vencido hace 2 días», el pago con «Vence mañana» y la excursión del viernes 18 de diciembre, y la autorización con «Vence en 2 días»; la inscripción no sale en el bloque

#### Scenario: Nada corre prisa
- **GIVEN** ningún pendiente sin hacer vence antes de tres días
- **WHEN** la familia abre el inicio
- **THEN** no sale el bloque de lo que corre prisa

### Requirement: Cada nota, con su cita y su plazo
En la agenda, un pendiente ligado SHALL enseñar el título y la fecha de su cosa de la agenda, con un enlace a ella. Un pendiente vencido o cuya fecha límite cae en los dos días siguientes SHALL decir en la nota cuánto queda, con texto y no solo con color.

#### Scenario: Aviso de plazo en la nota
- **GIVEN** hoy es lunes 14 de diciembre y pagar la excursión, ligado a la «Excursión al Museo de Ciencias» del viernes 18, vence el martes 15
- **WHEN** la familia abre el inicio
- **THEN** la nota del pago dice «Vence mañana» y «Para: Excursión al Museo de Ciencias», «viernes 18 de diciembre», con un enlace a la excursión

## MODIFIED Requirements

### Requirement: Lo que pasa y lo que hay que preparar
La agenda, el inicio de la familia en `/familia`, SHALL enseñar, día a día, dos carriles: lo que pasa (las cosas de la agenda, primero lo de todo el día y después por hora) y lo que hay que preparar (los pendientes sin hacer, en el día de su fecha límite). Lo que pasa SHALL verse como tarjeta con su hora y lo que hay que preparar como nota punteada con casilla de hecho. Una cosa de la agenda SHALL enseñar sus pendientes sin hacer, con su fecha límite, y avisar si alguno está vencido.

#### Scenario: Lo que pasa y lo que hay que preparar
- **GIVEN** hoy es lunes 14 de diciembre, Lucía tiene pediatra hoy a las 17:00 y la actuación de Navidad el viernes 18, y el disfraz de pastor ligado a la actuación vence el jueves 17
- **WHEN** la familia abre el inicio
- **THEN** ve el pediatra en Hoy, en el carril de lo que pasa; el disfraz el jueves en el carril de lo que hay que preparar, con «Para: Actuación de Navidad» y «viernes 18 de diciembre»; y la actuación el viernes con «Para preparar» y el disfraz, antes del jueves 17
