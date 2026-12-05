# Design

## Context

Los pendientes se listan con `PendientesService.sinHacer`, por fecha límite, y la agenda con `AgendaService.ocurrencias` entre dos fechas. El inicio tenía bloques aparte (Hoy, Esta semana, Importantes, Tus hijos y Pendientes) que repetían lo mismo de varias formas.

## Decisions

### D1. Lo que falta, en Java
`Plazos.falta` y `Plazos.urgencia` dicen «mañana», «en 3 días» y lo urgente que es una fecha, para no repetir la lógica en las plantillas.

### D2. Tramos por semana natural
Esta semana es de mañana al domingo; la semana que viene, de lunes a domingo siguientes. Es como se habla en casa («esta semana», «la que viene»). En domingo, «Esta semana» queda vacía y lo de mañana ya es la semana que viene.

### D3. La agenda por días vive en `familia`
`pendientes` ya depende de `agenda`; juntar las dos en `agenda` crearía un ciclo. `AgendaPorDias.componer` es un DTO puro. El servicio carga lo de la agenda solo en los diez días y los hechos solo de esos días; los pendientes sin hacer se cargan enteros, para contar los de cada cosa y los de más allá.

### D4. Diez días desde una fecha, no semanas
`?desde=` fija el primer día; los pasos son de diez en diez. Lo vencido y lo importante solo salen cuando se empieza hoy, para no repetirlo al navegar.

### D5. El inicio es la agenda, con lo importante encima
`AgendaPorDiasController` atiende `/familia` y añade el saludo, los avisos del correo y lo importante, que sigue calculando `PanelFamiliaService` (hasta 90 días por delante, de cada serie solo su próxima vez). `/agenda` redirige a `/familia` con los mismos parámetros, para no romper enlaces guardados, y los formularios vuelven al inicio con `RutaAgenda`. El ajuste de días del bloque Pendientes se quita con el bloque; la columna `familia.dias_pendientes_inicio` (V5, ya aplicada en local) queda sin mapear, y la base de datos le da su valor por defecto.

## Risks

- Lo que pasa más allá de los diez días no se cuenta (solo los pendientes): habría que consultar la agenda entera; se ve pasando a los siguientes días.
- Con muchos pendientes vencidos, el inicio crece: se acepta porque lo vencido es justo lo que hay que ver.
- La columna sin uso de V5 queda en la base de datos hasta una migración que la quite.
