# Changelog

Todos los cambios relevantes de **Alambique** se documentan en este archivo.

## [Unreleased]
### Cambiado
- Configuración opcional de firma para builds `release`: si no se dan credenciales, el APK queda sin firmar; una configuración incompleta o una ruta de keystore inválida hace fallar el build.
- El workflow de CI compila APKs `debug` y `release` sin firmar, con permisos mínimos, y guarda el APK `debug` como artefacto temporal durante 14 días.
- README ampliado con los límites actuales de firma y distribución directa desde GitHub.

## [0.5.2] - 2026-12-29
### Cambiado
- `applicationId` definitivo actualizado a `com.alambique` (`namespace` interno mantenido en `com.example.alambique`).
- `targetSdk` ajustado a `33` (`minSdk = 26`, `compileSdk = 36`).
- Documentación actualizada en `README.md` con guía de instalación desde GitHub Releases y verificación SHA-256.
- Añadido workflow de integración continua (`.github/workflows/ci.yml`) para ejecutar tests unitarios y compilación en cada push o PR a `main`.
- Release `v0.5.2` publicado con el APK de prueba (`Alambique-v0.5.2-debug.apk`, firmado con clave debug) y su suma SHA-256.

## [0.5.1] - 2026-12-29
### Corregido
- **Falso rechazo de splits puros de librerías nativas (`split_config.arm64_v8a.apk`, etc.):** en Android 16 / One UI, `PackageManager.getPackageArchiveInfo()` devuelve `null` para splits ABI que no contienen `resources.arsc` ni `classes.dex` (p. ej. Airtm, bitchat). Se añadió `BinaryManifestReader` (parser AXML mínimo en Kotlin puro, sin dependencias externas) como respaldo para leer `package` y `versionCode` (incluido `versionCodeMajor`) desde el `AndroidManifest.xml` del split.
- `ArchiveValidationPolicy.validateApkConsistency()` mantiene la validación estricta de `packageName`, `versionCode` y firmas reales distintas, pero ya no rechaza un split cuando su `signingSha256` viene vacío por el respaldo AXML (`PackageInstaller.Session` verifica criptográficamente las firmas al confirmar).
- Añadidos tests unitarios en `BinaryManifestReaderTest` y casos de respaldo/rechazo de splits ABI en `ArchiveValidationPolicyTest`.

## [0.5.0] - 2026-12-29
### Añadido
- **Instalador nativo de paquetes (`.apk` y `.apks`):** nueva pantalla accesible desde la barra superior que permite seleccionar archivos mediante SAF, inspeccionar sus metadatos (nombre, icono, `packageName`, versión, tamaño, formato, módulos y API mínima) e instalarlos con la API nativa `PackageInstaller` de Android (sin dependencias GPL ni permisos de red/almacenamiento).
- **Validación y seguridad de archivos ZIP/APKS (`ArchiveValidationPolicy`):** comprobación de magic bytes ZIP, protección contra *path traversal* (Zip Slip), detección de entradas duplicadas, límites de cantidad y tamaño descomprimido, presencia obligatoria de `base.apk` y verificación de consistencia de `packageName`, `versionCode` y firmas SHA-256 entre el APK base y sus splits (sin recomprimir APKs firmados).
- **Gestión de permiso `REQUEST_INSTALL_PACKAGES`:** comprobación de `canRequestPackageInstalls()` con acceso directo al ajuste del sistema para fuentes desconocidas.
- **Receptor de estado no exportado (`InstallStatusReceiver`):** manejo completo de `STATUS_PENDING_USER_ACTION` (`PendingIntent.FLAG_MUTABLE` con `Intent` explícito), éxito, cancelación y errores con limpieza de sesión (`abandon`) y caché temporal.
- **Tests unitarios JVM (JUnit 4):** cobertura de detección de formatos, magic bytes, Zip Slip, duplicados, límites de tamaño/entradas, ausencia de `base.apk`, consistencia de splits y formateo de nombres de archivo.

### Nota de alcance
- Los formatos `.xapk`, `.apkm`, `.zip` y `.aab` quedan diferidos para **V0.6.0**; si se seleccionan en esta versión, la interfaz informa claramente que aún no son compatibles.

## [0.4.1] - 2026-12-29
### Cambiado
- Añadida breve descripción y filosofía de la app en *Información de la app*.
- Píldora deslizante animada (`spring` amortiguado) en `SegmentedControl`.
- Transición suave de tokens de color al alternar tema (`Claro ↔ Oscuro`, `220 ms`).
- Transición *shared axis X* al navegar entre `Principal` y `Ajustes`.
- `Crossfade` breve al cambiar entre `Usuario` y `Sistema`.
- Expansión horizontal desde la derecha en la barra de búsqueda flotante.

## [0.4.0] - 2026-12-29
### Añadido
- Soporte real de **Split APKs**: detección de `splitSourceDirs` y empaquetado en `.apks` (ZIP `STORED` con `CRC32`, sin recompresión).
- Etiqueta discreta `· Split (N)` en la lista para apps con múltiples módulos.
- Diálogo explicativo único la primera vez que se extrae una app con splits.
- Mensajes de Snackbar diferenciados entre `.apk` independiente y paquete `.apks`.

## [0.3.1] - 2026-12-29
### Cambiado
- Acceso directo a **Ajustes** mediante icono de engranaje (eliminado el menú `⋮` de una sola opción).
- Reutilización de `SegmentedControl` para `Sistema | Claro | Oscuro` en Ajustes.
- Campo *Desarrollador* actualizado a `Admes Design`.

## [0.3.0] - 2026-12-29
### Añadido
- Tarjeta agrupada (`22.dp`) con borde de `1.dp` para la lista de aplicaciones.
- Barra superior colapsable (`enterAlwaysScrollBehavior`).
- Búsqueda flotante (FAB circular → píldora sobre el teclado) con `debounce` de `150 ms` y estado *Sin resultados*.
- Pantalla de **Ajustes** con ruta legible de carpeta, selector de tema persistido con DataStore Preferences e información de la app (`BuildConfig.VERSION_NAME`, licencia Apache 2.0 y enlace externo al repo sin permiso `INTERNET`).
- Optimización de rendimiento: carga paralela en 4 hilos, caché de etiquetas por `packageName:lastUpdateTime`, `@Immutable` en `InstalledApp` y `scrollToItem(0)` al cambiar filtro.

### Corregido
- Añadido `android:windowSoftInputMode="adjustResize"` para evitar el doble desplazamiento de la barra de búsqueda con el teclado abierto.

## [0.2.0] - 2026-12-29
### Cambiado
- Rediseño visual completo (*Neutro primero*) con tokens semánticos centralizados en `ui/theme/` (`Color`, `Type`, `Shape`, `Spacing`, `Theme`) verificados con contraste WCAG 2.1 AA (`>= 4.5:1`).
- Esqueleto de carga en escala de grises, banner *Sin carpeta destino* y Snackbar con icono + texto.
- Icono adaptativo monocromo de alambique con capa `<monochrome>` para Android 13+.

## [0.1.0] - 2026-12-29
### Añadido
- Implementación inicial (Hito 1): lista de apps instaladas con iconos diferidos (`LruCache`), filtro `Usuario / Sistema`, extracción de APK base con SAF (`ACTION_OPEN_DOCUMENT_TREE`), nombre sanitizado sin `"null"` y tema provisional en escala de grises.
- Licencia Apache 2.0 y documentación inicial en `README.md`.
