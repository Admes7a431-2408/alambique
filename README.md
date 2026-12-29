# Alambique

Utilidad Android minimalista para extraer el APK base de aplicaciones ya instaladas y guardarlo en una carpeta elegida por el usuario.

- **100 % offline:** sin permiso `INTERNET`, sin analítica, sin anuncios y sin permisos de almacenamiento amplio (usa Storage Access Framework).
- **Alcance actual (Hito 1):**
  - Lista de apps instaladas con nombre, `packageName`, versión e iconos cargados de forma diferida.
  - Filtro entre apps de usuario y apps de sistema.
  - Extracción del APK base en segundo plano (`Dispatchers.IO`) con streaming y permiso persistente de carpeta.
  - Tema provisional en escala de grises.

## Cómo compilar

Requisitos: JDK 21 (o compatible con Gradle 9.1 / AGP 9.0) y Android SDK con la plataforma `android-36`.

```bash
export JAVA_HOME=/ruta/a/tu/jdk-21 # o la ruta de tu JDK 21
export ANDROID_HOME=~/Android/Sdk             # o la ruta de tu Android SDK
./gradlew assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/`.

## TODO (fuera de alcance en Hito 1)

- [ ] Búsqueda
- [ ] Ordenamiento
- [ ] Selección múltiple
- [ ] Split APKs
- [ ] Compartir
- [ ] Inspector de app
- [ ] Ajustes
