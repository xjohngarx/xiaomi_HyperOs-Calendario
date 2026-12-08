# Calendario Widget (estilo HyperOS)

Widget 2×2 redimensionable para Android que lee los eventos del **Calendario de Xiaomi** y lo abre al pulsarlo. Pensado para el Xiaomi 17 Ultra.

## Qué hace

- **Vista diaria**: día de la semana, fecha grande y la lista de eventos de hoy (con «Ahora · hasta 11:00» en el evento en curso).
- **Vista semanal**: «SEMANA 50», el rango de días, una fila L-M-X-J-V-S-D con el día de hoy marcado y puntos en los días con eventos, y la lista de la semana.
- **Cambio rápido**: toca la píldora «Hoy / Semana» del widget para cambiar de vista. Cada widget recuerda su vista, así que puedes tener uno diario y otro semanal.
- **Al pulsar**: la cabecera abre el Calendario de Xiaomi en hoy, un día de la fila abre ese día y un evento abre el evento.
- **Redimensionable**: empieza en 2×2 y puedes estirarlo; la lista se desplaza.
- **Se actualiza solo** al crear o editar eventos, a medianoche y cuando empieza o termina un evento.

## Ajustes (abre la app «Calendario Widget»)

Vista por defecto · semana natural o próximos 7 días · fila de días sí/no · tema Auto/Claro/Oscuro · color de acento (azul HyperOS, el color del sistema según el fondo de pantalla, naranja, rojo, verde, morado) · opacidad del fondo · tamaño del texto · mostrar eventos terminados · eventos de todo el día · ubicación · abrir evento o día · qué calendarios se muestran.

## Cómo conseguir el APK

### Opción A: GitHub (sin ordenador potente, gratis)
1. Crea un repositorio en GitHub y sube **todo el contenido** de esta carpeta (incluida la carpeta oculta `.github`).
2. Ve a la pestaña **Actions** › «Compilar APK». Se ejecuta solo con cada subida (o pulsa *Run workflow*).
3. Cuando termine (unos 3-5 min), abre la ejecución y descarga el artefacto **CalendarioWidget-APK**: es un .zip con el `app-debug.apk`.

### Opción B: Android Studio
Abre la carpeta con Android Studio › espera a que sincronice › *Build › Build APK(s)*. O conecta el móvil por USB con la depuración activada y pulsa ▶.

## Instalar en el Xiaomi 17 Ultra
1. Abre el `app-debug.apk` en el móvil y permite «Instalar apps desconocidas» para el navegador o el gestor de archivos.
2. Abre **Calendario Widget** y pulsa **Permitir acceso** al calendario.
3. Pulsa **Añadir widget a la pantalla de inicio** (o mantén pulsada la pantalla › Widgets › Calendario Widget).
4. Recomendado en HyperOS: Ajustes › Apps › Administrar apps › Calendario Widget › **Inicio automático: activado** y **Ahorro de batería: Sin restricciones**. Si no, HyperOS puede retrasar las actualizaciones.

## Notas técnicas
- Kotlin, sin dependencias externas. minSdk 31 (Android 12), targetSdk 35.
- Lee `CalendarContract`, el mismo proveedor que usa el Calendario de Xiaomi (cuentas Xiaomi, Google, Exchange y locales).
- Abre `com.android.calendar` (el paquete del Calendario de Xiaomi); si no está, usa cualquier app de calendario.
- Las esquinas usan el radio de widget del sistema, así que encajan con el launcher de HyperOS.
