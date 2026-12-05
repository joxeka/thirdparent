# acceso Specification

## Purpose

Fija quién puede entrar a cada parte de la web y la protección de las escrituras. Es la dueña de las reglas de acceso; las demás specs no las repiten.

## Requirements

### Requirement: Páginas públicas
La portada `/`, el registro `/registro`, el inicio de sesión `/login`, la página de error y los estáticos (estilos, scripts, fuentes e imágenes) SHALL servirse sin iniciar sesión. Cualquier otra ruta MUST exigir sesión iniciada.

#### Scenario: Ruta privada sin sesión
- **WHEN** un visitante sin sesión pide una ruta que no es pública
- **THEN** se le lleva al inicio de sesión

#### Scenario: Registro sin sesión
- **WHEN** un visitante sin sesión abre `/registro`
- **THEN** ve el formulario de registro sin que se le pida entrar

### Requirement: Panel de administración
Las rutas bajo `/admin/**` MUST quedar reservadas al rol ADMIN.

#### Scenario: Usuario sin rol ADMIN
- **GIVEN** un usuario con sesión iniciada y sin el rol ADMIN
- **WHEN** pide una ruta bajo `/admin/`
- **THEN** recibe un acceso denegado

### Requirement: CSRF en las escrituras
Toda petición de escritura MUST llevar un token CSRF válido; sin él SHALL rechazarse. La única excepción posible son los webhooks autenticados por firma.

#### Scenario: Escritura sin token
- **WHEN** llega un POST sin token CSRF
- **THEN** se rechaza con un acceso denegado
