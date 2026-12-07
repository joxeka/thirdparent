## ADDED Requirements

### Requirement: Revisión en lista
En `/conectores` los correos por revisar SHALL salir en una lista compacta: una fila por correo con el asunto, la fecha, el primer motivo, cuántas cosas quedan por apuntar y el botón «Dar por revisado». Al pulsar la fila, el correo entero SHALL abrirse en una ventana, o en su propia página sin JavaScript. Los textos largos MUST NOT salirse de la fila ni de la ventana.

#### Scenario: Correos por revisar en una lista
- **GIVEN** un correo por revisar «Función de Navidad» al que le falta la fecha de «Disfraz de pastor»
- **WHEN** la familia abre `/conectores`
- **THEN** ve una fila con el asunto, el motivo y «1 por apuntar», y puede darlo por revisado desde la propia fila

#### Scenario: Ver un correo por revisar
- **GIVEN** ese mismo correo
- **WHEN** la familia pulsa en la fila
- **THEN** se abre una ventana con los motivos, el remitente, «Ver en Gmail», «Revisar y apuntar» para «Disfraz de pastor», volver a leer y «Dar por revisado», que cierra la ventana y actualiza la lista
