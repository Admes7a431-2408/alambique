# Alambique

Utilidad Android minimalista para extraer e instalar paquetes de aplicaciones (`.apk` y `.apks`) sin conexión, sin anuncios y con una interfaz neutra enfocada en claridad.

- **100 % offline y sin anuncios:** sin permiso `INTERNET`, sin analítica, sin rastreadores y sin permisos amplios de almacenamiento (utiliza Storage Access Framework).
- **Arquitectura:** Kotlin, Jetpack Compose, Material 3, MVVM (`ui`, `domain`, `data`), `StateFlow` y Coroutines en `Dispatchers.IO`.
- **Compatibilidad:** `minSdk 26`, `targetSdk 35`.

## Capturas

_Pendientes de publicación en el repositorio._

## Estado actual (V0.5.0)

### Extractor de paquetes
- Lista de apps instaladas con nombre, `packageName`, versión e iconos cargados de forma diferida (`LruCache` acotada).
- Filtro para alternar entre apps de usuario (`Usuario`) y apps de sistema (`Sistema`).
- Búsqueda flotante con `debounce` de `150 ms` y pantalla de **Ajustes** con selector de tema (`Sistema | Claro | Oscuro`) persistido con DataStore Preferences.
- Extracción en segundo plano con streaming (`use {}`):
  - Apps independientes: guarda un `.apk` instalable directamente.
  - Apps con Split APKs: empaqueta `base.apk` y todos los `split_*.apk` en un `.apks` (ZIP sin recompresión `STORED` con `CRC32`) preservando firmas intactas, con aviso en la lista y explicación la primera vez.
- Mensajes visibles de éxito, error o cancelación mediante `Snackbar` (icono + texto).

### Instalador nativo (`.apk` y `.apks`)
- Accesible desde el icono de instalación en la barra superior (transición *shared axis X*).
- Selección de archivos mediante SAF (`ACTION_OPEN_DOCUMENT`) y lectura/validación sin modificar ni recomprimir APKs firmados.
- Inspección previa con tarjeta agrupada (nombre, icono, `packageName`, versión, tamaño, formato, número de APKs y API mínima) y distintivo de validación con icono + texto.
- Controles de seguridad: magic bytes ZIP, bloqueo de *path traversal* (Zip Slip), rechazo de entradas duplicadas, límites de cantidad de entradas y tamaño descomprimido, exigencia de `base.apk` y coherencia de `packageName`, `versionCode` y firmas SHA-256 entre el base y sus splits.
- Instalación nativa con `android.content.pm.PackageInstaller` (API Apache 2.0 del SDK, cero código o dependencias GPL-3.0), `PendingIntent.FLAG_MUTABLE` con `Intent` explícito hacia un `BroadcastReceiver` no exportado (`InstallStatusReceiver`), limpieza de sesiones (`abandon`) y caché temporal.

### Permiso `REQUEST_INSTALL_PACKAGES`
Alambique declara únicamente los permisos mínimos necesarios (`QUERY_ALL_PACKAGES` para listar apps instaladas y `REQUEST_INSTALL_PACKAGES` para el instalador nativo).
- **Justificación:** `REQUEST_INSTALL_PACKAGES` es requerido por Android 8.0+ para iniciar sesiones de `PackageInstaller` desde un archivo `.apk` o `.apks` elegido explícitamente por el usuario.
- Antes de instalar, la app comprueba `canRequestPackageInstalls()`. Si el permiso no está concedido, muestra un acceso directo al ajuste del sistema (*Instalar apps desconocidas*) y **nunca** intenta instalar sin confirmación del sistema ni sin interacción del usuario.
- No se declara `INTERNET` ni permisos de almacenamiento amplios.

### Formatos diferidos a V0.6.0
En V0.5.0 solo se admiten `.apk` independientes y paquetes `.apks` (incluidos los exportados por Alambique y por `bundletool`). El soporte para los siguientes formatos queda previsto para **V0.6.0**:
- `.xapk`
- `.apkm`
- `.zip` genéricos de splits
- `.aab` (Android App Bundle)

## Cómo compilar y probar

Requisitos: JDK 17 o 21 y Android SDK con la plataforma `android-36`.

```bash
export JAVA_HOME=/ruta/a/tu/jdk-21
export ANDROID_HOME=/ruta/a/tu/android-sdk
./gradlew testDebugUnitTest assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## TODO

- [ ] Soporte de formatos `.xapk`, `.apkm`, `.zip` y `.aab` (V0.6.0)
- [ ] Ordenamiento
- [ ] Selección múltiple
- [ ] Plantilla de nombre de archivo
- [ ] Compartir
- [ ] Inspector de app

## Licencia

Distribuido bajo la licencia [Apache License 2.0](LICENSE).
Copyright 2026 Admes7a431-2408.
