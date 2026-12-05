# Tasks

## 1. Proyecto

- [x] 1.1 Configurar Gradle (Boot 4.2.0, Java 25, wrapper 9.9.3) con el stack de Farmara y el bloque `ext`
- [x] 1.2 Crear `ThirdParentApplication`, `application.yml` y `application-dev.yml`
- [x] 1.3 Base de datos de desarrollo en `docker-compose.dev.yml`, `.env.example` y `run-dev.sh`
- [x] 1.4 Pruebas de reglas: `ReglasArquitecturaTest` y `ReglasConfiguracionTest`

## 2. Acceso

- [x] 2.1 `SeguridadConfig` con las páginas públicas, `/admin/**` para ADMIN y CSRF
- [x] 2.2 Pruebas MockMvc de los escenarios de `acceso`

## 3. Portada

- [x] 3.1 Layout público, plantilla `home.html`, estilos y script de las etapas
- [x] 3.2 Pruebas MockMvc de los escenarios de `portada`
- [x] 3.3 Arrancar en local y revisar a 1280 y en móvil

## 4. Cierre

- [x] 4.1 `./gradlew build` en verde
- [x] 4.2 `openspec validate crear-portada --strict` sin errores
