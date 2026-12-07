# correo-del-cole Specification

## Purpose

Fija cómo una familia conecta su buzón de Gmail, qué correos lee ThirdParent, qué se envía al servicio de IA y cómo se crean solas las cosas de la agenda y los pendientes a partir de los correos del cole. Qué es una cosa de la agenda o un pendiente pertenece a sus specs.

## Requirements

### Requirement: Disponible solo con IA configurada
La conexión del correo SHALL ofrecerse en la sección Correo de `/conectores` solo si el servidor tiene configurada la clave del servicio de IA. Sin ella, `/conectores` MUST explicar que la función no está disponible y no SHALL pedir datos del buzón.

#### Scenario: Sin clave de IA
- **GIVEN** un servidor sin la clave del servicio de IA
- **WHEN** una familia abre `/conectores`
- **THEN** ve que la función no está disponible y no hay formulario de conexión

### Requirement: Servicio de IA elegido
El servicio de IA SHALL ser OpenAI o Anthropic, según elija el servidor en su configuración; sin elección, SHALL usarse OpenAI. El contenido de los correos MUST enviarse solo al servicio elegido. Si el servicio lo permite, MUST pedirse que no guarde la conversación.

#### Scenario: OpenAI por defecto
- **GIVEN** un servidor con la clave de IA y sin servicio elegido
- **WHEN** se lee un correo nuevo
- **THEN** su contenido se envía solo a OpenAI, pidiendo que no lo guarde

#### Scenario: Anthropic elegido
- **GIVEN** un servidor configurado con Anthropic como servicio de IA
- **WHEN** se lee un correo nuevo
- **THEN** su contenido se envía solo a Anthropic

### Requirement: Conexión del buzón
La familia SHALL conectar una cuenta de Gmail con su dirección y una contraseña de aplicación de Google, y elegir una de sus etiquetas de una lista leída del propio buzón. Si Google rechaza los datos, SHALL volver al formulario con un aviso y sin guardar nada.

#### Scenario: Conectar y elegir la etiqueta
- **GIVEN** una familia sin buzón conectado
- **WHEN** conecta su Gmail con una contraseña de aplicación válida y elige la etiqueta «Colegio»
- **THEN** la conexión queda activa con la etiqueta «Colegio»

#### Scenario: Contraseña rechazada
- **WHEN** alguien conecta un Gmail con una contraseña que Google rechaza
- **THEN** no se guarda nada y vuelve al formulario con el aviso de que Google no ha aceptado los datos

### Requirement: Aviso antes de conectar
Antes de conectar, `/conectores` MUST explicar que la contraseña de aplicación permite leer el buzón entero, que ThirdParent solo leerá la etiqueta elegida y que el contenido de esos correos se envía al servicio de IA.

#### Scenario: Qué se va a leer
- **WHEN** una familia abre `/conectores` sin buzón conectado
- **THEN** ve, antes del formulario, qué permite la contraseña, qué se lee y qué se envía al servicio de IA

### Requirement: Contraseña protegida
La contraseña de aplicación MUST guardarse cifrada, MUST NOT mostrarse de nuevo en ninguna página y MUST NOT registrarse en los logs.

#### Scenario: Contraseña oculta
- **GIVEN** un buzón conectado
- **WHEN** la familia abre `/conectores`
- **THEN** ve la dirección y la etiqueta, pero no la contraseña

### Requirement: Solo la etiqueta elegida
ThirdParent MUST leer únicamente los correos de la etiqueta elegida, en modo lectura, sin marcarlos como leídos, moverlos, etiquetarlos ni borrarlos. La familia SHALL poder cambiar la etiqueta, y a partir de ese momento SHALL leerse solo la nueva.

#### Scenario: Correo de otra etiqueta
- **GIVEN** un buzón conectado con la etiqueta «Colegio»
- **WHEN** llega un correo sin esa etiqueta
- **THEN** ThirdParent no lo lee ni crea nada a partir de él

### Requirement: Desconexión
La familia SHALL poder desconectar el buzón cuando quiera. Al desconectarlo, la contraseña MUST borrarse y no SHALL leerse ningún correo más. Lo ya creado a partir de correos SHALL quedarse.

#### Scenario: Desconectar
- **GIVEN** un buzón conectado del que se crearon tres cosas
- **WHEN** la familia lo desconecta
- **THEN** la contraseña se borra, no se lee ningún correo más y las tres cosas siguen en su agenda

### Requirement: Conexión caída
Si Google deja de aceptar la contraseña, la conexión SHALL marcarse como caída, MUST dejar de intentarse hasta que la familia vuelva a conectar y `/conectores` SHALL explicar cómo arreglarlo.

#### Scenario: Contraseña revocada
- **GIVEN** un buzón conectado
- **WHEN** la familia revoca la contraseña de aplicación en Google y llega la siguiente lectura
- **THEN** la conexión aparece como caída y no se vuelve a intentar hasta que se conecte de nuevo

### Requirement: Lectura de correos
ThirdParent SHALL leer los correos nuevos de la etiqueta cada intervalo configurado y también cuando la familia lo pide desde `/conectores`. Cada correo MUST procesarse una sola vez, aunque se lea de nuevo la etiqueta o se pida otra lectura.

#### Scenario: Correo nuevo
- **GIVEN** un buzón conectado con la etiqueta «Colegio»
- **WHEN** llega a «Colegio» un correo nuevo y se hace la siguiente lectura
- **THEN** el correo se procesa y aparece en el historial de `/conectores`

#### Scenario: Correo ya leído
- **GIVEN** un correo ya procesado
- **WHEN** la familia pide leer el correo otra vez
- **THEN** no se vuelve a procesar ni se crea nada nuevo

### Requirement: Primera lectura limitada
Al conectar o cambiar de etiqueta, ThirdParent SHALL leer solo los correos de la etiqueta de la última semana, y como mucho los 25 más recientes. Los buzones que el servidor configure como VIP SHALL leer los de los últimos 30 días, hasta 200. Después SHALL leerse solo lo que llegue.

#### Scenario: Primera lectura
- **GIVEN** una etiqueta con 40 correos de la última semana y otros más antiguos
- **WHEN** la familia la elige
- **THEN** se leen solo los 25 más recientes de la última semana

#### Scenario: Primera lectura de un buzón VIP
- **GIVEN** un buzón configurado como VIP en el servidor
- **WHEN** la familia elige la etiqueta
- **THEN** se leen los correos de los últimos 30 días, hasta 200

### Requirement: Lectura en curso
Mientras se leen los correos de la familia, `/conectores` SHALL indicarlo y avisar cuando la lectura termine, con un enlace para ver el resultado. La página MUST NOT recargarse sola.

#### Scenario: Leyendo
- **GIVEN** una lectura en curso
- **WHEN** la familia abre `/conectores`
- **THEN** ve que se está leyendo y la página no se recarga sola

#### Scenario: Termina la lectura con la página abierta
- **GIVEN** la familia en `/conectores` durante una lectura
- **WHEN** la lectura termina
- **THEN** la página avisa de que ha terminado, con un enlace para ver lo apuntado, sin recargarse

### Requirement: Qué se envía y qué se guarda
De cada correo SHALL enviarse al servicio de IA solo su fecha, su asunto, su texto y sus adjuntos en PDF o imagen de hasta el tamaño configurado, junto con la fecha de hoy, los nombres de los hijos de la familia con sus pistas y lo ya apuntado que se describe en «Lo ya apuntado que se envía». MUST NOT enviarse ningún otro dato de la familia, tampoco el remitente ni las reglas por remitente.

#### Scenario: Adjunto que no se envía
- **GIVEN** un correo con un adjunto de hoja de cálculo
- **WHEN** se procesa
- **THEN** la hoja de cálculo no se envía al servicio de IA y el historial lo indica

### Requirement: Lo que queda de un correo
De cada correo SHALL guardarse solo su asunto, su fecha, su identificador, la dirección de su remitente y, mientras está por revisar, lo que la IA sacó de él y no se pudo apuntar; nunca el cuerpo ni los adjuntos, y su contenido MUST NOT registrarse en los logs.

#### Scenario: Lo que queda de un correo
- **WHEN** se procesa un correo de profe.mario@cole.es
- **THEN** su historial guarda el asunto, la fecha y el remitente, y no el texto del correo

### Requirement: Archivos enlazados
Los archivos que un correo enlaza desde los dominios que permite el servidor (plataformas de los colegios, como Alexia) SHALL descargarse por HTTPS y tratarse como adjuntos. Un enlace a otro dominio MUST NOT abrirse, tampoco al seguir una redirección. Un archivo enlazado que no se puede descargar SHALL dejar el correo por revisar.

#### Scenario: Circular enlazada desde Alexia
- **GIVEN** un correo de Alexia cuya circular en PDF viene como enlace a alexiaedu.com y no como adjunto
- **WHEN** se procesa
- **THEN** la circular se descarga y se envía al servicio de IA como un adjunto más

#### Scenario: Enlace a otro dominio
- **GIVEN** un correo con un enlace a un PDF de un dominio no permitido
- **WHEN** se procesa
- **THEN** el enlace no se abre

### Requirement: Creación automática
A partir de cada correo, ThirdParent SHALL crear sin revisión previa las cosas de la agenda y los pendientes que se deducen de él, con las mismas reglas y límites que si se apuntaran a mano. Un pendiente que pertenece a una cosa del mismo correo SHALL quedar ligado a ella. Un correo sin nada que apuntar SHALL quedar en el historial como «sin nada que apuntar».

#### Scenario: Circular de la excursión
- **GIVEN** un correo del 3 de diciembre que anuncia la excursión de Lucía el 16 de diciembre y pide la autorización firmada antes del 12 y 5 euros
- **WHEN** se procesa
- **THEN** se crean la excursión el 16 de diciembre en la agenda, de tipo cole y para Lucía, y los pendientes «Firmar la autorización» con fecha límite el 12 y un pago, los dos para Lucía y ligados a la excursión

#### Scenario: Correo informativo
- **WHEN** se procesa un correo del cole sin fechas ni tareas
- **THEN** no se crea nada y el historial lo marca como «sin nada que apuntar»

### Requirement: Solo de hoy en adelante
Desde un correo SHALL crearse solo lo que es de hoy en adelante. Una cosa de la agenda o un pendiente con fecha pasada MUST NOT crearse ni dejar el correo por revisar, y el historial SHALL indicar que ya había pasado.

#### Scenario: Cosa pasada
- **GIVEN** hoy es 10 de diciembre
- **WHEN** se procesa un correo que anuncia una función el 4 de diciembre y una reunión el 15
- **THEN** solo se crea la reunión, y el historial indica que la función ya había pasado

### Requirement: Para quién y cuándo
Las cosas creadas desde un correo SHALL ser del hijo o hijos que el correo nombra o de los que se deduce que trata, también por sus pistas. Si no se deduce ninguno, SHALL ser de toda la familia. Una regla por remitente SHALL mandar sobre todo lo anterior. Las fechas relativas SHALL interpretarse desde la fecha del correo en la zona horaria de Madrid.

#### Scenario: Sin hijo nombrado
- **WHEN** se procesa un correo que avisa de que el 22 de diciembre no hay clase, sin nombrar a nadie
- **THEN** se crea «No hay clase» el 22 de diciembre para toda la familia

#### Scenario: Fecha relativa
- **GIVEN** un correo del lunes 14 de diciembre que dice «el jueves que viene»
- **WHEN** se procesa
- **THEN** la fecha de lo creado es el jueves 17 de diciembre

### Requirement: Pistas que comparten varios hijos
Si una pista que aparece en el correo es de varios hijos, lo creado SHALL ser de todos ellos, salvo que el curso, la clase o el tutor que nombra el correo dejen solo a uno.

#### Scenario: Por el curso
- **GIVEN** Lucía con el curso «3º B de Primaria» y Mario con «5º A de Primaria»
- **WHEN** se procesa un correo de «Las tutoras de 5º» sobre la excursión del 16 de diciembre, sin nombrar a nadie
- **THEN** la excursión se crea para Mario

### Requirement: Origen visible
Lo creado desde un correo SHALL indicar que viene de un correo, con su asunto y un enlace para abrirlo en Gmail. SHALL poder editarse y borrarse como cualquier otra cosa, y lo que la familia cambie MUST NOT sobrescribirse al leer el correo otra vez.

#### Scenario: Corregir lo creado
- **GIVEN** una excursión creada desde un correo con la hora mal
- **WHEN** la familia corrige la hora
- **THEN** la excursión guarda la hora corregida y sigue indicando de qué correo viene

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

### Requirement: Correos por revisar
Un correo SHALL quedar por revisar cuando no se puede apuntar con seguridad: falta una fecha que no se puede deducir, un adjunto no se puede leer o el servicio de IA falla en las lecturas reintentadas que se configuren. `/conectores` SHALL listar los correos por revisar con el motivo y el enlace al correo, y la familia SHALL poder reintentarlo o darlo por revisado. Lo que sí se pudo apuntar del mismo correo SHALL crearse igualmente.

#### Scenario: Sin fecha
- **WHEN** se procesa un correo que pide llevar un disfraz «para la función», sin fecha en el texto ni en los adjuntos
- **THEN** no se crea el pendiente y el correo queda por revisar con el motivo de que falta la fecha

#### Scenario: Dar por revisado
- **GIVEN** un correo por revisar
- **WHEN** la familia lo da por revisado
- **THEN** deja de estar por revisar y no se crea nada a partir de él

### Requirement: Apuntar desde la revisión
Desde cada correo por revisar, la familia SHALL poder abrir el formulario de la agenda o de pendientes relleno con lo que la IA sacó y no se pudo apuntar (título, tipo, fecha, horas, hijos, notas, material), o con el asunto como título para apuntar otra cosa. El enlace MUST NOT llevar en la dirección más datos que el correo y la posición de la sugerencia.

#### Scenario: Apuntar otra cosa del correo
- **GIVEN** un correo por revisar
- **WHEN** la familia elige apuntar otra cosa en la agenda
- **THEN** el formulario sale con el asunto del correo como título y lo que guarde queda ligado al correo

### Requirement: Lo apuntado desde la revisión
Lo que la familia apunta desde la revisión SHALL quedar ligado al correo, sumarse a lo creado en el historial y dejar de ofrecerse. El correo SHALL seguir por revisar hasta que la familia lo dé por revisado, y al darlo por revisado SHALL olvidarse lo que quedaba por ofrecer.

#### Scenario: Apuntar lo que faltaba
- **GIVEN** un correo por revisar del que la IA sacó el pendiente «Disfraz de pastor» para Mario, sin fecha límite
- **WHEN** la familia pulsa apuntarlo, pone la fecha y lo guarda
- **THEN** se crea el pendiente con el título, el tipo y el hijo que sacó la IA, ligado al correo, y vuelve a `/conectores`, donde ya no se ofrece

### Requirement: Reglas por remitente
La familia SHALL poder decir de quién son los correos de un remitente (uno o varios hijos, o toda la familia) desde cualquier correo de su historial en `/conectores`, y esa regla SHALL recordarse en las siguientes lecturas: todo lo que se cree o se sugiera desde un correo de ese remitente SHALL ser de quien diga la regla, sin preguntar a la IA para quién es. Una regla nueva MUST NOT cambiar lo ya creado.

#### Scenario: Correos de la profesora de Mario
- **GIVEN** la familia recuerda que los correos de profe.mario@cole.es son de Mario
- **WHEN** llega de ese remitente un correo de religión que no nombra a nadie
- **THEN** lo que se crea desde él es de Mario

### Requirement: Reglas en los ajustes
Las reglas SHALL ser de la familia, una por remitente, y SHALL verse y borrarse en `/familia/ajustes`. Guardar otra regla para el mismo remitente SHALL sustituir la anterior. Una regla cuyos hijos se han dado de baja todos SHALL dejar de aplicarse.

#### Scenario: Borrar una regla
- **GIVEN** la regla de profe.mario@cole.es
- **WHEN** la familia la borra en sus ajustes
- **THEN** los siguientes correos de ese remitente vuelven a asignarse como los demás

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

### Requirement: Revisión en lista
En `/conectores` los correos por revisar SHALL salir en una lista compacta: una fila por correo con el asunto, la fecha, el primer motivo, cuántas cosas quedan por apuntar y el botón «Dar por revisado». Al pulsar la fila, el correo entero SHALL abrirse en una ventana, o en su propia página sin JavaScript. Los textos largos MUST NOT salirse de la fila ni de la ventana.

#### Scenario: Correos por revisar en una lista
- **GIVEN** un correo por revisar «Función de Navidad» al que le falta la fecha de «Disfraz de pastor»
- **WHEN** la familia abre `/conectores`
- **THEN** ve una fila con el asunto, el motivo y «1 por apuntar», y puede darlo por revisado desde la propia fila

#### Scenario: Ver un correo por revisar
- **GIVEN** ese mismo correo
- **WHEN** la familia pulsa en la fila
- **THEN** se abre una ventana con los motivos, el remitente, «Ver en Gmail», «Revisar y apuntar» para «Disfraz de pastor», volver a leer y «Dar por revisado», que cierra la ventana y actualiza la lista

### Requirement: Historial plegado
En `/conectores` los últimos correos leídos SHALL salir plegados y abrirse solo al pulsar «Últimos correos leídos». Abiertos SHALL verse como la lista de por revisar: una fila por correo con el asunto, la fecha, el remitente, cómo quedó y cuántas cosas se apuntaron. Al pulsar la fila, el correo SHALL abrirse en la ventana con lo apuntado y las notas, sin acciones de revisión, o en su propia página sin JavaScript.

#### Scenario: Historial plegado
- **GIVEN** una familia con el correo «Excursión a la granja» leído y apuntado
- **WHEN** abre `/conectores`
- **THEN** el historial sale plegado y, al desplegarlo, ve la fila del correo con «Apuntado · 1 cosa»

#### Scenario: Ver un correo leído
- **GIVEN** ese mismo correo
- **WHEN** la familia pulsa su fila
- **THEN** se abre una ventana con lo que se apuntó, las notas y «De quién son sus correos», sin «Dar por revisado» ni «Revisar y apuntar»
