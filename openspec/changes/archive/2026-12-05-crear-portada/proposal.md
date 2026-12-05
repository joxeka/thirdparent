# Proposal

## Why

Es el primer código de ThirdParent. La petición de José Carlos, literal:

> configura gradle, como una aplicación web (como farmara). Vamos a crear la home de la web. Te dejo que crees el diseño, a ver que consigues. Recuerda para que es la web, y que sea moderna y atractiva.

La web ayuda a madres y padres con todo lo relacionado con sus hijos, y la portada es lo primero que tiene que contarlo.

## What Changes

- Proyecto Gradle de aplicación web Spring Boot (Java 25, paquete `es.thirdparent`) con el mismo stack que Farmara: Thymeleaf con layout, Spring Security, JPA, PostgreSQL y Flyway.
- Portada pública en `/` con su layout público, diseñada desde cero.
- Reglas de acceso de partida: páginas públicas y estáticos sin sesión, `/admin/**` solo para ADMIN, el resto con sesión iniciada y CSRF en toda escritura.
- Pruebas de reglas de arquitectura y de configuración que pide `AGENTS.md`.

Concreta cosas que la petición no decía (se indican en `design.md`): las secciones y los textos de la portada, que sus ejemplos de producto son ilustrativos y las reglas de acceso de partida.

## Capabilities

### New Capabilities
- `portada`: qué muestra la portada pública y cómo se comporta.
- `acceso`: quién puede entrar a cada parte de la web y la protección CSRF.

### Modified Capabilities
- Ninguna.

## Impact

- Código nuevo: `build.gradle`, wrapper de Gradle 9.9.3, `ThirdParentApplication`, `common/config/SeguridadConfig`, `home/controller/HomeController`, plantillas `layout/publico.html` y `home.html`, estáticos en `static/css` y `static/js`.
- Desarrollo local: `docker-compose.dev.yml` (PostgreSQL en el puerto 5433), `.env.example` y `run-dev.sh`.
