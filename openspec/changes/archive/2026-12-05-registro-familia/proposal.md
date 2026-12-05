# Proposal

## Why

La portada invita a «Crear mi familia», pero esa página no existe todavía. Petición de José Carlos, literal:

> Empecemos luego definiendo la página de registro, debe ser sencilla y pedir lo básico

Sin cuenta no se puede guardar nada de ninguna familia, así que es lo primero que hay que construir.

## What Changes

- Página pública `/registro` con cuatro datos: nombre, correo, contraseña y la aceptación de la política de privacidad. No se pide nada de los hijos.
- Al registrarse se crea la familia con esa persona como primer miembro, se inicia su sesión y se la lleva a `/familia`, una bienvenida mínima que de momento invita a añadir al primer hijo.
- Página propia de inicio de sesión en `/login`, en español, y cierre de sesión. Sustituye al formulario por defecto de Spring Security, que está en inglés.
- La cabecera pública ofrece «Entrar».
- Primera migración de Flyway: familias y personas usuarias.

Concreta cosas que la petición no decía:
- los cuatro campos y la longitud mínima de la contraseña;
- que la sesión se inicia sola y se va a `/familia`;
- que todavía no se verifica el correo;
- qué pasa si el correo ya tiene cuenta.

`design.md` recoge cada una con su alternativa.

## Capabilities

### New Capabilities
- `cuentas`: el registro de una familia, el inicio y el cierre de sesión.

### Modified Capabilities
- `acceso`: las páginas públicas pasan a incluir `/registro` y `/login`.

## Impact

- Código nuevo en el paquete `cuentas` (controlador, servicio, repositorios, entidades y DTO del formulario), plantillas `cuentas/registro.html`, `cuentas/login.html` y `familia/inicio.html`.
- `SeguridadConfig`: login propio, cierre de sesión, `UserDetailsService` sobre la base de datos y codificador de contraseñas.
- Migración `V1__familias_y_usuarios.sql`.
- Pruebas de integración `*IT` contra el PostgreSQL de pruebas: son las primeras del proyecto.
