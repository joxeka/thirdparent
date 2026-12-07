## MODIFIED Requirements

### Requirement: Disponible solo con IA configurada
La conexión del correo SHALL ofrecerse en la sección Correo de `/conectores` solo si el servidor tiene configurada la clave del servicio de IA. Sin ella, `/conectores` MUST explicar que la función no está disponible y no SHALL pedir datos del buzón.

#### Scenario: Sin clave de IA
- **GIVEN** un servidor sin la clave del servicio de IA
- **WHEN** una familia abre `/conectores`
- **THEN** ve que la función no está disponible y no hay formulario de conexión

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

### Requirement: Correos por revisar
Un correo SHALL quedar por revisar cuando no se puede apuntar con seguridad: falta una fecha que no se puede deducir, un adjunto no se puede leer o el servicio de IA falla en las lecturas reintentadas que se configuren. `/conectores` SHALL listar los correos por revisar con el motivo y el enlace al correo, y la familia SHALL poder reintentarlo o darlo por revisado. Lo que sí se pudo apuntar del mismo correo SHALL crearse igualmente.

#### Scenario: Sin fecha
- **WHEN** se procesa un correo que pide llevar un disfraz «para la función», sin fecha en el texto ni en los adjuntos
- **THEN** no se crea el pendiente y el correo queda por revisar con el motivo de que falta la fecha

#### Scenario: Dar por revisado
- **GIVEN** un correo por revisar
- **WHEN** la familia lo da por revisado
- **THEN** deja de estar por revisar y no se crea nada a partir de él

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
