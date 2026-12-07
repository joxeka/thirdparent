## ADDED Requirements

### Requirement: Ventana de ejemplo
Como el inicio de la familia, pulsar una cosa del ejemplo de la primera pantalla SHALL abrir una ventana de detalle de ejemplo con datos inventados, con lo ligado al lado, que el visitante MUST poder cerrar.

#### Scenario: Ventana de ejemplo
- **GIVEN** un visitante en `/`
- **WHEN** pulsa el «Disfraz de pastor» del ejemplo
- **THEN** se abre una ventana de ejemplo con el disfraz a la izquierda y su función a la derecha, y la puede cerrar
