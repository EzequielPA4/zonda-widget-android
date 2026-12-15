# ZONDA widget

**Reloj y clima transparente.** Un widget para la pantalla de inicio de Android que muestra en un solo bloque la hora, la fecha, el clima, el sol y la luna.

Es software libre y sin fines de lucro: sin publicidad, sin cuentas, sin rastreo y sin compras.

## Qué muestra

- Hora grande que avanza sola, con el formato de tu teléfono, y la fecha en español.
- Temperatura, cielo, lugar, máxima y mínima.
- Viento con dirección, humedad, sensación, visibilidad, índice UV, presión, punto de rocío y probabilidad de lluvia de hoy.
- Sol: arco con la posición actual, amanecer, anochecer y duración del día.
- Luna: fase dibujada según el hemisferio, porcentaje iluminado, próxima luna llena, salida y puesta.

El widget se adapta a cuatro tamaños (chico, ancho, alto y grande) y cada uno muestra lo más importante para su espacio.

## Temas

Vidrio ahumado, Transparente, Adaptable al fondo (colores de Android según tu fondo de pantalla), Bordó, Oscuro puro (para pantallas OLED) y Claro. Cada widget guarda su propio tema, opacidad del fondo (0 a 100 %) y color de texto (automático, claro u oscuro).

Al colocar un widget se abre su configuración con una vista previa real sobre tu fondo de pantalla: tocás la miniatura del tema que te guste y listo.

## Lugar

- **Ciudad fija** (de fábrica): buscás la localidad por nombre y la lista se filtra mientras escribís. No pide ningún permiso. La lista de localidades viene dentro de la app.
- **Mi ubicación**: usa la ubicación aproximada del teléfono al abrir la app. El permiso se pide recién cuando elegís esta opción; si lo rechazás, sigue con la ciudad fija.

## Datos del clima

- Fuente principal: [Open-Meteo](https://open-meteo.com) (CC BY 4.0).
- Respaldo automático: [MET Norway](https://api.met.no) (CC BY 4.0), solo si Open-Meteo no responde, al abrir la app o tocar actualizar.
- Si no hay ninguna fuente, el widget sigue con el pronóstico por hora guardado de los próximos tres días y lo marca como "(pronóstico)".
- Se actualiza cada 60 minutos como mínimo, agrupando los widgets que muestran el mismo lugar. Tope de 72 consultas por día.
- Localidades: [GeoNames](https://www.geonames.org) (CC BY 4.0). Sol y luna: cálculos propios en el teléfono.

## Instalación

Requiere Android 12 o superior. Descargá el APK y abrilo en el teléfono (Android te va a pedir permiso para instalar apps de esa fuente). Después mantené apretado el fondo de pantalla, elegí **Widgets** y buscá **ZONDA widget**.

Si el widget deja de actualizarse, abrí la app y mirá **Batería y actualizaciones** y **Diagnóstico**.

## Compilar

Hace falta el JDK 17 y el SDK de Android con la plataforma 37.

```
./gradlew assembleDebug        # APK de depuración
./gradlew testDebugUnitTest    # pruebas
./gradlew lintDebug            # análisis de código
```

Para la versión firmada, ver [FIRMA.md](FIRMA.md).

## Privacidad

Ver [PRIVACIDAD.md](PRIVACIDAD.md).

## Licencia

GNU General Public License versión 3. Ver [LICENSE](LICENSE).
