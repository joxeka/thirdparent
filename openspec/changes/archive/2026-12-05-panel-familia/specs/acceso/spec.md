# Spec Delta

## ADDED Requirements

### Requirement: Datos de cada familia
Los hijos, la agenda y los pendientes de una familia MUST verse y cambiarse solo por las personas de esa familia. Pedir o cambiar un dato de otra familia SHALL responder como si no existiera, sin revelar que existe.

#### Scenario: Pendiente de otra familia
- **GIVEN** dos familias, cada una con su sesión
- **WHEN** una pide editar un pendiente de la otra
- **THEN** recibe «no encontrado» y el pendiente no cambia
