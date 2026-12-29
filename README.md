# Alambique

Utilidad Android minimalista para extraer el APK base de aplicaciones ya instaladas y guardarlo en una carpeta elegida por el usuario.

- **100 % offline y sin anuncios:** sin permiso `INTERNET`, sin analítica, sin rastreadores y sin permisos amplios de almacenamiento (utiliza Storage Access Framework).
- **Arquitectura:** Kotlin, Jetpack Compose, Material 3, MVVM (`ui`, `domain`, `data`), `StateFlow` y Coroutines en `Dispatchers.IO`.
- **Compatibilidad:** `minSdk 26`, `targetSdk 35`.

## Capturas

_Pendientes — se añadirán tras definir el diseño visual._

## Estado actual (Hito 1)

- Lista de apps instaladas con nombre, `packageName`, versión e iconos cargados de forma diferida (`LruCache` acotada).
- Filtro para alternar entre apps de usuario y apps de sistema.
- Extracción en segundo plano con streaming (`use {}`):
  - Apps independientes: guarda un `.apk` instalable directamente.
  - Apps con Split APKs: empaqueta `base.apk` y todos los `split_*.apk` en un `.apks` (ZIP sin recompresión `STORED`) preservando firmas intactas, con aviso claro en la lista y explicación la primera vez.
- Mensajes visibles de éxito, error o cancelación mediante `Snackbar`.
- Tema provisional en escala de grises (sin negro puro).

## Cómo compilar

Requisitos: JDK 17 o 21 y Android SDK con la plataforma `android-36`.

```bash
export JAVA_HOME=/ruta/a/tu/jdk-21
export ANDROID_HOME=/ruta/a/tu/android-sdk
./gradlew assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## TODO

- [ ] Ordenamiento
- [ ] Selección múltiple
- [ ] Plantilla de nombre de archivo
- [ ] Compartir
- [ ] Inspector de app

## Licencia

Distribuido bajo la licencia [Apache License 2.0](LICENSE).
Copyright 2026 Admes7a431-2408.
