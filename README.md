# Caja Express — Android independiente

Aplicación Android nativa con el simulador incluido como recurso local. Se ejecuta en una pantalla propia dentro de la app; no abre Chrome ni depende de una página web externa para iniciar.

## Compilar APK
1. En GitHub abre **Actions**.
2. Selecciona **Build Caja Express APK** y ejecuta **Run workflow**, o espera a que termine la ejecución del push.
3. Descarga el artefacto **CajaExpress-debug-apk**.

Ruta del APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Características
- HTML incluido dentro del APK y cargado desde el origen local seguro de AndroidX WebKit.
- JavaScript y almacenamiento local habilitados para conservar productos, clientes y ventas en el dispositivo.
- Permiso de cámara solicitado al usar el escáner.
- Impresión mediante el servicio de impresión de Android.

La primera compilación genera un APK de depuración, no firmado para publicación en Google Play.
