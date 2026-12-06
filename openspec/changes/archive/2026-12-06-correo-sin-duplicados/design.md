# Design

## Context

La lectura y la creación desde correos están en la spec `correo-del-cole`. Su design original (D6, archivado el 5 de diciembre de 2026) descartó enviar a la IA lo ya apuntado para no sacar más datos de la familia. José Carlos ha decidido lo contrario, incluido lo apuntado a mano (ver `proposal.md`).

## Decisions

### D1. Qué se envía de lo ya apuntado
Antes de llamar a la IA se reúnen las cosas de la agenda y los pendientes sin hacer de la familia entre hoy y 120 días después: hasta 60 de la agenda y 40 pendientes, los más cercanos. Una serie que se repite va una sola vez, con su primer día del plazo y la indicación de que se repite. De cada una se envía una línea: referencia, clase, tipo, fecha (o fecha límite), horas, título e hijos. Las referencias son posiciones (`A1`, `A2`… y `P1`, `P2`…), no identificadores de la base de datos; el servidor guarda a qué cosa corresponde cada una.

Alternativa descartada: enviar solo lo que vino de correos. José Carlos quiere que se reconozca también lo apuntado a mano.

### D2. La decisión de la IA
Cada cosa de la respuesta lleva `decision` (`nueva`, `ya_estaba`, `cambia` o `cancela`) y `apuntada` (la referencia, o null si es nueva). El servidor no se fía a ciegas:
- Una referencia que no existe o es de otra clase se trata como `nueva` y pasa por la comparación de respaldo (D4).
- `ya_estaba`: no se crea nada; el historial dice «ya estaba apuntado». Si es una cosa de la agenda que no se repite, los pendientes del correo ligados a ella se ligan a la que ya existía.
- `cambia`: D3.
- `cancela`: no se borra nada; el correo queda por revisar con «El cole avisa de que se cancela «…» (fecha). Bórralo si es así.».

### D3. Cambios
De la cosa ya apuntada se cambian solo la fecha y, si el correo da hora de inicio, las horas; en un pendiente, solo la fecha límite. Título, tipo, notas, hijos y material se quedan como estaban, porque la familia puede haberlos corregido. Si la nueva fecha ya ha pasado, se trata como algo pasado. Si no cambia nada, cuenta como «ya estaba». Si es una serie, queda por revisar. El historial lo cuenta entre lo apuntado: «Excursión al Planetario: ahora el 15 de diciembre» y el correo queda como apuntado. No hace falta un estado nuevo del correo.

Un pendiente cuya fecha límite pasara de la cosa a la que está ligado se desliga, como en el alta.

### D4. Comparación de respaldo
Si la IA dice `nueva` (o su referencia no vale), se sigue comparando con lo que hay en esa misma fecha antes de crear, con la misma heurística de títulos de siempre pero sin exigir el mismo tipo, porque la IA no siempre elige el mismo. Cubre que la IA se equivoque y lo apuntado más allá del plazo de D1.

## Risks

- Si la IA confunde dos cosas distintas del mismo día, una se queda sin apuntar: el historial dice qué cosa «ya estaba», y desde la revisión se puede apuntar a mano.
- La petición crece con lo apuntado (unas pocas líneas por cosa), acotado por los máximos de D1.
