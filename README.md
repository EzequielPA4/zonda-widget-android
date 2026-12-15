<div align="center">

<img src="docs/logo.svg" width="128" alt="Logo de ZONDA widget">

# ZONDA widget

### Reloj y clima transparente

Hora, clima, sol y luna en un solo widget para la pantalla de inicio de Android.<br>
Libre, gratis y sin publicidad.

<br>

<a href="https://github.com/EzequielPA4/zonda-widget-android/raw/main/descargas/zonda-widget.apk"><img src="https://img.shields.io/badge/Descargar%20APK-1.0.0-F28A3C?style=for-the-badge&logo=android&logoColor=white" height="56" alt="Descargar APK"></a>

<sub>Android 12 o más nuevo · 3,7 MB · sin cuentas ni permisos obligatorios</sub><br>
<sub><a href="https://ezequielpa4.github.io/zonda-widget-android/">ezequielpa4.github.io/zonda-widget-android</a></sub>

<br><br>

![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white)
![Licencia GPLv3](https://img.shields.io/badge/licencia-GPLv3-6A4F7E)
![Sin publicidad](https://img.shields.io/badge/publicidad-ninguna-33498A)
![Sin rastreo](https://img.shields.io/badge/rastreo-ninguno-33498A)

<br>

<img src="docs/tienda/01-widget.png" width="24%" alt="El widget en la pantalla de inicio">
<img src="docs/tienda/02-elegir-tema.png" width="24%" alt="Elegir el tema con vista previa">
<img src="docs/tienda/03-temas.png" width="24%" alt="Los seis temas">
<img src="docs/tienda/04-tamanos.png" width="24%" alt="Los tamaños del widget">

</div>

## Qué muestra

| | |
|---|---|
| 🕒 **Hora y fecha** | La hora avanza sola, con el formato de tu teléfono, sin gastar batería. |
| 🌤️ **Clima** | Temperatura, cielo, máxima y mínima, y el nombre del lugar. |
| 📊 **Ocho datos** | Viento con dirección, humedad, sensación térmica, visibilidad, índice UV, presión, punto de rocío y probabilidad de lluvia. |
| ☀️ **Sol** | Arco con la posición actual, amanecer, anochecer y duración del día. |
| 🌙 **Luna** | La fase dibujada según tu hemisferio, porcentaje iluminado, próxima luna llena, salida y puesta. |

## Hecho para que lo elijas vos

- **Seis temas:** vidrio ahumado, transparente, adaptable a los colores de tu fondo, bordó, oscuro puro (ideal para pantallas OLED) y claro.
- **Vista previa real:** al colocar el widget elegís el tema mirando cómo queda sobre tu propio fondo de pantalla.
- **Opacidad y color de texto** ajustables. En el tema transparente, el texto se vuelve claro u oscuro según tu fondo.
- **Varios tamaños:** chico, ancho, alto o grande. Cada uno muestra lo más importante, sin textos cortados, también con letra grande.
- **Toques configurables:** la hora abre las alarmas, la fecha el calendario y la ruedita actualiza. Podés cambiarlo.
- **Unidades:** °C o °F, viento en km/h, m/s, mph o nudos, y hora de 12 o 24 horas.

<div align="center">
<img src="docs/tienda/05-lugar.png" width="24%" alt="Elegir la ciudad">
<img src="docs/tienda/06-libre.png" width="24%" alt="La app, sin publicidad">
</div>

## Tu lugar, tu decisión

- **Ciudad fija** (de fábrica): la buscás por nombre entre más de 47.000 localidades que vienen dentro de la app. No pide ningún permiso.
- **Mi ubicación:** opcional y solo aproximada. El permiso se pide recién cuando la elegís. Si lo rechazás, la app sigue funcionando con la ciudad fija.

## Siempre con datos

- El clima viene de **[Open-Meteo](https://open-meteo.com)**. Si no responde, la app pasa sola a **[MET Norway](https://api.met.no)** y después vuelve.
- Sin internet, el widget sigue con el pronóstico por hora guardado de los próximos tres días y avisa que es un pronóstico.
- Se actualiza cada hora con el sistema de tareas de Android, sin servicios abiertos y sin GPS encendido.
- La app tiene una pantalla de **diagnóstico** que muestra cuándo se actualizó, qué fuente usa y si Android la está limitando.

## Cómo instalarlo

1. Tocá **Descargar APK** desde el teléfono.
2. Abrí el archivo descargado. Android te va a pedir permiso para instalar apps de esa fuente: aceptalo solo para tu navegador.
3. Mantené apretado un lugar vacío de la pantalla de inicio, tocá **Widgets** y buscá **ZONDA widget**.
4. Arrastralo a la pantalla, elegí el tema y tocá **Listo**.

Si el widget deja de actualizarse, abrí la app y mirá **Batería y actualizaciones**.

## Privacidad

Sin cuentas, sin publicidad, sin analítica y sin bibliotecas de rastreo. Para pedir el clima se envían solo las coordenadas del lugar, redondeadas a unos 1 km. El detalle está en la [política de privacidad](PRIVACIDAD.md).

## Para desarrolladores

App nativa en Kotlin. La pantalla de la app usa Jetpack Compose y el widget usa vistas remotas clásicas, para que el reloj avance solo y el fondo transparente sea real.

```
./gradlew assembleDebug        # APK de depuración
./gradlew testDebugUnitTest    # pruebas: sol, luna, códigos de clima, unidades, respaldo de fuentes
./gradlew lintDebug            # análisis de código
```

Requiere JDK 17 y el SDK de Android con la plataforma 37. La versión firmada se explica en [FIRMA.md](FIRMA.md). Las imágenes de la tienda se generan con `node herramientas/tienda.js`.

## Créditos

- Datos del clima: [Open-Meteo](https://open-meteo.com) y [MET Norway](https://api.met.no), bajo CC BY 4.0.
- Localidades: [GeoNames](https://www.geonames.org), bajo CC BY 4.0.
- Sol y luna: cálculos propios, en el teléfono.

## Licencia

Software libre bajo la [GNU General Public License versión 3](LICENSE): podés usarlo, estudiarlo, cambiarlo y compartirlo.

<div align="center"><sub>Córdoba, Argentina.</sub></div>
