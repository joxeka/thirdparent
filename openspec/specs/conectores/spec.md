# conectores Specification

## Purpose

Fija dónde ve y gestiona la familia sus conexiones con servicios de fuera (de momento, el correo del cole): una página con una sección por conector. Lo que hace cada conector pertenece a su propia spec.

## Requirements

### Requirement: Una página con una sección por conector
Las conexiones de la familia con servicios de fuera SHALL reunirse en `/conectores`, que el menú SHALL llamar «Conectores». Cada conector SHALL tener su propia sección con su título; de momento la única sección es «Correo».

#### Scenario: Correo como sección
- **GIVEN** una familia con sesión iniciada
- **WHEN** abre «Conectores» desde el menú
- **THEN** ve la página «Conectores» con la sección «Correo» y, dentro de ella, la conexión del correo del cole

### Requirement: Dirección antigua del correo
La dirección `/correo` SHALL seguir funcionando y MUST llevar a `/conectores`.

#### Scenario: Dirección antigua del correo
- **GIVEN** una familia con un enlace guardado a `/correo`
- **WHEN** lo abre
- **THEN** llega a `/conectores`

### Requirement: Solo con sesión
`/conectores` MUST pedir entrar a quien no tenga sesión iniciada.

#### Scenario: Solo con sesión
- **WHEN** alguien sin sesión abre `/conectores`
- **THEN** se le lleva a la página de entrar
