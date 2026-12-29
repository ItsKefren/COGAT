## 5.1
- Cabecera compacta, tarjetas de 25 en 25 y keys sin repetidos.

## 5.0.2
- Historial ya no queda cortado y el buscador tiene más separación.
- Se muestra el estado de GOG.

## 5.0.1
- Primera versión publicada como APK firmado.

## 5.0
- Ahora se llama COGAT, con nuevo logo y licencia GPL-3.0.
- Nuevo identificador y compilación con Gradle.

# Historial de cambios

## 3.1

### Corregido
- **Epic no detectaba los regalos de temporada.** Juegos como *Skull and Bones Deluxe Edition* (regalo de las fiestas) llegan como un tipo de oferta distinto y se descartaban. Ahora se detecta cualquier juego realmente gratis. El enlace de los "juegos misteriosos" abre la página de juegos gratis de Epic.
- **Steam no detectaba ningún juego gratis.** La búsqueda no pedía el formato que la app sabe leer, así que Steam respondía con otro y la lista salía vacía. Ahora se lee bien (por ejemplo *Call of Juarez: Gunslinger*) y con una sola petición en lugar de hasta 30.
- **Steam avisa también la primera vez** que detecta una promoción gratuita (antes se registraba en silencio).
- **Los juegos reclamados desaparecían al terminar la promoción.** Ahora al reclamar se guarda el juego completo.

### Nuevo
- Pestaña **Reclamados**: todos los juegos que marcaste, con su fecha y un botón para quitarlos. Recupera los que ya habías marcado en la versión 3.0 buscándolos en el historial.
- **Aviso de lectura rota**: si Epic o Steam responden con un formato que la app no entiende, el panel lo muestra en rojo ("Formato no reconocido") y, si se repite 3 veces seguidas, llega una notificación (una sola) en el canal "Estado de la app". Antes aparecía "Conectado · 0 promociones" sin avisar.
- **Pruebas automáticas** de los lectores de Epic y Steam (`app/src/test`), con los casos reales que fallaron.

### Mejorado
- Una sola capa de red con reintentos automáticos y errores diferenciados: sin conexión, formato ilegible o error interno de la app (antes todo se mostraba como "error de conexión").
- Lectores de Epic y Steam reescritos como funciones que se pueden probar solas, sin depender de Android.
- Se quitó la advertencia del splash sobre la transición de pantalla.

## 3.0

### Nuevo
- Pestañas **Gratis**, **Ofertas** e **Historial**.
- Filtros por tienda: Todos, Epic y Steam.
- Botón **Marcar como reclamado** en cada juego; los reclamados se atenúan y van al final (se pueden ocultar).
- Sección **Ofertas** con juegos de Steam con gran descuento (mínimo configurable), separada de los juegos gratis.
- **Historial** de promociones gratuitas detectadas (hasta 300).
- Pantalla de **Ajustes**: avisos de Epic y de Steam por separado, aviso de promo próxima activada, recordatorio antes de que termine, avisos de ofertas (apagados por defecto), descuento mínimo, frecuencia en segundo plano y ocultar reclamados.
- **Recordatorio** antes de que termine una promoción de Epic (3, 6, 12 o 24 horas antes).
- **Aviso cuando una promo "próxima" de Epic se activa.**
- **Splash animado** con el nuevo logo (la "G" se dibuja sola) y botón de **Actualizar ahora**.
- Nuevo **ícono** de la app y etiqueta de versión "V 3.0" en el encabezado.
- Tres canales de notificación: juegos gratis, recordatorios y ofertas.

### Mejorado
- El panel ya no parpadea ni vuelve a descargar las portadas: solo se redibuja cuando cambian los datos, y las imágenes se guardan en memoria y se reducen al decodificarlas.
- Tamaños en dp, tarjetas con esquinas redondeadas, portadas horizontales, fechas legibles y hora de la última consulta.
- Las notificaciones tienen ícono propio y abren la oferta en la tienda al tocarlas.
- Si fallan Epic y Steam a la vez, la consulta se reintenta automáticamente.
- Se muestra el precio original tachado de Epic (antes se guardaba el mismo valor como original y final).

### Notas
- Al actualizar desde una versión anterior puede llegar una sola vez un aviso repetido de un juego de Epic que ya estaba activo.

## Versiones anteriores
- Monitor básico de juegos gratis de Epic Games y Steam con notificaciones.
