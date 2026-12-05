# Spec Delta

## MODIFIED Requirements

### Requirement: Datos de cada familia
Los hijos, la agenda, los pendientes, la conexión de correo, el historial de correos leídos y las reglas por remitente de una familia MUST verse y cambiarse solo por las personas de esa familia. Pedir o cambiar un dato de otra familia SHALL responder como si no existiera, sin revelar que existe.

#### Scenario: Pendiente de otra familia
- **GIVEN** dos familias, cada una con su sesión
- **WHEN** una pide editar un pendiente de la otra
- **THEN** recibe «no encontrado» y el pendiente no cambia

#### Scenario: Correo de otra familia
- **GIVEN** dos familias con su buzón conectado
- **WHEN** una pide dar por revisado un correo de la otra
- **THEN** recibe «no encontrado» y el correo sigue por revisar

#### Scenario: Apuntar desde un correo de otra familia
- **GIVEN** dos familias con su buzón conectado
- **WHEN** una pide apuntar algo en su agenda desde un correo de la otra
- **THEN** recibe «no encontrado» y no se crea nada

#### Scenario: Regla de otra familia
- **GIVEN** dos familias, y una tiene una regla por remitente
- **WHEN** la otra pide borrarla
- **THEN** recibe «no encontrado» y la regla sigue
