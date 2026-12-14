# Caja Express Android

Aplicación Android de caja de supermercado basada en el simulador HTML.

## Compilar APK
Este repositorio incluye el proyecto Android comprimido en partes. GitHub Actions reconstruye el ZIP y compila el APK de depuración automáticamente.

1. Abre la pestaña **Actions**.
2. Ejecuta **Build Caja Express APK** con **Run workflow** (también se ejecuta al hacer push).
3. Al terminar, abre la ejecución y descarga el artefacto **CajaExpress-debug-apk**.

El APK se encuentra en `app/build/outputs/apk/debug/app-debug.apk`.

## Datos y permisos
Productos, clientes, puntos y ventas se guardan localmente en el WebView de la app. Exporta periódicamente el respaldo JSON. La cámara se solicita desde Android y el lector usa Google Code Scanner.

**Nota:** el APK de depuración no está firmado para publicación en Play Store.
