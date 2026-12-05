# Design

## Context

Proyecto vacío con `AGENTS.md` y OpenSpec inicializado. El stack y la forma de trabajar copian Farmara, pero no su dominio.

## Decisions

### D1. Spring Boot 4.2.0 y Gradle 9.9.3
Farmara está en Boot 3.5 con Java 21. ThirdParent arranca con Java 25, así que se parte de la última versión de Boot (4.2.0, comprobada en Maven Central) y del wrapper de Gradle actual. Con Boot 4 cambian los starters: `spring-boot-starter-webmvc` y `spring-boot-starter-flyway` (Flyway ya no se autoconfigura solo con `flyway-core`), y los de pruebas por módulo (`*-webmvc-test`, `*-security-test`, `*-data-jpa-test`). La única versión fuera de Boot (ArchUnit) va en el bloque `ext`.

### D2. Base de datos de desarrollo aparte
En el equipo ya hay un PostgreSQL de Farmara en el 5432. ThirdParent usa su propio contenedor en el 5433 (`docker-compose.dev.yml`), con credenciales desde `.env`. No hay migraciones todavía: Flyway arranca y avisa de que no encuentra ninguna.

### D3. Diseño de la portada
Papel crema con grano, hojas rasgadas, botones de cartulina y una sola familia tipográfica redondeada (Chillax). Cuatro acentos con un trabajo cada uno: pera para la acción, azul para enlaces y foco, coral para lo que llama la atención y menta para lo que crece. La pieza principal es la semana de una familia hecha como el producto.

Secciones: portada, etapas (de la espera a la adolescencia), salud, privacidad, preguntas y cierre.

Todo lo que no estaba en la petición es propuesta:
- los textos;
- las etapas;
- los ejemplos de la semana y de la ficha de salud: los nombres, las vacunas y las horas son inventados y la página lo dice a los lectores de pantalla.

No hay precios, cifras ni testimonios porque no existen.

### D4. Acceso de partida
`/` y los estáticos son públicos; `/admin/**` exige el rol ADMIN; lo demás exige sesión y, mientras no exista login propio, Spring Security muestra su formulario por defecto. CSRF queda activo como viene en Spring Security.

## Risks / Trade-offs

- La fuente se carga desde Fontshare: el navegador del visitante pide la hoja de estilos a un tercero. Si se quiere evitar, se descargan los `woff2` y se sirven desde `static/fonts`.
- «Crear mi familia» enlaza a `/registro`, que aún no existe: hoy lleva al formulario de inicio de sesión.

## Open Questions

- ¿Precio o gratuidad? La portada no lo menciona hasta que se decida.
