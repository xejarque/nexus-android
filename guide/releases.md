# Publicar una versión

[← Volver al README](../README.md)

La app busca versiones en las releases de `xejarque/nexus-android`. Publicar una es lo que hace que los móviles la
ofrezcan: descargan el APK, comprueban su SHA-256 y abren el instalador de Android.

## Una sola vez

1. **Crea la clave de firma** y guárdala fuera del repositorio, con copia. Si la pierdes, nadie podrá actualizar sin
   desinstalar.

   ```shell
   keytool -genkeypair -v -keystore ~/meshtacore-release.keystore -alias meshtacore \
     -keyalg RSA -keysize 4096 -validity 10000
   ```

2. **Sube los cuatro secretos.** `gh` pide el valor de los tres últimos sin mostrarlo.

   ```shell
   base64 -i ~/meshtacore-release.keystore | gh secret set NEXUS_KEYSTORE_BASE64 -R xejarque/nexus-android
   gh secret set NEXUS_KEYSTORE_PASSWORD -R xejarque/nexus-android
   gh secret set NEXUS_KEY_ALIAS -R xejarque/nexus-android
   gh secret set NEXUS_KEY_PASSWORD -R xejarque/nexus-android
   ```

3. **No cambies el `APPLICATION_ID`** (`io.github.xejarque.meshtacore`, en `config.properties`) después de la primera versión: Android la
   trataría como otra app, sin actualizar la anterior ni conservar sus datos.

4. **Activa la página:** Settings → Pages → Source → GitHub Actions. `landing.yml` publica `landing/` en cada push a
   `nexus` que la toque.

## Cada versión

1. `scripts/nexus-release.py prepare 2.8.526` sube la versión y el `versionCode`, y deja un borrador en
   `release-notes/2.8.526.md` con los commits `feat`, `fix` y `perf` desde la anterior.
2. Escribe las notas y borra la línea `TODO`. Son el texto de la release.
3. Pasa las comprobaciones de [Building](building.md#checks), haz commit y push.
4. Lanza la compilación:

   ```shell
   gh workflow run nexus-release.yml -R xejarque/nexus-android --ref nexus
   ```

   Para mirarla antes de que llegue a nadie, añade `-f draft=true` y publícala desde GitHub. La app no ve los borradores
   ni las versiones marcadas como *prerelease*.

El workflow se para antes de compilar si faltan las notas, si conservan el `TODO`, si la versión o el `versionCode` no
superan a los de la última etiqueta `nexus-v*` o si la etiqueta ya existe.

Después pasa los tests (`nexus-tests.yml`) y, si fallan, no publica nada. Los mismos tests corren en cada push a `nexus`.

El `versionCode` sale siempre de `JENTASTIC_VERSION_CODE` en `config.properties`; no se puede dar a mano, porque la
siguiente release se compara con lo que guarda la etiqueta.

## Qué se publica

APK universal, `arm64-v8a` y `armeabi-v7a` del sabor F-Droid, con `SHA256SUMS` y certificado de procedencia. El sabor
Google no se publica, así que quien lo tenga instalado solo verá el botón de la página de descarga. Las compilaciones de
depuración tampoco se actualizan solas: llevan otro identificador y otra clave.

## Al mezclar Jentastic

Jentastic usa la misma numeración. Tras una mezcla, elige una versión mayor que la suya y comprueba que
`JENTASTIC_VERSION_CODE` no ha bajado.
