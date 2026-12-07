## ADDED Requirements

### Requirement: Historial plegado
En `/conectores` los últimos correos leídos SHALL salir plegados y abrirse solo al pulsar «Últimos correos leídos». Abiertos SHALL verse como la lista de por revisar: una fila por correo con el asunto, la fecha, el remitente, cómo quedó y cuántas cosas se apuntaron. Al pulsar la fila, el correo SHALL abrirse en la ventana con lo apuntado y las notas, sin acciones de revisión, o en su propia página sin JavaScript.

#### Scenario: Historial plegado
- **GIVEN** una familia con el correo «Excursión a la granja» leído y apuntado
- **WHEN** abre `/conectores`
- **THEN** el historial sale plegado y, al desplegarlo, ve la fila del correo con «Apuntado · 1 cosa»

#### Scenario: Ver un correo leído
- **GIVEN** ese mismo correo
- **WHEN** la familia pulsa su fila
- **THEN** se abre una ventana con lo que se apuntó, las notas y «De quién son sus correos», sin «Dar por revisado» ni «Revisar y apuntar»
