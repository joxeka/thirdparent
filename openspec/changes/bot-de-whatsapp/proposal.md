# Proposal

## Why

Muchos avisos del cole no llegan por correo: llegan al grupo de WhatsApp de la clase o en papel, en la mochila. Hoy hay que pasarlos a mano a la agenda. José Carlos pidió estudiar:

> la 1, 2 (sólo whatsApp), y la 5

donde la 2 era un bot de WhatsApp para reenviar mensajes o fotos de circulares en papel y que la IA los apunte, y mandar recordatorios. Tras leer el estudio, pidió:

> Vamos a explorar la opción Whatsapp

Este change concreta esa exploración. Es una propuesta: nada se implementa hasta que él la apruebe.

## What Changes

- Un número de WhatsApp de ThirdParent, conectado a la WhatsApp Cloud API de Meta, que la familia guarda como contacto.
- Cada familia vincula uno o varios móviles (por ejemplo, los de los dos padres) desde `/familia/ajustes`, enviando al número de ThirdParent un código que le muestra la web. Así se demuestra que el móvil es suyo sin que ThirdParent envíe nada de pago.
- Lo que un móvil vinculado reenvía o escribe al número (texto, fotos de circulares y PDF) se trata como un aviso más: pasa por la misma IA y las mismas reglas que un correo del cole, crea solo lo que se deduce y queda en el historial de `/correo`.
- ThirdParent contesta por WhatsApp con un resumen de lo apuntado y de lo que queda por revisar, con el enlace a `/correo`.
- Fase 2: recordatorios de lo que hay que preparar, a la hora que elija la familia, solo a los móviles que los activen, con una plantilla de utilidad aprobada por Meta.
- Fuera de alcance: notas de voz, vídeos, grupos de WhatsApp (el bot no se añade a grupos), preguntas libres al bot y cualquier otra mensajería (Telegram, SMS).

Concreciones que la petición no decía: la vinculación por código, que varios móviles puedan ser de la misma familia, que los avisos de WhatsApp compartan historial con los correos, que los mensajes seguidos de un mismo móvil se junten en un solo aviso y que los recordatorios sean opcionales por móvil.

## Capabilities

### New Capabilities
- `whatsapp`: vinculación de móviles, recepción de avisos por WhatsApp, respuesta y recordatorios.

### Modified Capabilities
- `correo-del-cole`: el historial y la revisión de `/correo` incluyen también los avisos llegados por WhatsApp.
- `acceso`: la ruta pública del webhook de WhatsApp, autenticada por firma, y los móviles vinculados como dato de cada familia.

## Impact

- Paquete nuevo `es.thirdparent.whatsapp`; reutiliza `ProcesadorCorreo` sin cambiar su lógica.
- Migración nueva de Flyway: móviles vinculados, avisos de WhatsApp pendientes de procesar y el origen de cada entrada del historial.
- Variables de entorno nuevas (token, secreto de la app, token de verificación e identificador del número de Meta).
- Requiere una URL pública con HTTPS para el webhook: un túnel en desarrollo y un despliegue para el uso real.
- Coste en Meta (precios oficiales desde el 1 de octubre de 2026): las respuestas cuentan como mensajes de servicio, con 1.000 gratis al mes por número; cada recordatorio es un mensaje de utilidad de pago.
- Sin dependencias nuevas: la Cloud API se llama con `RestClient`, como la IA.
