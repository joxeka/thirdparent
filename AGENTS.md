# Instrucciones de trabajo — Farmara

Complementan el AGENTS.md global. Responde en español. Cambios pequeños, compatibles y limitados a la petición; sin commits, push, despliegues ni cambios de dependencias sin autorización expresa, y sin atribuciones a asistentes de IA en commits ni PR.

## Mapa del proyecto

- Tienda online de farmacia: monolito Spring Boot (Java 21, Gradle) organizado por funcionalidades bajo `src/main/java/com/farmara` (`catalog`, `cart`, `checkout`, `orders`, `payments`, `shipping`, `users`, `security`, `promociones`, `descuentos`, `medicamentos`, `routines`, `contenido`, `blog`, `admin`, `common`). Entrada: `FarmaraApplication`.
- En cada funcionalidad, capas `controller`, `service`, `repository`, `model` y `dto`: la lógica y las transacciones, en servicios.
- Vistas Thymeleaf en `src/main/resources/templates` (layouts `layout/main.html` y `layout/admin.html`); estáticos en `src/main/resources/static`. No edites `static/vendor`.
- Versiones y parches de dependencias: `build.gradle`. Conserva sus `ext` y no vuelvas a las versiones por defecto de Boot sin justificación.
- `gradle.properties` fija la ruta del JDK del propietario: en otro equipo, sobrescríbela con `-Dorg.gradle.java.home=/ruta/al/jdk-21`.
- Producción: `DEPLOY.md`, `Dockerfile`, `docker-compose.yml` y `Caddyfile`. No los trates como entorno de pruebas.

## Comprobaciones automáticas

`ReglasArquitecturaTest` y `ReglasConfiguracionTest` (en `src/test/java/com/farmara`) comprueban reglas que antes solo estaban escritas aquí: APIs `jakarta.*` y no `javax.*`, sin MapStruct, dependencias inyectadas por constructor, controladores sin repositorios (siempre a través de un servicio), `ddl-auto: validate`, `plan_cache_mode = force_custom_plan`, sin H2 en la aplicación y sin pipeline de Node. Si una falla, corrige el código; no relajes la prueba sin acordarlo.

## Reglas que no comprueba ninguna prueba

- Esquema: solo con migraciones nuevas de Flyway. No reescribas migraciones aplicadas y revisa la numeración, incluidas las no versionadas.
- Credenciales: siempre por variables de entorno. No muestres, copies ni registres valores de `.env` (`run-dev.sh` lo carga; `./gradlew` no).
- Ajustes administrativos: desde `SettingsService`, no como constantes.
- Importes: `BigDecimal`, formato `es_ES` y zona `Europe/Madrid`. Reutiliza `CartSummaryService`, `PreciosCarrito` y las reglas de promociones y descuentos: revisión y pedido deben dar los mismos importes, IVA y descuentos.
- Pedidos: crear un pedido pendiente no descuenta stock ni vacía el carrito; lo hace la confirmación del pago, de forma idempotente y transaccional. Las líneas del pedido conservan los datos históricos.
- Acceso: respeta propietario y clave en pedidos de invitado; `/admin/**` solo ADMIN; CSRF en toda escritura salvo los webhooks de Stripe, Redsys y Sendcloud, que se autentican por firma. Conserva el orden de `MultipartFilter` y el filtro de mantenimiento.
- HTML editorial: siempre sanitizado con `RichTextService`, sin ampliar lo permitido.
- Medicamentos: no cambies su disponibilidad, venta ni restricciones como efecto secundario de otra tarea.
- Rendimiento: evita N+1, cargas completas y pérdida de paginación; respeta cachés e invalidaciones.
- Servicios externos (pagos, correo, IA, envíos): dobles de prueba en las verificaciones; nunca llamadas reales.

## Comandos y pruebas

```sh
./gradlew classes testClasses       # compilar sin ejecutar pruebas
./gradlew test --tests '*Test'      # pruebas sin infraestructura (incluye las de reglas)
./gradlew test --tests '*IT'        # integración: PostgreSQL y Redis de pruebas, nunca producción
./gradlew build                     # todo, con pruebas
./run-dev.sh [local]                # perfil dev (y local para Sendcloud); carga .env
```

- Las `*IT` levantan el contexto con la configuración base: comprueba antes que `DB_*` y `REDIS_*` apuntan a recursos de pruebas aislados.
- Para cambios web, verifica rutas, permisos, CSRF y renderizado con los patrones MockMvc existentes.
- El `Dockerfile` ejecuta `clean bootJar`: construir la imagen no demuestra que las pruebas pasen.
- No hay CI versionada: no des por ejecutadas comprobaciones remotas ni afirmes que una prueba pasó sin ejecutarla.

## Especificaciones (OpenSpec)

`openspec/specs/` describe lo que hace la tienda, una capacidad por carpeta.
Mantenlas al día con el código: un cambio sin su spec la deja mintiendo. Estas
reglas valen igual para cualquier asistente (OpenCode, Claude Code, Codex…) y
para quien trabaje sin él.

- Todo cambio del comportamiento observable (lo que ve el cliente o la farmacia,
  lo que se envía fuera, lo que se guarda) modifica la spec de su capacidad
  dueña en el mismo trabajo. Cada regla transversal tiene un solo dueño (p. ej.,
  la precedencia de rebajas en `importes-pedido`, las restricciones de
  medicamentos en `medicamentos`).
- Tamaño del change, según la prueba del diff: un cambio es pequeño si
  cualquiera podría retomarlo en otra sesión solo con la petición original y el
  `git diff`, sin decisiones de diseño ni más contexto.
  - Cambio pequeño (un arreglo, un ajuste de una regla): change ligero, solo con
    el delta de specs y las tareas, sin proposal ni design.
  - Cambio que no pasa la prueba del diff (varias sesiones o decisiones que no
    se deducen del diff): change completo (proposal, design si hace falta,
    delta de specs y tareas).
  - Sin efecto observable (refactor, estilos, rendimiento, textos sin regla): no
    toca specs.
- Si el cambio parte de una petición escrita (un mensaje, un correo, una nota),
  cita sus palabras literales en la proposal o, si el change es ligero, en las
  tareas. Si un requisito concreta algo que la petición no decía, indícalo.
- Cada escenario nuevo o modificado lleva su prueba; la clase de prueba cita la
  capacidad y el escenario en su comentario («Spec checkout, «…»»).
- Si el código y la spec no coinciden, no elijas uno en silencio: avisa y decide
  con el usuario. Si la discrepancia está fuera de lo que toca el cambio, avisa
  igualmente y no la corrijas dentro de ese change.
- Archiva el change al terminar, sincronizando sus deltas, con
  `openspec validate --strict` sin errores. Formato y reglas de escritura, en
  `openspec/config.yaml`.
- Capacidades por paquete, como orientación (una capacidad puede tocar varios):

  | Paquete | Capacidades |
  |---|---|
  | `catalog` | catalogo, busqueda, feed-google-merchant, altas-productos |
  | `cart` | carrito, importes-pedido |
  | `checkout` | checkout, acceso-pedidos |
  | `orders` | pago-pedido, correos-pedido, panel-pedidos |
  | `payments` | pago-pedido |
  | `shipping` | envios |
  | `promociones`, `descuentos` | promociones, codigos-descuento |
  | `medicamentos` | medicamentos |
  | `users`, `security` | cuentas, seguridad-web |
  | `admin` | panel-catalogo, panel-pedidos, configuracion-panel |
  | `contenido`, `blog` | contenido-editable, blog |
  | `routines`, `social` | rutinas-ia, historias-instagram |
  | `common` | seo, analitica-cookies, contacto, seguridad-web |

## Procedimiento de edición

Revisa `git status` y solo los archivos relevantes; conserva cambios ajenos. Busca la causa raíz de los errores y explica el enfoque antes de cambios complejos. Al terminar, resume cambios, verificaciones ejecutadas y riesgos pendientes.
