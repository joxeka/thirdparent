# Tasks

Petición, literal: «que lea los adjuntos y cree las cosas automaticamente en la aplicación», «No hay revisión! que cree las cosas automaticamente […] a no ser que haya algo que no sea capaz de hacer bien» y «empezamos con IMAP […] lo que sea mas rápido».

## 1. Base

- [x] 1.1 Pedir autorización para añadir `spring-boot-starter-mail` y, si se acepta, GreenMail solo para pruebas; añadirlas en el bloque `ext` de `build.gradle`; `./gradlew classes testClasses` compila
- [x] 1.2 Migración `V3__correo.sql` (D7); la app arranca con `ddl-auto: validate` y `ReglasConfiguracionTest` pasa
- [x] 1.3 `CorreoAjustes` con valores por defecto, las variables `IA_API_KEY` y `CORREO_CLAVE_CIFRADO` en `.env.example` (sin valores) y la función desactivada si faltan; prueba de «Sin clave de IA»

## 2. Conexión del buzón

- [x] 2.1 `FuenteCorreo` e `ImapGmailFuente` en solo lectura: listar etiquetas, leer correos nuevos por UID y obtener el enlace de Gmail; prueba con GreenMail de «Correo de otra etiqueta» y de que no cambian las marcas
- [x] 2.2 Conexión cifrada (D3), alta, cambio de etiqueta y desconexión; pruebas de «Conectar y elegir la etiqueta», «Contraseña rechazada», «Contraseña oculta», «Desconectar» y «Contraseña revocada»
- [x] 2.3 Página `/correo`: aviso previo, formulario, estado, historial, por revisar y «Leer ahora», con CSRF; pruebas MockMvc de «Qué se va a leer» y de «Correo de otra familia»

## 3. IA y creación

- [x] 3.1 Cliente de IA por `RestClient` con salida estructurada (D4); prueba con respuestas grabadas que comprueba que solo se envían fecha, asunto, texto, adjuntos admitidos y nombres de los hijos («Adjunto que no se envía»)
- [x] 3.2 `ProcesadorCorreo`: validación con las reglas de los formularios, hijos por nombre, ligado de pendientes, duplicados (D6) y estados; pruebas de «Circular de la excursión», «Correo informativo», «Sin hijo nombrado», «Fecha relativa», «Recordatorio del cole» y «Sin fecha»
- [x] 3.3 Lectura programada y bajo demanda con bloqueo por familia y reintentos (D8); pruebas de «Correo nuevo» y «Correo ya leído»

## 4. Lo que ve la familia

- [x] 4.1 Origen visible en la agenda y los pendientes, con el asunto y el enlace a Gmail; prueba de «Corregir lo creado»
- [x] 4.2 Reintentar y dar por revisado; prueba de «Dar por revisado»
- [x] 4.3 Avisos en el panel; pruebas MockMvc de «Correos por revisar» y «Conexión caída»

## 4b. Servicio de IA elegido

Petición, literal: «en lugar de anthropic, quiero usar openai, que es la que tengo pagada y creada, ya configuraré una de anthropic».

- [x] 4b.1 `ClienteIa` como interfaz, `ClienteOpenAi` (API Responses) y `ClienteAnthropic`, elegidos por `IA_PROVEEDOR` con OpenAI por defecto; pruebas con respuestas grabadas de los dos y de «OpenAI por defecto» y «Anthropic elegido»

## 4c. Tras la primera prueba real

Petición, literal: «Habría que limitar la integración a correos recibidos una semana antes, y los que lleguen a partir de ahora...salvo para usuarios vip, como yo, en la primera carga, o poner un límite de mensajes hacia atras, y sólo eventos o cosas a patir del día de hoy».

- [x] 4c.1 Primera lectura de 7 días y 25 correos, 30 días y 200 correos para los buzones de `CORREO_BUZONES_VIP`; pruebas de «Primera lectura» y «Primera lectura de un buzón VIP»
- [x] 4c.2 Solo se crea lo de hoy en adelante y la IA recibe la fecha de hoy; prueba de «Cosa pasada»
- [x] 4c.3 Descarga por HTTPS de los archivos enlazados desde los dominios permitidos (Alexia), siguiendo redirecciones solo dentro de ellos; pruebas de «Circular enlazada desde Alexia» y «Enlace a otro dominio»
- [x] 4c.4 `/correo` se recarga sola mientras lee; prueba de «Leyendo»
- [x] 4c.5 «Cuando pincho en el enlace que lleva al correo da un 404»: el enlace a Gmail pasa a `?authuser=<dirección>` y la migración V6 corrige los ya guardados; prueba en `ImapGmailFuenteTest`

## 4d. Apuntar desde la revisión

Petición: «a la hora de revisar correos, debería haber un enlace desde la revisión para crear desde ahí el evento o el pendiente, rellenando ciertos campos». Concreción no pedida: lo que la IA sacó y no se pudo apuntar se guarda (migración V4) mientras el correo está por revisar, y lo apuntado deja de ofrecerse.

- [x] 4d.1 Guardar las sugerencias al procesar, ofrecerlas en `/correo` y abrir los formularios rellenos con `correo` y `sugerencia`; pruebas de «Apuntar lo que faltaba», «Apuntar otra cosa del correo» y «Apuntar desde un correo de otra familia»

## 4e. Hijos en los correos

Petición: «También quiero que se pueda meter contexto a los niños, si tienes extraescolares, si van a religion, para que se pueda identificar mejor en los correos que es de cada uno. Aunque ahí si los dos van a religión...que se podría hacer? y que se recuerde para siguientes lecturas de la bandeja de correo». Sobre la propuesta (pistas por hijo, desempate por curso o tutor, reglas recordadas): «Regla por remitente, si es verdad que por cada niño escribe una profesora distinta». Concreción no pedida: cuatro pistas con su límite; la religión y la salud no se escriben como pistas (por eso las reglas van por remitente); se guarda el remitente de cada correo (migración V7) y no se envía a la IA; una regla manda sobre lo que diga la IA y no cambia lo ya creado; las reglas se borran en `/familia/ajustes`.

- [x] 4e.1 Migración V7: pistas en `hijo`, `remitente` en `correo_leido` y tablas `regla_remitente` y `regla_remitente_hijo`; pistas en el formulario de hijos con su aviso; prueba de «Pistas de Lucía»
- [x] 4e.2 Remitente desde la fuente; pistas en la petición a la IA y regla de desempate en sus instrucciones; pruebas de «Lo que queda de un correo» y «Por el curso» (lo que se envía)
- [x] 4e.3 Reglas por remitente: crear desde `/correo`, aplicarlas al procesar, listarlas y borrarlas en `/familia/ajustes`; completar poco a poco el remitente de los correos ya leídos, sin IA; pruebas de «Correos de la profesora de Mario», «Borrar una regla» y «Regla de otra familia»

## 5. Cierre

- [x] 5.1 Prueba de integración `CorreoIT` contra PostgreSQL de pruebas, con fuente e IA dobles: un recorrido completo, desde conectar hasta ver lo creado en el panel
- [x] 5.2 Prueba real con el buzón de José Carlos, hecha por él, con su contraseña de aplicación y su etiqueta; `./gradlew build` y `openspec validate correo-del-cole --strict` sin errores; añadir `correo` a la tabla de `AGENTS.md`

## Workflow follow-up

- Archivar sincronizando `correo-del-cole`, `acceso` y `panel-familia`.
- Change siguiente: `GmailApiFuente` con OAuth para otras familias (ver «Paso a OAuth» en `design.md`).
