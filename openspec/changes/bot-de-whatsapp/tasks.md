# Tasks

Petición, literal: «la 1, 2 (sólo whatsApp), y la 5» y, tras el estudio, «Vamos a explorar la opción Whatsapp».

## 0. Antes de empezar (propietario)

- [ ] 0.1 Aprobar esta propuesta y responder las preguntas abiertas de design.md
- [ ] 0.2 Alta en Meta, pasos 1 a 6 de D10, y número dedicado
- [ ] 0.3 Decidir dónde se despliega la app con URL pública (o túnel mientras tanto)

## 1. Base

- [ ] 1.1 Migración nueva: `whatsapp_movil`, `whatsapp_codigo`, `whatsapp_entrante` y columna `origen` en `correo_leido`; la app arranca con `ddl-auto: validate`
- [ ] 1.2 `WhatsappAjustes` y variables en `.env.example` (sin valores); función desactivada si faltan; prueba de «Sin WhatsApp configurado»
- [ ] 1.3 Cliente de la Graph API con `RestClient` (enviar texto, enviar plantilla, descargar medio) y su doble de pruebas

## 2. Webhook

- [ ] 2.1 `GET` y `POST /webhook/whatsapp` con verificación y firma en tiempo constante, excepción de CSRF solo en esa ruta; pruebas MockMvc de «Firma falsa» y de la verificación
- [ ] 2.2 Guardado de mensajes con deduplicación por `wamid`; prueba de «Mensaje repetido» con cuerpos grabados

## 3. Vinculación

- [ ] 3.1 Códigos de un solo uso con caducidad configurada y enlace `wa.me`; pruebas de «Vincular el móvil» y «Código caducado»
- [ ] 3.2 Móviles en `/familia/ajustes`: aviso previo, nombre, desvincular; pruebas de «Qué pasa con los mensajes», «Dos padres», «Desvincular» y «Móvil de otra familia»

## 4. Avisos

- [ ] 4.1 Tarea programada que junta mensajes por móvil tras la espera (D4), descarga medios y crea el `CorreoEntrante` (D5); pruebas de «Texto y fotos seguidos» y «Nota de voz»
- [ ] 4.2 Procesado con `ProcesadorCorreo`, borrado del contenido y límite diario; pruebas de «Foto de una circular en papel» y «Límite superado»
- [ ] 4.3 Respuesta (D6) y móviles no vinculados; pruebas de «Resumen», «Pregunta al bot» y «Desconocido»
- [ ] 4.4 Historial de `/correo` con origen WhatsApp; prueba de «Aviso de WhatsApp por revisar»

## 5. Recordatorios (fase 2)

- [ ] 5.1 Plantilla `recordatorio_preparar` aprobada en Meta (propietario)
- [ ] 5.2 Activación y hora por móvil, envío programado y desactivación si WhatsApp rechaza; pruebas de «Algo que preparar» y «Nada que preparar»

## 6. Cierre

- [ ] 6.1 Tabla de paquetes de AGENTS.md con `whatsapp`; `./gradlew build`; `openspec validate --strict`; archivar el change
