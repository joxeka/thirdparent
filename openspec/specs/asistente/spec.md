# asistente Specification

## Purpose

Fija cómo la familia apunta una cita o algo que preparar hablando o escribiendo en el inicio: qué se pregunta, qué se envía al servicio de IA, qué se guarda y cómo se revisa antes de apuntar. Los formularios a mano pertenecen a las specs de agenda y pendientes.

## Requirements

### Requirement: Disponible con IA configurada
El inicio de la familia SHALL ofrecer «Apuntar hablando» solo si el servidor tiene configurada la clave del servicio de IA. Sin ella, MUST NOT verse el botón y las direcciones del asistente MUST NOT atender peticiones.

#### Scenario: Sin clave de IA
- **GIVEN** un servidor sin la clave del servicio de IA
- **WHEN** la familia abre el inicio
- **THEN** no ve el botón «Apuntar hablando»

### Requirement: Hablar o escribir
El asistente SHALL abrirse en una ventana sobre el inicio con un botón de micrófono y una caja de texto siempre disponible. La voz SHALL reconocerse en el navegador, en español de España, pidiendo que se reconozca en el propio dispositivo cuando el navegador lo admita; si el navegador no reconoce la voz o no tiene permiso para el micrófono, SHALL explicar que se puede escribir. La aplicación MUST NOT recibir ni guardar audio: solo el texto reconocido o escrito.

#### Scenario: Navegador sin voz
- **GIVEN** un navegador que no reconoce la voz
- **WHEN** la familia pulsa el micrófono
- **THEN** ve que puede escribirlo y la caja de texto recibe el foco

### Requirement: Qué se envía
De cada frase libre SHALL enviarse al servicio de IA elegido solo la frase, lo que el asistente lleva entendido, la pregunta que estaba haciendo, la fecha de hoy y los nombres de los hijos de la familia con sus pistas. MUST NOT enviarse ningún otro dato de la familia. Las respuestas elegidas con un botón MUST NOT enviarse al servicio de IA.

#### Scenario: Respuesta con botón
- **GIVEN** el asistente pregunta para quién es y ofrece «Lucía», «Pablo», «Los dos» y «Toda la familia»
- **WHEN** la familia pulsa «Lucía»
- **THEN** queda para Lucía sin consultar al servicio de IA

### Requirement: Qué se guarda
Lo entendido SHALL guardarse solo en la sesión de quien habla hasta que se apunte, se descarte o se cierre la sesión. Ni la frase ni la respuesta del servicio de IA MUST registrarse en los logs.

#### Scenario: Cerrar sin apuntar
- **GIVEN** el asistente lleva entendida la tutoría de Lucía
- **WHEN** la familia cierra la sesión
- **THEN** no queda nada de la tutoría guardado

### Requirement: Preguntar lo que falta
Tras cada frase, el asistente SHALL hacer como mucho una pregunta, con respuestas rápidas en botones, en este orden: el día, si falta o ya ha pasado; para quién, si la familia tiene dos o más hijos y la frase no lo dice; la hora, solo en una cosa de la agenda y una sola vez, con la opción de todo el día; y si hay que preparar algo, solo en una cosa de la agenda y una sola vez, con la opción de que no.

#### Scenario: Tutoría completa
- **GIVEN** hoy es sábado 5 de diciembre y la familia tiene a Lucía y a Pablo
- **WHEN** la familia dice «apunta la tutoría de Lucía el jueves a las 5»
- **THEN** el asistente solo pregunta si hay que preparar o llevar algo para la tutoría

#### Scenario: Falta para quién
- **GIVEN** la familia tiene a Lucía y a Pablo
- **WHEN** dice «el viernes hay que llevar 3 euros para la excursión»
- **THEN** el asistente pregunta para quién es, con Lucía, Pablo, Los dos y Toda la familia

#### Scenario: Falta el día
- **WHEN** la familia dice «cita con el pediatra para Pablo»
- **THEN** el asistente pregunta qué día es la cita

### Requirement: Lo que no se pregunta
El tipo y el título MUST deducirse sin preguntar. Con un solo hijo, lo que no diga para quién SHALL ser de ese hijo; sin hijos, de toda la familia.

#### Scenario: Un solo hijo
- **GIVEN** la familia solo tiene a Lucía
- **WHEN** dice «cumpleaños de Marta el sábado 12»
- **THEN** el asistente no pregunta para quién y lo entendido es para Lucía, de tipo cumpleaños

### Requirement: Días y horas
Las fechas relativas SHALL contarse desde hoy en la hora de Madrid. Una hora de 1 a 7 sin indicar mañana, tarde o noche SHALL entenderse de la tarde. El asistente MUST NOT inventar una fecha: si no se dice o no se entiende, SHALL preguntarla, y si la entendida ya ha pasado, SHALL avisarlo y preguntarla de nuevo.

#### Scenario: A las 5
- **GIVEN** hoy es sábado 5 de diciembre
- **WHEN** la familia dice «la tutoría de Lucía el jueves a las 5»
- **THEN** lo entendido es el jueves 10 de diciembre a las 17:00

### Requirement: Lo que hay que preparar para una cita
Si la familia dice que hay que preparar algo para una cita, el asistente SHALL apuntarlo como algo que preparar ligado a esa cita, para los mismos hijos y con fecha límite el día de la cita salvo que diga otra anterior. Si dice que sí sin decir qué, SHALL preguntar una vez qué hay que preparar. Lo que se dice desde el principio como algo que preparar, sin cita, SHALL apuntarse sin ligar.

#### Scenario: Cuaderno firmado
- **GIVEN** el asistente pregunta si hay que preparar algo para la tutoría del jueves 10 de diciembre de Lucía
- **WHEN** la familia dice «sí, llevar el cuaderno de lecturas firmado»
- **THEN** la revisión enseña la tutoría y, ligado a ella, «Llevar el cuaderno de lecturas firmado» para Lucía antes del jueves 10 de diciembre

### Requirement: Revisión antes de apuntar
Cuando no falte nada, el asistente SHALL enseñar lo que va a apuntar, con el mismo aspecto que en la agenda: qué es, el tipo, cuándo y para quién, y lo que hay que preparar si lo hay. Nada MUST guardarse hasta que la familia pulse «Apuntar». Desde la revisión SHALL poder cambiar el día, la hora, para quién y lo que hay que preparar, decir una corrección con otra frase, abrir el formulario de siempre relleno con lo entendido, o descartarlo.

#### Scenario: Descartar
- **GIVEN** la revisión de la tutoría de Lucía
- **WHEN** la familia pulsa «Descartar»
- **THEN** no se apunta nada y el asistente pregunta qué quiere apuntar

#### Scenario: Cambiar el día
- **GIVEN** la revisión de la tutoría del jueves 10 de diciembre
- **WHEN** la familia pulsa «Cambiar» en el día
- **THEN** el asistente vuelve a preguntar qué día es

### Requirement: Apuntado
Al pulsar «Apuntar», SHALL guardarse con las mismas reglas que los formularios y, si lleva algo que preparar, ambas cosas a la vez o ninguna. El asistente SHALL confirmar lo apuntado con un enlace a sus días en la agenda y ofrecer apuntar otra cosa. Si algo no cumple las reglas, MUST NOT guardarse nada y SHALL ofrecer el formulario.

#### Scenario: Tutoría apuntada
- **GIVEN** la revisión de la tutoría de Lucía con el cuaderno firmado ligado
- **WHEN** la familia pulsa «Apuntar»
- **THEN** la tutoría queda en la agenda y el cuaderno en lo que hay que preparar, ligado a ella, y el asistente confirma «Apuntado»

### Requirement: Cuando no se entiende
Si el servicio de IA no responde o no entiende la frase, el asistente SHALL decirlo, conservar lo que ya llevaba entendido y ofrecer abrir el formulario con la frase como título. Si la frase pide algo que se repite cada semana, SHALL explicar que eso se apunta en el formulario y ofrecerlo.

#### Scenario: Servicio caído
- **GIVEN** el servicio de IA no responde
- **WHEN** la familia dice una frase
- **THEN** el asistente avisa de que no ha podido entenderla y ofrece el formulario con la frase como título
