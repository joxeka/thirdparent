# Proposal

## Why

Con la agenda por días, lo que hay que preparar solo se veía al bajar hasta el día de su fecha límite. José Carlos lo pidió así:

> No me convence la interfaz, la presentación de la información...me gusta el diseño, pero no lo veo del todo apropiado. Mi idea inicial es ver de un vistazo lo que tengo que preparar, pero como está ahora, hasta que no bajo al día en concreto no lo veo, y me gustaría verlo siempre que entro arriba...mostrando los días que quedan para que llegue el día en el que tiene que estar, y luego ya debajo las citas en la agenda...la tarea que muestre la cita asociada (si es que tiene, y que se pueda navegar hasta ella) y que priorice las cosas que hacen falta antes...no se dame una nueva propuesta, se que te estoy haciendo cambiar todo varias veces pero necesito encontrar lo que busco

Sobre la propuesta, añadió:

> La agenda que se muestre como un calendario semanal

Y la aprobó con capturas:

> Me convence,

## What Changes

- **Lo que hay que preparar, arriba y entero:** todos los pendientes sin hacer, sin límite de días, primero lo que vence antes. Cada fila dice cuántos días quedan («3 días tarde», «Hoy», «1 día»), qué es, de quién, la fecha límite y, si tiene, la cita con su fecha y un enlace a ella. Lo hecho hace poco va plegado debajo. Concreta lo que no decía: el orden dentro del mismo día (primero lo importante) y lo hecho hace poco (de los últimos siete días a los próximos sesenta).
- **La agenda como calendario semanal:** debajo, de lunes a domingo, con las citas de cada día, lo que hay que preparar para cada una y el comedor plegado; pasos a la semana anterior, la siguiente y la actual.
- **Fuera:** los dos carriles por días, los tramos, los diez días, el bloque «Corre prisa» y la elección de carril. `/pendientes` lleva a lo que hay que preparar del inicio.
- Tras apuntar una cita se vuelve a la semana donde cae; tras apuntar algo que preparar, al inicio.

## Capabilities

### Modified Capabilities

- `agenda`: el inicio pasa a ser la lista de lo que hay que preparar y el calendario semanal.
- `pendientes`: dónde se ven y adónde se vuelve.
- `panel-familia`: qué enseña el inicio y en qué orden.

## Impact

- Inicio (`/familia`), su controlador y servicio; vuelta tras apuntar; estilos.
- El change abierto `menu-del-comedor` se ajusta: la comida del cole va plegada en cada día del calendario.
