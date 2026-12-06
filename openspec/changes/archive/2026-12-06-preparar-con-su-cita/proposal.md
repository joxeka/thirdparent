# Proposal

## Why

La IA crea citas y pendientes a partir de los correos del cole, y muchos pendientes van ligados a una cita (la autorización de una excursión, el disfraz de una función). En el inicio, cada pendiente solo dice «Para: …» en letra pequeña, sin la fecha de la cita, y la cita solo dice cuántas cosas hay que preparar, no cuáles. Además, el color de Lucía (coral) se confunde con el rojo de lo vencido, así que lo urgente no destaca.

José Carlos lo pidió así:

> No me es facil identificar a que cita corresponde o a que evento lo que tengo que preparar. Dale una vuelta para que sea fail identificar de un vistazo. Además debería poder ver lo que corre más pria porque llega el día...

## What Changes

- **Lo que corre prisa, primero:** cuando la agenda del inicio empieza hoy, encima de todo sale un bloque con los pendientes sin hacer vencidos o que vencen hoy, mañana o pasado, ordenados por fecha límite, cada uno con su aviso de plazo en palabras, su cita, de quién es y su casilla de hecho. Sin ninguno, el bloque no sale. Concreta la petición: el umbral de dos días y que el bloque no salga vacío no lo decía.
- **Cada pendiente, con su cita:** en la agenda, un pendiente ligado enseña un recuadro con el título de la cita y su fecha, que lleva a la cita.
- **Aviso de plazo en el pendiente:** los pendientes vencidos o que vencen en dos días o menos dicen en la propia nota cuánto queda («Vence mañana», «Vencido hace 2 días»), con texto e icono, no solo con color.
- **La cita, con lo que hay que preparar:** en el carril de lo que pasa, una cita enseña la lista de sus pendientes sin hacer, con su fecha límite, en lugar de solo cuántos son.
- En Importante, un pendiente ligado dice también para qué cita es.

## Capabilities

### Modified Capabilities

- `agenda`: bloque de lo que corre prisa; la cita enseña sus pendientes; el pendiente enseña su cita con fecha y su aviso de plazo.
- `pendientes`: lo que muestra un pendiente ligado (título y fecha de la cita).

## Impact

- Vista del inicio (`/familia`) y sus estilos; datos de la vista de un pendiente (fecha de la cita).
- Sin cambios de esquema ni de rutas.
