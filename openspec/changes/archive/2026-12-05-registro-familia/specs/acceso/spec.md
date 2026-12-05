# Spec Delta

## MODIFIED Requirements

### Requirement: Páginas públicas
La portada `/`, el registro `/registro`, el inicio de sesión `/login`, la página de error y los estáticos (estilos, scripts, fuentes e imágenes) SHALL servirse sin iniciar sesión. Cualquier otra ruta MUST exigir sesión iniciada.

#### Scenario: Ruta privada sin sesión
- **WHEN** un visitante sin sesión pide una ruta que no es pública
- **THEN** se le lleva al inicio de sesión

#### Scenario: Registro sin sesión
- **WHEN** un visitante sin sesión abre `/registro`
- **THEN** ve el formulario de registro sin que se le pida entrar
