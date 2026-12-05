# Tasks

## 1. Modelo

- [x] 1.1 Migración `V1__familias_y_usuarios.sql` con `familia` y `usuario` (correo único en minúsculas); comprobar que la app arranca con `ddl-auto: validate`
- [x] 1.2 Entidades y repositorios de familia y usuario en `es.thirdparent.cuentas`; `./gradlew test --tests '*Test'` en verde con las reglas de arquitectura

## 2. Registro

- [x] 2.1 DTO del formulario con sus validaciones y `RegistroService` que normaliza el correo, rechaza los repetidos y crea familia y usuario en una transacción; prueba unitaria del servicio con los casos de la spec
- [x] 2.2 `RegistroController` (`GET` y `POST /registro`), inicio de sesión automático y plantilla `cuentas/registro.html`; pruebas MockMvc de «Formulario de registro», «Contraseña corta», «Sin aceptar la privacidad» y CSRF
- [x] 2.3 Prueba `RegistroIT` contra PostgreSQL de pruebas: «Registro correcto», «Correo repetido con otras mayúsculas» y «Contraseña no legible»

## 3. Sesión

- [x] 3.1 `UserDetailsService` sobre la base de datos, login propio en `/login` (plantilla `cuentas/login.html`) y cierre de sesión por POST; pruebas de «Credenciales erróneas» y «Entrar con la cuenta»
- [x] 3.2 Página `/familia` con la bienvenida y el enlace «Entrar» en la cabecera pública; pruebas de «Enlace para entrar» y de que `/familia` exige sesión
- [x] 3.3 Actualizar `SeguridadConfig` con las nuevas páginas públicas; pruebas de «Registro sin sesión» y «Ruta privada sin sesión»

## 4. Cierre

- [x] 4.1 Revisar en local `/registro`, `/login` y `/familia` a 1280 y en móvil, con capturas
- [x] 4.2 `./gradlew build` y `openspec validate registro-familia --strict` sin errores; actualizar la tabla de paquetes de `AGENTS.md` con `cuentas`

## Workflow follow-up

- Archivar sincronizando `cuentas` y `acceso`.
