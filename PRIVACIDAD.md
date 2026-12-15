# Política de privacidad de ZONDA widget

Última actualización: 15 de diciembre de 2026.

ZONDA widget no tiene cuentas, publicidad, analítica ni bibliotecas de rastreo. No tenemos servidores propios: la app no nos manda nada a nosotros.

## Qué se envía y a quién

Para mostrar el clima, el teléfono consulta directamente a estos servicios por HTTPS:

| Servicio | Qué recibe | Para qué |
|---|---|---|
| **Open-Meteo** (open-meteo.com), fuente principal | Las coordenadas del lugar, redondeadas a dos decimales (alrededor de 1 km), y la zona horaria "auto". | Devolver el clima actual y el pronóstico por hora. |
| **MET Norway** (api.met.no), solo como respaldo cuando Open-Meteo falla | Las mismas coordenadas redondeadas y el nombre y la versión de la app (lo exige su reglamento). | Devolver el clima cuando Open-Meteo no responde. |

Como en cualquier conexión a internet, estos servicios también ven la **dirección IP** del teléfono y la hora de la consulta. Cada uno la trata según su propia política de privacidad. No se envía ningún identificador del teléfono ni de la persona.

## Ubicación

- Es opcional. Solo se usa si elegís "Mi ubicación" en un widget, y el permiso se pide en ese momento.
- Se pide solo la ubicación **aproximada**, nunca la precisa, y no se mantiene el GPS encendido.
- Se toma al abrir la app. No hay seguimiento en segundo plano.
- Se redondea a dos decimales y se guarda **solo la última** en el teléfono, sin historial. No se escribe en los registros del sistema ni en el informe de diagnóstico.
- El nombre del lugar sale de una lista de localidades que viene dentro de la app: no se consulta a ningún servicio para eso.
- Si quitás el permiso, el widget sigue con el último lugar guardado.

## Qué se guarda en el teléfono

La configuración de cada widget, el último clima y el pronóstico de los próximos tres días, y datos de diagnóstico (horarios de actualización y errores). Todo queda en el almacenamiento privado de la app y se borra al desinstalarla. No se incluye en las copias de seguridad.

## Informe de diagnóstico

El botón "Copiar informe" copia al portapapeles horarios, errores, la fuente en uso, la versión y el estado de batería y permisos. No incluye coordenadas ni claves. Solo sale del teléfono si vos lo pegás en algún lado.

## Contacto

Dudas o problemas: https://github.com/EzequielPA4/zonda-widget-android/issues
