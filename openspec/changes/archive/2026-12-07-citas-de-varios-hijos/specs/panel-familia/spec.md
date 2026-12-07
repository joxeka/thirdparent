## MODIFIED Requirements

### Requirement: Cada hijo, distinguible
Cada cosa del panel SHALL mostrar el nombre y el color de cada hijo al que pertenece, o «Familia» si es de todos. El color MUST NOT ser la única forma de saber de quién es. Una cita de dos o más hijos SHALL llevar el borde en rayas diagonales anchas con el color de cada hijo, por orden, en el calendario de la semana y en la ventana de detalle; una cita de un solo hijo lleva el borde liso de su color.

#### Scenario: Cosa de dos hijos
- **GIVEN** un cumpleaños apuntado para Lucía y Mario
- **WHEN** aparece en el panel
- **THEN** lleva los nombres de los dos, cada uno con su color

#### Scenario: Cita de varios hijos
- **GIVEN** un cumpleaños apuntado para Lucía, coral, y Mario, azul, y la natación de Mario
- **WHEN** aparecen en el calendario de la semana o se abre el cumpleaños en la ventana de detalle
- **THEN** el cumpleaños lleva el borde en rayas coral y azul
- **AND** la natación lleva el borde liso azul
