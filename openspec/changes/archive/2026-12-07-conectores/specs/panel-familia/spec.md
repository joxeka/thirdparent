## MODIFIED Requirements

### Requirement: Avisos del correo
Si la familia tiene correos por revisar o su conexión de correo está caída, el panel SHALL avisarlo arriba con un enlace a `/conectores`. Sin nada de eso, MUST NOT mostrar ningún aviso del correo.

#### Scenario: Correos por revisar
- **GIVEN** una familia con dos correos por revisar
- **WHEN** abre el panel
- **THEN** ve un aviso de dos correos por revisar con el enlace a `/conectores`

#### Scenario: Conexión caída
- **GIVEN** una familia cuya conexión de correo está caída
- **WHEN** abre el panel
- **THEN** ve un aviso de que el correo ha dejado de leerse, con el enlace a `/conectores`
