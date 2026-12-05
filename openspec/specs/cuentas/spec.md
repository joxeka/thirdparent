# cuentas Specification

## Purpose

Fija cómo se crea la cuenta de una familia y cómo se entra y se sale de ella: qué datos se piden en el registro, qué se valida, qué ocurre después y cómo es el inicio de sesión. Quién puede ver cada ruta pertenece a la spec de acceso.

## Requirements

### Requirement: Datos del registro
El registro en `/registro` SHALL pedir solo el nombre de la persona, su correo, una contraseña y la aceptación de la política de privacidad. MUST NOT pedir ningún dato de los hijos ni ningún otro dato personal.

#### Scenario: Formulario de registro
- **WHEN** un visitante sin sesión abre `/registro`
- **THEN** ve un formulario con nombre, correo, contraseña y la casilla de la política de privacidad, y nada más

### Requirement: Validación del registro
El nombre MUST tener entre 1 y 80 caracteres sin contar los espacios de los extremos. El correo MUST ser una dirección válida y se guarda en minúsculas y sin espacios. La contraseña MUST tener entre 10 y 128 caracteres. La casilla de privacidad MUST estar marcada. Si algo falla, SHALL volver al formulario con un aviso junto a cada campo erróneo, conservando el nombre y el correo escritos y nunca la contraseña.

#### Scenario: Contraseña corta
- **WHEN** un visitante se registra con la contraseña «corta123»
- **THEN** vuelve al formulario con el aviso de la contraseña, su nombre y su correo siguen escritos y la contraseña está vacía

#### Scenario: Sin aceptar la privacidad
- **WHEN** un visitante envía el registro sin marcar la casilla de la política de privacidad
- **THEN** no se crea ninguna cuenta y vuelve al formulario con el aviso de la casilla

### Requirement: Correo ya registrado
Cada correo SHALL pertenecer a una sola cuenta. Si el correo ya está registrado, el registro MUST NOT crear otra cuenta y SHALL volver al formulario con un aviso que ofrece iniciar sesión.

#### Scenario: Correo repetido con otras mayúsculas
- **GIVEN** una cuenta con el correo «ana@ejemplo.es»
- **WHEN** alguien se registra con « Ana@Ejemplo.es »
- **THEN** no se crea una segunda cuenta y ve el aviso con el enlace para entrar

### Requirement: Alta de la familia
Un registro válido SHALL crear una familia nueva con la persona registrada como su primer miembro, guardar la contraseña solo cifrada de forma irreversible, iniciar su sesión y llevarla a `/familia`. La fecha de aceptación de la privacidad SHALL quedar registrada.

#### Scenario: Registro correcto
- **WHEN** un visitante se registra con datos válidos
- **THEN** llega a `/familia` con la sesión iniciada y ve la bienvenida con su nombre

#### Scenario: Contraseña no legible
- **WHEN** se completa un registro
- **THEN** la contraseña escrita no aparece guardada tal cual en ningún sitio

### Requirement: Inicio y cierre de sesión
El inicio de sesión en `/login` SHALL pedir correo y contraseña, sin distinguir mayúsculas en el correo. Si fallan, MUST mostrar el mismo aviso tanto si el correo existe como si no. El cierre de sesión SHALL hacerse con una petición de escritura y llevar a la portada.

#### Scenario: Credenciales erróneas
- **WHEN** alguien entra con un correo que no existe o con una contraseña equivocada
- **THEN** vuelve a `/login` con el aviso «Correo o contraseña incorrectos.» en los dos casos

#### Scenario: Entrar con la cuenta
- **GIVEN** una cuenta con el correo «ana@ejemplo.es»
- **WHEN** entra con «ANA@ejemplo.es» y su contraseña
- **THEN** llega a `/familia` con la sesión iniciada

### Requirement: Acceso desde la cabecera
La cabecera pública SHALL ofrecer «Entrar» a quien no tiene sesión.

#### Scenario: Enlace para entrar
- **WHEN** un visitante sin sesión abre cualquier página pública
- **THEN** la cabecera tiene el enlace «Entrar» a `/login`
