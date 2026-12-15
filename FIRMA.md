# Clave de firma

La clave de firma identifica a quien publica la app: Android solo instala una actualización si viene firmada con la **misma** clave. Si se pierde, no hay forma de publicar actualizaciones de la misma app. Por eso se crea una sola vez y se guarda con cuidado.

**La clave y sus contraseñas nunca van al repositorio ni a los registros.** El archivo `.gitignore` ya excluye `*.jks` y `*.keystore`.

## 1. Crearla (una sola vez)

En PowerShell, con el JDK 17 que ya está instalado:

```powershell
& "$env:USERPROFILE\Android\jdk-17.0.21.1+2\bin\keytool.exe" -genkeypair -v -keystore "$env:USERPROFILE\zonda-firma.jks" -alias zonda -keyalg RSA -keysize 4096 -validity 10000
```

Te va a pedir una contraseña (elegí una larga, por ejemplo cuatro o cinco palabras) y unos datos de nombre y lugar, que pueden ser genéricos. Dejá la misma contraseña para el almacén y para la clave.

## 2. Resguardarla

- Guardá `zonda-firma.jks` en **dos lugares fuera de la PC**, por ejemplo un pendrive y una nube personal cifrada.
- Guardá la contraseña en un gestor de contraseñas, nunca en un archivo de texto al lado de la clave.
- No la compartas ni la mandes por chat.

## 3. Compilar la versión firmada en la PC

```powershell
$env:ZONDA_KEYSTORE = "$env:USERPROFILE\zonda-firma.jks"
$env:ZONDA_KEY_ALIAS = "zonda"
$env:ZONDA_KEYSTORE_PASSWORD = Read-Host "Contraseña" -AsSecureString | ConvertFrom-SecureString -AsPlainText
$env:ZONDA_KEY_PASSWORD = $env:ZONDA_KEYSTORE_PASSWORD
.\gradlew.bat assembleRelease
```

(En PowerShell 5.1, que no tiene `-AsPlainText`, escribí la contraseña directamente en las dos variables y cerrá la ventana al terminar.) El APK queda en `app/build/outputs/apk/release/`.

## 4. Cargarla en GitHub (para que la integración continua firme)

En el repositorio: **Settings → Secrets and variables → Actions → New repository secret**, y cargá:

| Secreto | Valor |
|---|---|
| `ZONDA_KEYSTORE_BASE64` | El archivo convertido a texto: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\zonda-firma.jks")) \| Set-Clipboard` y pegás |
| `ZONDA_KEYSTORE_PASSWORD` | La contraseña |
| `ZONDA_KEY_ALIAS` | `zonda` |
| `ZONDA_KEY_PASSWORD` | La contraseña |

El trabajo de publicación de `.github/workflows/ci.yml` solo corre si todas las pruebas pasan.

## Nota sobre los APK de prueba

Los APK "prueba" que se instalaron hasta ahora usan la clave de depuración y el paquete `io.github.ezequielpa4.zonda.debug`. La versión firmada usa `io.github.ezequielpa4.zonda`, así que se instala como una app aparte: conviene desinstalar la de prueba.
