# Tasks

Petición de José Carlos (5-12-2026), con sus palabras: «revisar y corregir el cumplimiento de WCAG 2.1/2.2 AA (contraste, incluidos los colores de los hijos, teclado, foco, etiquetas, no depender solo del color…)» y «el ejemplo de la portada no se parece en nada a la app real: rehazlo para que se parezca a la Agenda actual».

Lo que concreta este change sin que la petición lo diga:
- La recarga sola de `/correo` mientras se lee se cambia por un aviso al terminar, porque una página que se recarga cada 10 segundos incumple WCAG 2.2.1.
- El ejemplo de la portada enseña dos días con su comida del cole, una cita y algo que preparar en cada uno.

## 1. Accesibilidad

- [x] 1.1 Auditoría con axe-core (WCAG 2.0/2.1/2.2 A y AA) de `/`, `/login`, `/registro`, `/familia`, `/hijos`, formularios, `/correo` y ajustes, a 1280 y 375 px; recorrido con Tab y reflow a 320 px
- [x] 1.2 Tono fuerte de cada color de hijo (≥ 3:1 contra papel y cartulina) para el punto, la franja de las citas y el borde punteado de lo que hay que preparar
- [x] 1.3 Estado actual de «Todo / Lo que pasa / Lo que preparar» con borde de tinta, no solo con un fondo más claro; nombre del hijo legible en el filtro activo
- [x] 1.4 Objetivos de al menos 24 px en los enlaces pequeños de la agenda; carriles con nombre para el lector de pantalla; botón de hecho con la misma etiqueta y su estado pulsado
- [x] 1.5 Reflow a 320 px: campos en una columna, botones que parten línea y la dirección larga de la ayuda del correo
- [x] 1.6 Errores de formulario asociados a su campo (`aria-invalid` y `aria-describedby`) y aviso en los enlaces que abren otra pestaña
- [x] 1.7 Pestañas de etapas sin romper la lista
- [x] 1.8 `/correo` sin recarga sola: aviso al terminar en una región de estado; prueba de «Leyendo»

## 2. Portada

- [x] 2.1 Ejemplo de la primera pantalla con las piezas de la agenda real; prueba de «Agenda de ejemplo» y «Ejemplo con lector de pantalla»

- [x] 2.2 Quitar la sección de Salud de la portada, su enlace en la barra y las menciones a la salud en la entradilla y la descripción. José Carlos: «De la portada quita lo de la Salud, de momento no vamos a registrar ese tipo de datos».

- [x] 2.3 Quitar la sección de preguntas y su enlace, y cambiar la frase final por una que anime a registrarse. José Carlos: «Quita la sección de preguntas, y la frase empieza por lo que más pesa hoy no me gusta, pon otra que anime a registrarse».
- [x] 2.4 Fondo de cuaderno de puntos sobre papel crema (opción C que eligió entre cinco).

## 3. Tipografía

- [x] 3.0 Lexend alojada en la propia web (woff2 latín y latín extendido, licencia OFL), en lugar de Chillax desde Fontshare. José Carlos: «Entre las fuentes, me quedo con Lexend».

## 4. Cierre

- [x] 4.1 `./gradlew test --tests '*Test'`, nueva pasada de axe y capturas; `openspec validate accesibilidad-y-portada --strict`
