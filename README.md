# Alambique

Utilidad Android minimalista y **100 % offline** para explorar aplicaciones instaladas, extraer sus archivos APK / Split APK (`.apks`) y reinstalarlos de forma nativa.

- **Distribución actual:** directa desde **GitHub Releases** (sideloading). No se publica en Google Play por ahora.
- **Sin anuncios, sin rastreadores y sin conexión:** cero permiso `INTERNET`, cero analítica y cero permisos amplios de almacenamiento (utiliza Storage Access Framework).
- **Arquitectura:** Kotlin, Jetpack Compose, Material 3, MVVM (`ui`, `domain`, `data`), `StateFlow`, Coroutines en `Dispatchers.IO` y motor nativo `android.content.pm.PackageInstaller`.
- **Identificador (`applicationId`):** `com.alambique` (`namespace` interno: `com.example.alambique`)
- **Compatibilidad:** `minSdk 26` · `targetSdk 33` · `compileSdk 36`
- **Versión publicada:** `0.5.2` (`versionCode = 9`)

## Capturas

_Pendientes de añadir al README._

## Qué incluye (V0.5.2)

- **Explorador de aplicaciones:** lista de apps con nombre, `packageName`, versión, etiqueta `Split (N)` cuando corresponde e iconos cargados de forma diferida (`LruCache` acotada).
- **Filtro y búsqueda:** alterna entre apps de usuario y sistema (`SegmentedControl` deslizante) y busca por nombre o `packageName` con `debounce` de `150 ms` desde la barra flotante.
- **Extractor en segundo plano (`Dispatchers.IO`, streaming con `use {}`):**
  - Apps independientes: genera un `.apk` instalable directamente.
  - Apps con Split APKs: empaqueta `base.apk` y todos los `split_*.apk` en un `.apks` (ZIP `STORED` con `CRC32`, sin recompresión) preservando las firmas originales.
- **Instalador nativo de paquetes (`.apk` y `.apks`):**
  - Validación previa antes de instalar: magic bytes ZIP, bloqueo de *Zip Slip*, rechazo de duplicados, límites de entradas y tamaño, presencia de `base.apk` y coherencia de `packageName`, `versionCode` y firmas SHA-256.
  - Lector binario AXML propio (`BinaryManifestReader`) para validar splits puros de arquitectura (`split_config.arm64_v8a.apk`, etc.) cuando `PackageManager.getPackageArchiveInfo()` devuelve `null`.
  - Instalación mediante `PackageInstaller.Session` por streaming, respetando siempre las confirmaciones y permisos nativos de Android (sin root ni Shizuku).
- **Ajustes y diseño *Neutro primero*:**
  - Paleta monocromática WCAG 2.1 AA en tema claro, oscuro o sistema (persistido con DataStore Preferences).
  - Ruta legible de la carpeta destino y acceso directo al cambio de carpeta.
  - Icono adaptativo monocromo con soporte de iconos temáticos en Android 13+.

## Permisos y privacidad

Solo se declaran los dos permisos estrictamente necesarios:

| Permiso | Justificación |
| :--- | :--- |
| `QUERY_ALL_PACKAGES` | Listar las aplicaciones instaladas en el dispositivo para poder inspeccionarlas y extraerlas. |
| `REQUEST_INSTALL_PACKAGES` | Permitir que el usuario inicie la instalación nativa de archivos `.apk` y `.apks` seleccionados manualmente. |

- No se declara `INTERNET`, ni `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE`.
- `android:allowBackup="false"`.
- El `BroadcastReceiver` de estado de instalación tiene `android:exported="false"`.

## Cómo instalar desde GitHub

> **Estado de firma actual:** el artefacto publicado en `v0.5.2` (`Alambique-v0.5.2-debug.apk`) es un **APK firmado con clave de depuración (debug)** para pruebas directas, **no** un APK de release firmado con clave propia de distribución. Una publicación firmada futura requiere configurar y verificar primero el keystore privado.

1. Ve a la sección de [**Releases**](https://github.com/Admes7a431-2408/alambique/releases/latest) y descarga el archivo `.apk` de la versión más reciente.
2. Verifica su integridad comparando el hash SHA-256 publicado en las notas del release:
   ```bash
   sha256sum Alambique-v0.5.2-debug.apk
   ```
3. Abre el archivo en tu dispositivo Android y permite la instalación si el sistema lo solicita.

## Firma de release (distribución directa)

El repositorio **no incluye** claves privadas ni contraseñas. `app/build.gradle.kts` solo firma el build `release` cuando se proporciona configuración válida mediante uno de estos dos mecanismos:

### Opción 1 — Local (`keystore.properties`, ignorado por Git)
1. Genera un keystore propio fuera del repositorio (respalda el archivo y sus contraseñas en un lugar seguro):
   ```bash
   keytool -genkeypair -v -keystore /ruta/segura/alambique-release.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias alambique
   ```
2. Copia `keystore.properties.example` como `keystore.properties` y rellena tus valores reales.
3. Compila el APK firmado:
   ```bash
   ./gradlew assembleRelease
   ```
   Si no existe configuración de firma, `assembleRelease` genera un APK **sin firmar** (nunca reutiliza la clave `debug`).

### Opción 2 — Variables de entorno / GitHub Actions Secrets
En un build local, configura `ALAMBIQUE_STORE_FILE`, `ALAMBIQUE_STORE_PASSWORD`, `ALAMBIQUE_KEY_ALIAS` y `ALAMBIQUE_KEY_PASSWORD` en el entorno. `ALAMBIQUE_STORE_FILE` debe apuntar a un keystore que ya exista en esa máquina.

El workflow actual de GitHub Actions **no firma ni publica releases**: solo ejecuta pruebas, compila APKs y sube el APK debug como artefacto temporal. Para firmar en Actions, primero habrá que guardar el keystore como un secret (por ejemplo, codificado en Base64), materializarlo en un archivo temporal durante el job y pasar su ruta como `ALAMBIQUE_STORE_FILE`. No guardes el keystore ni sus contraseñas en el repositorio ni en los logs.

## Cómo compilar y probar

Requisitos: JDK 21 (o compatible con Gradle 9.1 / AGP 9.0) y Android SDK con la plataforma `android-36`.

```bash
export JAVA_HOME=/ruta/a/tu/jdk-21
export ANDROID_HOME=/ruta/a/tu/android-sdk
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

- Tests unitarios: `22` pruebas JUnit 4 puras JVM (`ArchiveValidationPolicyTest`, `BinaryManifestReaderTest`, `ApkFileNameFormatterTest`).
- CI en GitHub Actions: `.github/workflows/ci.yml` ejecuta pruebas unitarias y compila `debug` + `release` sin firmar con permisos `contents: read`.

## TODO

- [ ] Adaptadores para `.xapk`, `.apkm` y `.zip` genéricos (previsto para V0.6.0)
- [ ] Evaluación de soporte para `.aab`
- [ ] Firma de release con keystore propio respaldado para futuras publicaciones
- [ ] Ordenamiento
- [ ] Selección múltiple
- [ ] Plantilla de nombre de archivo
- [ ] Compartir
- [ ] Inspector de app

## Licencia

Distribuido bajo la licencia [Apache License 2.0](LICENSE).
Copyright 2026 Admes7a431-2408.
Desarrollado por **Admes Design**.
