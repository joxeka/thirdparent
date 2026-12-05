# Spec Delta

## Purpose

Fija qué es una cosa de la agenda de la familia (una cita, algo del cole, una actividad, un cumpleaños, un trámite), para quién es y cómo se repiten las actividades semanales. Cómo se ve en la home pertenece a la spec del panel de la familia.

## ADDED Requirements

### Requirement: Datos de una cosa de la agenda
Cada cosa de la agenda SHALL tener un título de 1 a 100 caracteres, un tipo, una fecha, para quién es y, de forma opcional, hora de inicio, hora de fin y notas de hasta 1000 caracteres. Los tipos MUST ser: médico, cole, extraescolar, cumpleaños, trámite o pago, y otro. Sin hora de inicio SHALL considerarse de todo el día, y la hora de fin, si se da, MUST ser posterior a la de inicio.

#### Scenario: Cita con hora
- **WHEN** se apunta «Pediatra: revisión de los 6 años», tipo médico, el 14 de diciembre a las 17:00, para Lucía
- **THEN** aparece ese día a las 17:00 con el nombre y el color de Lucía

#### Scenario: Hora de fin anterior
- **WHEN** se apunta algo de 18:00 a 17:00
- **THEN** no se guarda y vuelve al formulario con el aviso de la hora de fin

### Requirement: Para quién es
Una cosa de la agenda SHALL ser de uno o varios hijos de la familia o de toda la familia. Si no se elige ningún hijo, SHALL ser de toda la familia.

#### Scenario: Cosa de la familia
- **WHEN** se apunta «Último día de cole» sin elegir ningún hijo
- **THEN** aparece como «Familia»

### Requirement: Actividades semanales
Una cosa de la agenda SHALL poder repetirse cada semana en los días elegidos, desde su fecha y, si se indica, hasta una fecha de fin. SHALL aparecer en cada día elegido de ese periodo con los mismos datos, y editarla o borrarla SHALL afectar a toda la serie.

#### Scenario: Natación dos días
- **GIVEN** «Natación», martes y jueves a las 17:30, para Mario, desde el 1 de diciembre y hasta el 18 de diciembre
- **WHEN** la familia mira la semana del 14 al 20 de diciembre
- **THEN** natación aparece el martes 15 y el jueves 17, y no aparece el martes 22

### Requirement: Agenda por semanas
La agenda en `/agenda` SHALL mostrar una semana de lunes a domingo, empezando por la actual, con un paso a la semana anterior y a la siguiente. Dentro de cada día SHALL ir primero lo de todo el día y después lo demás por hora.

#### Scenario: Semana siguiente
- **WHEN** la familia abre `/agenda` y pasa a la semana siguiente
- **THEN** ve los siete días de esa semana con sus cosas
