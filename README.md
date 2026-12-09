# Calendario Widget (estilo HyperOS)

Widget 2×2 redimensionable para Android que lee los eventos del **Calendario de Xiaomi** y lo abre al pulsarlo. Pensado para el Xiaomi 17 Ultra.

## Qué hace

- **4 vistas**, que eliges al añadir cada widget (o luego desde la app):
  - **Diaria**: fecha grande, santo o festivo de hoy y los próximos eventos.
  - **Semanal · Agenda**: eventos de la semana agrupados por día.
  - **Semanal · Solo días**: la semana grande, con puntos en los días con eventos.
  - **Semanal · Hoy + semana**: fecha, próximo evento y la semana en puntos.
- **Se adapta al tamaño**: 2×2, 4×2 (fecha a la izquierda) o más alto (más eventos).
- **Festivos de España y de la Comunidad de Madrid** (oficiales de 2026 y 2027) en rojo, y **santo del día**.
- **Al pulsar** abre el Calendario de Xiaomi: la fecha abre hoy, un día abre ese día y un evento abre el evento.
- Tema claro/oscuro automático, color de acento, opacidad y tamaño de texto ajustables.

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
