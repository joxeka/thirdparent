# Instrucciones de trabajo — ThirdParent

Complementan el AGENTS.md global. Responde en español. Cambios pequeños, compatibles y limitados a la petición; sin commits, push, despliegues ni cambios de dependencias sin autorización expresa, y sin atribuciones a asistentes de IA en commits ni PR.

## Qué es

ThirdParent es una web que ayuda a los padres con todo lo relacionado con sus hijos. Es una aplicación propia: no copies reglas ni dominio de otros proyectos del mismo autor aunque compartan stack.

## Mapa del proyecto

- Monolito Spring Boot (Java 25, Gradle) organizado por funcionalidades bajo `src/main/java/es/thirdparent`, con un paquete `common` para lo transversal. Entrada: `ThirdParentApplication`.
- En cada funcionalidad, capas `controller`, `service`, `repository`, `model` y `dto`: la lógica y las transacciones, en servicios.
- Vistas Thymeleaf en `src/main/resources/templates` (un layout público y otro de administración en `layout/`); estáticos en `src/main/resources/static`. No edites `static/vendor`.
- Base de datos PostgreSQL con esquema gestionado por Flyway.
- Versiones y parches de dependencias: `build.gradle`, en un bloque `ext`. No vuelvas a las versiones por defecto de Boot sin justificación.
- Si `gradle.properties` fija la ruta del JDK del propietario, en otro equipo sobrescríbela con `-Dorg.gradle.java.home=/ruta/al/jdk-25`.
- Los archivos de producción (despliegue, `Dockerfile`, `docker-compose.yml`, proxy) no son un entorno de pruebas.

## Reglas de arquitectura

Deben comprobarse con pruebas automáticas (`ReglasArquitecturaTest` y `ReglasConfiguracionTest` en `src/test/java/es/thirdparent`); mientras no existan, créalas antes de depender de ellas:

- APIs `jakarta.*`, no `javax.*`. Sin MapStruct.
- Dependencias inyectadas por constructor.
- Controladores sin repositorios: siempre a través de un servicio.
- `ddl-auto: validate`, sin H2 en la aplicación y sin pipeline de Node.

Si una prueba de reglas falla, corrige el código; no relajes la prueba sin acordarlo.

## Reglas que no comprueba ninguna prueba

- Esquema: solo con migraciones nuevas de Flyway. No reescribas migraciones aplicadas y revisa la numeración.
- Credenciales: siempre por variables de entorno. No muestres, copies ni registres valores de `.env`.
- Ajustes administrativos: desde un servicio de configuración, no como constantes.
- Fechas y formatos: locale `es_ES` y zona `Europe/Madrid`. Importes, si los hay, en `BigDecimal`.
- Datos de menores y familias: son datos personales sensibles. Pide solo los necesarios, no los registres en logs, no los envíes a servicios externos sin que la spec lo diga y respeta siempre quién es su dueño.
- Acceso: cada familia solo ve y modifica sus propios datos; `/admin/**` solo ADMIN; CSRF en toda escritura salvo webhooks autenticados por firma.
- HTML editorial o introducido por usuarios: siempre sanitizado, sin ampliar lo permitido.
- Portada: su ejemplo debe reflejar siempre la aplicación tal y como es. Si cambia el inicio de la familia, cambia también el ejemplo de `home.html` (spec `portada`, «Ejemplos de producto»).
- Rendimiento: evita N+1, cargas completas y pérdida de paginación; respeta cachés e invalidaciones.
- Servicios externos (correo, IA, pagos…): dobles de prueba en las verificaciones; nunca llamadas reales.

## Comandos y pruebas

```sh
./gradlew classes testClasses       # compilar sin ejecutar pruebas
./gradlew test --tests '*Test'      # pruebas sin infraestructura (incluye las de reglas)
./gradlew test --tests '*IT'        # integración: PostgreSQL de pruebas, nunca producción
./gradlew build                     # todo, con pruebas
```

- Las `*IT` levantan el contexto con la configuración base: comprueba antes que las variables de base de datos apuntan a recursos de pruebas aislados.
- Para cambios web, verifica rutas, permisos, CSRF y renderizado con MockMvc.
- Construir la imagen Docker no demuestra que las pruebas pasen.
- No hay CI versionada: no des por ejecutadas comprobaciones remotas ni afirmes que una prueba pasó sin ejecutarla.

## Especificaciones (OpenSpec)

`openspec/specs/` describe lo que hace la aplicación, una capacidad por carpeta.
Mantenlas al día con el código: un cambio sin su spec la deja mintiendo. Estas
reglas valen igual para cualquier asistente (OpenCode, Claude Code, Codex…) y
para quien trabaje sin él.

- Todo cambio del comportamiento observable (lo que ven los padres o el
  administrador, lo que se envía fuera, lo que se guarda) modifica la spec de su
  capacidad dueña en el mismo trabajo. Cada regla transversal tiene un solo dueño.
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
  capacidad y el escenario en su comentario («Spec <capacidad>, «…»»).
- Si el código y la spec no coinciden, no elijas uno en silencio: avisa y decide
  con el usuario. Si la discrepancia está fuera de lo que toca el cambio, avisa
  igualmente y no la corrijas dentro de ese change.
- Archiva el change al terminar, sincronizando sus deltas, con
  `openspec validate --strict` sin errores. Formato y reglas de escritura, en
  `openspec/config.yaml`.
- Cuando existan capacidades, mantén aquí una tabla paquete → capacidades como
  orientación.

| Paquete (`es.thirdparent.…`) | Capacidades |
| --- | --- |
| `home` | `portada` |
| `common.config` | `acceso` |
| `cuentas` | `cuentas` |
| `hijos` | `hijos` |
| `agenda` | `agenda` |
| `pendientes` | `pendientes` |
| `familia` | `panel-familia`, `agenda` (lo que hay que preparar y la semana en el inicio, `/familia`, y su ventana de detalle) |
| `common.web` | `acceso` (datos de cada familia) |
| `correo` | `correo-del-cole`, `conectores` (la página `/conectores` y su sección Correo) |
| `comedor` | `comedor` |
| `asistente` | `asistente` (todavía en el change `apuntar-hablando`) |

## Procedimiento de edición

Revisa `git status` y solo los archivos relevantes; conserva cambios ajenos. Busca la causa raíz de los errores y explica el enfoque antes de cambios complejos. Al terminar, resume cambios, verificaciones ejecutadas y riesgos pendientes.
