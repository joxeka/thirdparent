# hijos Specification

## Purpose

Fija qué se guarda de cada hijo de una familia, cómo se le distingue con su color y qué pasa al darlo de baja. Lo que se apunta para cada hijo pertenece a las specs de agenda y pendientes.

## Requirements

### Requirement: Datos de un hijo
De cada hijo SHALL guardarse su nombre, su fecha de nacimiento, su color y, si la familia quiere, sus pistas para reconocer sus correos. El nombre MUST tener entre 1 y 40 caracteres sin contar los espacios de los extremos, y la fecha de nacimiento MUST NOT ser posterior a hoy. Si algo falla, SHALL volver al formulario con un aviso junto al campo y lo ya escrito.

#### Scenario: Alta de un hijo
- **GIVEN** una familia sin hijos
- **WHEN** añade a «Lucía», nacida el 3 de marzo de 2020, con el color coral
- **THEN** Lucía aparece en sus hijos con el color coral

#### Scenario: Fecha de nacimiento futura
- **WHEN** alguien añade un hijo con una fecha de nacimiento posterior a hoy
- **THEN** no se guarda y vuelve al formulario con el aviso de la fecha

### Requirement: Color de cada hijo
El color SHALL elegirse de una paleta fija de seis: coral, naranja, pera, menta, azul y lila. Un color que ya tiene un hermano MUST NOT ofrecerse ni aceptarse, salvo que los seis estén ya en uso. El color se puede cambiar en cualquier momento.

#### Scenario: Color de un hermano
- **GIVEN** una familia en la que Mario tiene el color azul
- **WHEN** se añade a Lucía
- **THEN** el azul no se puede elegir para ella

### Requirement: Edad
La edad de cada hijo SHALL mostrarse calculada a partir de su fecha de nacimiento en la zona horaria de Madrid: en meses por debajo de los dos años y en años a partir de ahí.

#### Scenario: Bebé
- **GIVEN** un hijo nacido hace 14 meses
- **WHEN** la familia ve a sus hijos
- **THEN** su edad aparece como «14 meses»

### Requirement: Baja de un hijo
Dar de baja a un hijo MUST pedir confirmación. Al confirmarla SHALL borrarse el hijo y lo que estaba apuntado solo para él; lo que compartía con hermanos SHALL quedarse para ellos.

#### Scenario: Cosa compartida
- **GIVEN** un cumpleaños apuntado para Lucía y Mario
- **WHEN** se da de baja a Mario
- **THEN** el cumpleaños sigue apuntado para Lucía

### Requirement: Pistas para reconocer sus correos
Cada hijo SHALL poder tener, todas opcionales, cuatro pistas: curso y clase (hasta 60 caracteres), tutor o tutora (hasta 100), extraescolares y actividades (hasta 200) y otra pista libre (hasta 200). El formulario SHALL avisar de que se envían al servicio de IA al leer los correos y de que no se escriban datos sensibles, como la religión o la salud.

#### Scenario: Pistas de Lucía
- **GIVEN** Lucía, sin pistas
- **WHEN** la familia pone «3º B de Primaria» como curso y «Ana Ruiz» como tutora y guarda
- **THEN** la ficha de Lucía guarda las dos pistas y las demás siguen vacías
