# Tasks

## 1. Datos

- [x] 1.1 Migración V8 con `menu_comedor`, `menu_dia` y `comedor_hijo`; modelo y repositorios en `comedor`

## 2. Lectura

- [x] 2.1 `menu` en el esquema y las instrucciones de la IA; `Extraccion` con el menú
- [x] 2.2 `ComedorService.guardar` (nombre, cambio puntual, días sin duplicar) llamado desde `ProcesadorCorreo` en la misma transacción; historial; pruebas de «Menú del mes», «Volver a leer el correo del menú» y «Cambia un día»

## 3. Menú de cada hijo

- [x] 3.1 Campo de comedor en la ficha del hijo, validado contra los menús de la familia; pruebas de «Un solo menú», «Menús distintos» y «No come en el cole»

## 4. Dónde se ve

- [x] 4.1 Línea «Comida del cole» en la agenda del inicio (`/familia`) con filtro por hijo y sin contar en el resumen; pruebas de «Comen lo mismo» y «Filtrado por hijo»
- [x] 4.3 Comida plegada en cada día de la agenda de la semana, al pasar el inicio a calendario semanal (change `inicio-preparar-y-semana`)
- [x] 4.2 ~~Tarjeta de los próximos días en el inicio~~: quitada al juntar el inicio con la agenda

## 5. Cierre

- [x] 5.1 `./gradlew build` contra la base de pruebas y `openspec validate menu-del-comedor --strict`
- [x] 5.2 Visto bueno de José Carlos en la app; archivar el change
