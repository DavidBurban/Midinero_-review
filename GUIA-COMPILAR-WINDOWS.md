# Compilar Mi Dinero Review en Windows

Esta guía compila la variante **Review**. Review y Estable son aplicaciones separadas; compilar Review no modifica Estable.

## Preparar el computador

1. Instala Android Studio y JDK 17.
2. En Android Studio, instala Android SDK Platform 35 y Android SDK Build-Tools.
3. Descomprime el ZIP de código y abre esa carpeta en Android Studio. La raíz contiene `settings.gradle`, `build.gradle` y `gradlew.bat`.
4. Espera a que Gradle sincronice. La primera sincronización puede necesitar internet para descargar herramientas; luego se puede compilar offline si Gradle ya tiene las dependencias en caché.

## Generar la APK

En Android Studio, abre **Build → Select Build Variant** y elige `reviewRelease`. Luego selecciona **Build → Generate App Bundles or APKs → Build APK(s)**. También puedes abrir Terminal en la raíz del proyecto y ejecutar en PowerShell:

```powershell
.\gradlew.bat --offline assembleReviewRelease
```

Si Gradle indica que falta una dependencia, repite con conexión a internet:

```powershell
.\gradlew.bat assembleReviewRelease
```

Gradle deja una APK sin firmar en `build\outputs\apk\review\release\`. Para instalarla como actualización de Review, fírmala con la clave histórica Review adjunta por separado: **Build → Generate Signed Bundle / APK → APK**, elige el `.p12`, alias `prueba` y las contraseñas que se entregan aparte. No cambies clave ni alias: Android rechazará la actualización si la firma no coincide.

Review usa el identificador `co.registro.movimientos.prueba`; Estable usa `co.registro.movimientos`. Instala Review sobre la instalación Review existente y no desinstales la app si quieres conservar sus datos.

## Proteger la clave

Guarda el archivo de firma en dos lugares privados y conserva su contraseña en un gestor seguro. **No lo subas a GitHub, no lo adjuntes a un release y no lo envíes por correo o chat.** Quien tenga la clave puede firmar una actualización que Android considere auténtica. Si se pierde, no se podrá actualizar esa instalación con otra clave; habría que publicar otra app y trasladar los datos manualmente.

La contraseña histórica de esta clave es `android` y el alias es `prueba`. La contraseña es débil; protege especialmente el archivo de clave y no la reutilices en otros proyectos.

## Pruebas disponibles

```powershell
python -m unittest discover -s database/tests -v
```

Las pruebas Python cubren reglas y migraciones. Antes de distribuir, instala la APK en un teléfono y verifica versión, permisos y restauración de una copia.
