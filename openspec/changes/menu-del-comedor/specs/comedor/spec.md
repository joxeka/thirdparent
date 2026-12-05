# Spec Delta

## Purpose

Fija cómo ThirdParent guarda los menús del comedor que manda el cole, qué menú come cada hijo y dónde se ve lo que come cada uno cada día, para planear las cenas. Cómo se leen los correos pertenece a la spec del correo del cole.

## ADDED Requirements

### Requirement: Menú desde el correo
Cuando un correo del cole trae el menú del comedor, ThirdParent SHALL guardar de cada día que trae el primero, el segundo y el postre, como menú de la familia con el nombre que le da el cole, o «General» si no le da ninguno. Los platos MUST NOT apuntarse como cosas de la agenda ni como pendientes. El historial del correo SHALL indicar el menú y cuántos días se han guardado.

#### Scenario: Menú del mes
- **GIVEN** una familia sin menús
- **WHEN** se procesa el correo «Menú Diciembre 2026 y Alergias», cuyo PDF trae el menú de 15 días lectivos
- **THEN** la familia tiene el menú «General» con esos 15 días, no se crea nada en la agenda y el historial dice que se ha guardado el menú

#### Scenario: Volver a leer el correo del menú
- **GIVEN** el menú de diciembre ya guardado
- **WHEN** se vuelve a procesar el mismo correo
- **THEN** cada día sigue apareciendo una sola vez

### Requirement: Cambio puntual
Un correo que cambia el menú de algunos días SHALL sustituir solo esos días. Si su menú no se reconoce por el nombre y la familia tiene un solo menú, SHALL aplicarse a ese.

#### Scenario: Cambia un día
- **GIVEN** el menú «General» con lentejas de primero el 10 de diciembre
- **WHEN** se procesa un correo que cambia el primero del 10 de diciembre por crema de calabaza
- **THEN** el 10 de diciembre tiene crema de calabaza y el resto de días no cambia

### Requirement: Menú de cada hijo
En la ficha de cada hijo SHALL poder elegirse su menú: «El que mande el cole», uno de los menús de la familia o «No come en el cole». Por defecto MUST ser «El que mande el cole», que equivale al único menú de la familia o, si tiene varios, al llamado «General». Un menú de otra familia MUST NOT aceptarse.

#### Scenario: Un solo menú
- **GIVEN** una familia con el menú «General» y dos hijos que no han elegido menú
- **WHEN** se ve lo que comen
- **THEN** los dos comen el menú «General»

#### Scenario: Menús distintos
- **GIVEN** una familia con los menús «General» y «Sólido»
- **WHEN** elige «Sólido» para Antonio
- **THEN** Antonio come el menú «Sólido» y su hermana, que no ha elegido, el «General»

#### Scenario: No come en el cole
- **WHEN** la familia elige «No come en el cole» para Blanca
- **THEN** la comida del cole no se enseña para Blanca

### Requirement: Comida del cole en la agenda
En la agenda por días del inicio (`/familia`), cada día con menú para algún hijo que come en el cole SHALL llevar, al principio de lo que pasa, una línea «Comida del cole» con sus platos. Los hijos que comen lo mismo SHALL compartir una línea; con menús distintos, SHALL salir una línea por menú con los hijos que lo comen. Un día solo con la comida SHALL salir igualmente, sin contar en el resumen.

#### Scenario: Comen lo mismo
- **GIVEN** Blanca y Antonio comen el menú «General», que el 9 de diciembre trae macarrones, merluza y fruta
- **WHEN** la familia abre el inicio ese día
- **THEN** el 9 de diciembre sale una sola línea «Comida del cole» con macarrones, merluza y fruta

### Requirement: Filtros de la comida del cole
El filtro por hijo de la agenda SHALL aplicarse también a la comida del cole, y viendo solo lo que hay que preparar MUST NOT salir.

#### Scenario: Filtrado por hijo
- **GIVEN** Antonio come el menú «Sólido» y Blanca el «General»
- **WHEN** la familia ve el inicio solo de Blanca
- **THEN** la comida del cole de cada día es la del menú «General»
