# Spec Delta

## MODIFIED Requirements

### Requirement: Datos de un hijo
De cada hijo SHALL guardarse su nombre, su fecha de nacimiento, su color y, si la familia quiere, sus pistas para reconocer sus correos. El nombre MUST tener entre 1 y 40 caracteres sin contar los espacios de los extremos, y la fecha de nacimiento MUST NOT ser posterior a hoy. Si algo falla, SHALL volver al formulario con un aviso junto al campo y lo ya escrito.

#### Scenario: Alta de un hijo
- **GIVEN** una familia sin hijos
- **WHEN** añade a «Lucía», nacida el 3 de marzo de 2020, con el color coral
- **THEN** Lucía aparece en sus hijos con el color coral

#### Scenario: Fecha de nacimiento futura
- **WHEN** alguien añade un hijo con una fecha de nacimiento posterior a hoy
- **THEN** no se guarda y vuelve al formulario con el aviso de la fecha

## ADDED Requirements

### Requirement: Pistas para reconocer sus correos
Cada hijo SHALL poder tener, todas opcionales, cuatro pistas: curso y clase (hasta 60 caracteres), tutor o tutora (hasta 100), extraescolares y actividades (hasta 200) y otra pista libre (hasta 200). El formulario SHALL avisar de que se envían al servicio de IA al leer los correos y de que no se escriban datos sensibles, como la religión o la salud.

#### Scenario: Pistas de Lucía
- **GIVEN** Lucía, sin pistas
- **WHEN** la familia pone «3º B de Primaria» como curso y «Ana Ruiz» como tutora y guarda
- **THEN** la ficha de Lucía guarda las dos pistas y las demás siguen vacías
