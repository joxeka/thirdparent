# Proposal

## Why

El cole manda cada mes, a finales del anterior, el menú del comedor del mes siguiente («Menú Noviembre 2026 y Alergias»), con el PDF enlazado desde Alexia. Hoy ThirdParent no hace nada con él. José Carlos lo pidió así:

> Por cierto, cada mes nos mandan el menú...no lo encontraste en los correos? sería bueno añadir lo que come cada uno ese día para tenerlo en cuenta para las cenas

Y sobre la propuesta (cada hijo con su menú, línea «Comida del cole» en la agenda y franja de los próximos días en el inicio):

> si todos los días, me encaja verlo así, sino ya lo cambiaremos al verlo

Hasta el curso 2024-25 el cole mandaba dos menús al mes, el normal y el «SÓLIDO»; ahora manda uno general y, a veces, un «Cambio puntual en el menú». Por eso cada hijo puede tener un menú distinto.

## What Changes

- **Menú desde el correo:** al leer un correo del cole, la IA reconoce si trae el menú del comedor y saca, de cada día, el primero, el segundo y el postre. Se guarda como menú de la familia, con su nombre (General, Sólido…), sin apuntar nada en la agenda. Un cambio puntual corrige solo sus días. Es la misma llamada a la IA de cada correo: no cuesta una llamada más.
- **Menú de cada hijo:** en la ficha de cada hijo se elige su menú: «El que mande el cole» (si solo hay uno), uno concreto o «No come en el cole».
- **Agenda del inicio (`/familia`):** cada día con menú lleva, en lo que pasa, una línea «Comida del cole» con los platos. Si los hijos comen lo mismo, una sola línea; si no, una por menú, con los hijos que lo comen. La tarjeta aparte de los próximos 5 días que se propuso se quitó al juntar el inicio con la agenda, porque repetía esa línea.

Concreta cosas que la petición no decía:
- que se come en el cole todos los días que trae el menú (no hay días por hijo, porque los suyos se quedan todos los días);
- que un menú sin nombre se llama «General», y que un cambio puntual va al menú único de la familia si solo tiene uno;
- que las alergias del PDF y las sugerencias de cena quedan fuera;
- que los días con solo la comida del cole también salen en la agenda, pero no cuentan en el resumen.

## Capabilities

### New Capabilities
- `comedor`: menús del comedor leídos de los correos, menú de cada hijo y dónde se ve lo que come cada uno.

### Modified Capabilities
Ninguna. La lectura de correos, la agenda y el inicio no cambian sus reglas: el menú es una cosa más que se saca de la misma lectura y se enseña en las mismas páginas.

## Impact

- Migración nueva con los menús, sus días y la elección de cada hijo.
- Paquete `comedor`; cambios en el procesado de correos (esquema e instrucciones de la IA), la ficha del hijo y la agenda por días del inicio.
