## MODIFIED Requirements

### Requirement: Lectura en curso
Mientras se leen los correos de la familia, `/correo` SHALL indicarlo y avisar cuando la lectura termine, con un enlace para ver el resultado. La página MUST NOT recargarse sola.

#### Scenario: Leyendo
- **GIVEN** una lectura en curso
- **WHEN** la familia abre `/correo`
- **THEN** ve que se está leyendo y la página no se recarga sola

#### Scenario: Termina la lectura con la página abierta
- **GIVEN** la familia en `/correo` durante una lectura
- **WHEN** la lectura termina
- **THEN** la página avisa de que ha terminado, con un enlace para ver lo apuntado, sin recargarse
