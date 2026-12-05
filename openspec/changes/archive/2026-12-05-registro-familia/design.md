# Design

## Context

El proyecto tiene la portada, la configuración de seguridad de partida y ninguna tabla. La motivación está en `proposal.md` (Why), y los requisitos, en `specs/cuentas` y `specs/acceso`.

## Goals / Non-Goals

**Goals:** que una madre o un padre tenga su cuenta en menos de un minuto, y dejar el modelo de familia listo para añadir hijos y más miembros después.

**Non-Goals:**
- verificar el correo;
- recuperar la contraseña;
- invitar al otro progenitor;
- dar de alta a los hijos;
- protección antispam.

Cada una tendrá su change.

## Decisions

### D1. Cuatro campos y ningún dato de los hijos
Nombre, correo, contraseña y la aceptación de la privacidad. Los hijos se añaden después, desde `/familia`, cuando hay un motivo para dar sus datos. Alternativa descartada: pedir el primer hijo en el registro, que alarga el formulario y pide datos de menores antes de que la persona haya visto nada.

### D2. Familia y persona usuaria por separado
La familia es la dueña de los datos y la persona pertenece a una familia. Así, «cada familia solo ve sus datos» se comprueba sobre la familia, y más adelante se puede invitar a otro miembro sin migrar. Tablas `familia` y `usuario` (con `familia_id`, correo único en minúsculas, hash de la contraseña, rol y fecha de aceptación de la privacidad) en `V1__familias_y_usuarios.sql`.

### D3. La sesión se inicia sola tras el registro
Se pasa directamente a `/familia` en lugar de mandar a la persona a `/login` a escribir otra vez lo mismo. La sesión se crea con el `SecurityContextRepository` de Spring Security dentro del controlador, después de que el servicio guarde la cuenta en su transacción.

### D4. Sin verificación de correo por ahora
No hay servicio de correo configurado. Sin verificación, un correo mal escrito deja una cuenta con la que no se podrá recuperar la contraseña. Se acepta mientras no exista la recuperación, y ese change añadirá la verificación.

### D5. El correo repetido se dice
Sin verificación de correo, no hay forma de esconder si un correo ya tiene cuenta sin confundir a quien se equivoca. El login sí da el mismo aviso para un correo que no existe y para una contraseña mala (spec `cuentas`).

### D6. Contraseñas
`DelegatingPasswordEncoder` de Spring Security (bcrypt hoy). Longitud de 10 a 128 caracteres: el mínimo fija la seguridad y el máximo evita que bcrypt trunque contraseñas muy largas sin avisar. Los mínimos son constantes del código, no ajustes del panel.

### D7. Formulario y vistas
Un DTO con Jakarta Validation, `@Valid` y `BindingResult` en el controlador. El servicio vuelve a comprobar si el correo está repetido y la restricción única de la base de datos es la última barrera. Las plantillas usan el layout público y el estilo de la portada (cartulina, Chillax), en un formulario de una columna.

## Risks / Trade-offs

- [Altas falsas o automatizadas sin antispam] → Se deja para cuando haya correo. Hasta entonces, el registro no envía nada fuera, así que no sirve para hacer spam a terceros.
- [Las pruebas `*IT` necesitan PostgreSQL] → Usan una base de datos de pruebas aislada (`thirdparent_test` en el contenedor de desarrollo), nunca la de desarrollo ni la de producción.
- [La política de privacidad todavía no tiene página ni texto] → La casilla la nombra sin enlace. Cuando exista el texto, su página pública será otro change. Antes de publicar la web hace falta ese texto.

## Migration Plan

`V1__familias_y_usuarios.sql` es la primera migración. Para deshacerla en desarrollo, se borra la base de datos del contenedor. No hay producción todavía.
