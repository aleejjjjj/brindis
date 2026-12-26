# Brindis

Diario social y resumen anual (*Wrapped*) de tus salidas con amigos, fotos, anécdotas y bebidas favoritas.

## Descargar APK

Puedes descargar la versión más reciente directamente desde este repositorio en GitHub:

1. Entra a la sección **Releases** (barra derecha del repositorio o en la parte superior).
2. Abre la versión más reciente (**Latest**).
3. En **Assets**, toca **`Brindis-v*.apk`** para descargarlo en tu teléfono Android.

> Si prefieres descargar un build reciente sin release, también está disponible en la pestaña **Actions** → último workflow **Build & Release APK** → sección **Artifacts**.

### Cómo instalar o actualizar en Android

1. Abre el archivo `Brindis-v*.apk` descargado desde tus notificaciones o tu app de **Archivos**.
2. Si Android te lo pide, permite **Instalar apps desconocidas** para tu navegador o explorador de archivos.
3. Si ya tienes Brindis instalado, el nuevo APK se instalará encima conservando tus datos y tu sesión.

## Compilación automática (GitHub Actions)

Cada vez que se suben cambios a `main` o se crea un tag `v*` (o se ejecuta manualmente desde **Actions**), el flujo `.github/workflows/build-apk.yml` compila automáticamente el APK con Gradle y lo publica en **Releases** con el número de versión definido en `app/build.gradle.kts` (`versionName` y `versionCode`).

### Configuración en GitHub Secrets

En **Settings → Secrets and variables → Actions → New repository secret**:

- **`GOOGLE_SERVICES_JSON`** *(obligatorio)*: copia el contenido del archivo `app/google-services.json` (conecta el APK con Firebase y Firestore).
- **`DEBUG_KEYSTORE_BASE64`** *(opcional)*: si no lo agregas, el flujo genera automáticamente un `debug.keystore` y muestra su **SHA-1** en el resumen de la ejecución para que puedas registrarlo en Firebase Console (si necesitas Google Sign-In en el APK compilado por GitHub).

> **Nota para futuras versiones:** antes de subir una nueva versión a GitHub, incrementa `versionCode` y `versionName` en `app/build.gradle.kts` para que Android la reconozca como actualización y se genere un nuevo Release.

## Compilar manualmente

1. Coloca tu propio archivo `app/google-services.json` (no incluido en el repositorio por seguridad).
2. Asegúrate de tener un `debug.keystore` en la raíz (puedes generarlo con `keytool` si no tienes uno).
3. Ejecuta:

```bash
./gradlew :app:assembleDebug
```

El archivo generado quedará en `app/build/outputs/apk/debug/app-debug.apk`.

