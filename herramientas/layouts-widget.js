// Genera los layouts del widget (app/src/main/res/layout/widget_*.xml).
// Uso: node herramientas/layouts-widget.js
// Se generan para que los cinco tamaños compartan ids y estilos sin copiar a mano.
'use strict';
const fs = require('fs'), path = require('path');
const OUT = path.join(__dirname, '..', 'app', 'src', 'main', 'res', 'layout');

const attrs = o => Object.entries(o).filter(([, v]) => v != null).map(([k, v]) => `\n    ${k.includes(':') || k === 'style' ? k : 'android:' + k}="${v}"`).join('');
const el = (tag, o, kids) => kids && kids.length ? `<${tag}${attrs(o)}>\n${kids.flat(9).filter(Boolean).join('\n')}\n</${tag}>` : `<${tag}${attrs(o)} />`;
const col = (o, ...k) => el('LinearLayout', { orientation: 'vertical', layout_width: 'match_parent', layout_height: 'wrap_content', ...o }, k);
const row = (o, ...k) => el('LinearLayout', { orientation: 'horizontal', layout_width: 'match_parent', layout_height: 'wrap_content', gravity: 'center_vertical', ...o }, k);
// Las vistas remotas no aceptan View: los espacios son FrameLayout vacíos.
const space = (o = {}) => el('FrameLayout', { layout_width: '0dp', layout_height: '0dp', layout_weight: '1', ...o });
const text = (id, style, size, o = {}) => el('TextView', { id: id && `@+id/${id}`, style: `@style/${style}`, textSize: size, ...o });
const clock = size => el('TextClock', { id: '@+id/clock', style: '@style/W.Clock', textSize: size, text: '12:44' });
const date = (size, o = {}) => text('date', 'W', size, { text: 'Mar 15 dic', ...o });
const img = (id, w, h, o = {}) => el('ImageView', { id: `@+id/${id}`, style: '@style/W.Icon', layout_width: w, layout_height: h, ...o });
const icon = s => img('icon', s, s, { src: '@drawable/preview_sky', contentDescription: '@string/cond_clear' });
const temp = (size, o = {}) => text('temp', 'W.Temp', size, { text: '27°C', ...o });
// La ruedita y, encima, una rueda que gira mientras se actualiza (oculta de entrada).
const refresh = (s = '32dp') => el('FrameLayout', { layout_width: s, layout_height: s }, [
  img('refresh', 'match_parent', 'match_parent', { src: '@drawable/ic_refresh', padding: '6dp', contentDescription: '@string/widget_refresh' }),
  el('ProgressBar', { id: '@+id/refreshing', layout_width: 'match_parent', layout_height: 'match_parent', padding: '5dp', indeterminate: 'true', visibility: 'gone', contentDescription: '@string/widget_refreshing' }),
]);
const fact = (n, o = {}, label = '12sp', value = '14sp') => col({ layout_width: '0dp', layout_weight: o.weight || '1', ...(o.extra || {}) },
  text(`f${n}_label`, 'W.Label', label, { text: SAMPLE[n - 1][0] }), text(`f${n}_value`, 'W.Value', value, { text: SAMPLE[n - 1][1] }));
const SAMPLE = [['Viento NE', '7 km/h ↙'], ['Humedad', '50 %'], ['Sensación', '30°'], ['Visibilidad', '+10 km'], ['Índice UV', '7 · Alto'], ['Presión', '1014 hPa'], ['Rocío', '15°'], ['Lluvia hoy', '6 %']];
const W4 = ['1.4', '1.05', '0.95', '0.98'];
const grid = (label, value, gap) => el('LinearLayout', { id: '@+id/pane_grid', orientation: 'vertical', layout_width: 'match_parent', layout_height: 'wrap_content', background: '@drawable/widget_glass_pane', paddingStart: '12dp', paddingEnd: '12dp', paddingTop: gap, paddingBottom: gap }, [
  row({ gravity: 'top' }, [1, 2, 3, 4].map(n => fact(n, { weight: W4[n - 1] }, label, value))),
  el('FrameLayout', { layout_width: '0dp', layout_height: gap }),
  row({ gravity: 'top' }, [5, 6, 7, 8].map(n => fact(n, { weight: W4[n - 5] }, label, value))),
]);
// Una fila "etiqueta ... valor" para los tamaños angostos.
const line = (n, size) => row({ layout_height: '0dp', layout_weight: '1' }, text(`f${n}_label`, 'W.Label', size, { layout_width: '0dp', layout_weight: '1', text: SAMPLE[n - 1][0] }), text(`f${n}_value`, 'W', size, { text: SAMPLE[n - 1][1] }));
const times = (size, o = {}) => row({ ...o }, text('rise', 'W', size, { text: '↑ 6:06', contentDescription: '@string/sunrise' }), space(), text('set', 'W', size, { text: '↓ 20:17', contentDescription: '@string/sunset' }));
const arc = (w, h, o = {}) => img('sun_arc', w, h, { ...o, src: '@drawable/preview_arc', contentDescription: '@string/sun_up' });
const moon = s => img('moon', s, s, { src: '@drawable/preview_moon', contentDescription: '@string/moon_waxing' });
const root = (o, ...k) => `<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por herramientas/layouts-widget.js. No editar a mano. -->
` + el('FrameLayout', { 'xmlns:android': 'http://schemas.android.com/apk/res/android', 'xmlns:tools': 'http://schemas.android.com/tools',
  // A propósito: números grandes en dp (la letra grande no los desborda), textos de ejemplo para la vista previa
  // del selector, espacios vacíos (las vistas remotas no aceptan Space) y sin compound drawables.
  'tools:ignore': 'SpUsage,UseCompoundDrawables,DisableBaselineAlignment,HardcodedText,UselessLeaf,NestedWeights,UselessParent', id: '@android:id/background', layout_width: 'match_parent', layout_height: 'match_parent', layoutDirection: 'ltr' }, [
  // El fondo es una imagen aparte para poder cambiar su opacidad sin tocar el texto.
  el('ImageView', { id: '@+id/bg', layout_width: 'match_parent', layout_height: 'match_parent', scaleType: 'fitXY', src: '@drawable/widget_glass_bg', importantForAccessibility: 'no' }),
  el('LinearLayout', { id: '@+id/content', orientation: 'vertical', layout_width: 'match_parent', layout_height: 'match_parent', ...o }, k)]);

const smallHead = () => [clock('44dp'), date('15sp', { layout_marginTop: '4dp' }),
  row({ layout_marginTop: '6dp' }, icon('30dp'), temp('30dp', { layout_marginStart: '6dp' }), space(), refresh()),
  text('place_line', 'W.Soft', '13sp', { layout_width: 'match_parent', text: 'Córdoba · 29° / 16°', layout_marginTop: '2dp' })];
// Todo el texto del widget va en dp: con la letra grande del sistema los textos se cortaban o se encimaban.
// El tamaño del widget lo fija el launcher, así que el texto acompaña al widget y no a la letra del sistema.
const LAYOUTS = {
  // 2 × 2 bajo: hora, fecha, clima y lugar.
  // El lugar va siempre, aun en el más chico.
  widget_mini: root({ paddingStart: '14dp', paddingEnd: '10dp', paddingTop: '12dp', paddingBottom: '10dp' },
    clock('36dp'), date('13sp', { layout_marginTop: '2dp' }),
    row({ layout_marginTop: '4dp' }, icon('24dp'), temp('24dp', { layout_marginStart: '5dp' }), space(), refresh('30dp')),
    text('place_line', 'W.Soft', '12sp', { layout_width: 'match_parent', text: 'Córdoba · 29° / 16°', layout_marginTop: '2dp' })),

  // 2 × 2 con más alto: suma viento y humedad.
  widget_small: root({ padding: '16dp' }, smallHead(),
    col({ layout_height: '0dp', layout_weight: '1', layout_marginTop: '6dp' }, line(1, '13sp'), line(2, '13sp'))),

  // Bajo y ancho (4 × 1): todo en una fila.
  widget_flat: root({ paddingStart: '16dp', paddingEnd: '12dp', paddingTop: '10dp', paddingBottom: '10dp', gravity: 'center_vertical' },
    row({},
      col({ layout_width: 'wrap_content' }, clock('34dp'), date('12sp', { style: '@style/W.Soft' })),
      space(), icon('32dp'),
      col({ layout_width: 'wrap_content', layout_marginStart: '8dp', gravity: 'end' }, temp('26dp'), text('place_line', 'W.Soft', '12sp', { text: 'Córdoba · 29° / 16°', maxWidth: '150dp' })),
      refresh())),

  // Ancho (4 × 2): hora y clima, los ocho datos, y sol con luna abajo.
  widget_wide: root({ paddingStart: '16dp', paddingEnd: '16dp', paddingTop: '12dp', paddingBottom: '10dp' },
    row({ gravity: 'bottom' },
      clock('46dp'),
      col({ layout_width: '0dp', layout_weight: '1', layout_marginStart: '10dp', paddingBottom: '4dp' }, date('14sp'), text('state', 'W.Soft', '12sp', { text: 'Despejado', layout_marginTop: '3dp' })),
      col({ layout_width: 'wrap_content', gravity: 'end', paddingBottom: '4dp' },
        row({ layout_width: 'wrap_content' }, icon('28dp'), temp('28dp', { layout_marginStart: '6dp' })),
        text('place_line', 'W.Soft', '12sp', { text: 'Córdoba · 29° / 16°', maxWidth: '170dp', layout_marginTop: '2dp' }))),
    space({ layout_width: 'match_parent' }),
    grid('12sp', '14sp', '7dp'),
    space({ layout_width: 'match_parent' }),
    row({},
      arc('76dp', '28dp'),
      text('rise', 'W', '12sp', { text: '↑ 6:06', layout_marginStart: '6dp', contentDescription: '@string/sunrise' }),
      text('set', 'W', '12sp', { text: '↓ 20:17', layout_marginStart: '8dp', contentDescription: '@string/sunset' }),
      space(), moon('20dp'),
      text('moon_pct', 'W', '12sp', { text: '34 % creciente', layout_marginStart: '6dp' }),
      refresh())),

  // Alto (2 × 4): hora, clima, arco del sol, datos en filas y luna.
  widget_tall: root({ padding: '16dp' },
    clock('46dp'), date('14sp', { layout_marginTop: '2dp' }),
    row({ layout_marginTop: '6dp' }, icon('28dp'), temp('26dp', { layout_marginStart: '6dp' }), space(), refresh()),
    text('state', 'W', '12sp', { text: 'Despejado', layout_marginTop: '2dp' }),
    text('place_line', 'W.Soft', '12sp', { layout_width: 'match_parent', text: 'Córdoba · 29° / 16°', layout_marginTop: '2dp' }),
    arc('match_parent', '44dp'),
    times('13sp', { layout_marginTop: '2dp' }),
    col({ layout_height: '0dp', layout_weight: '1', layout_marginTop: '6dp' }, line(1, '13sp'), line(2, '13sp'), line(3, '13sp'), line(4, '13sp')),
    el('FrameLayout', { id: '@+id/divider', layout_width: 'match_parent', layout_height: '1dp', background: '@color/glass_rim', layout_marginTop: '6dp', layout_marginBottom: '8dp' }),
    row({}, moon('36dp'), col({ layout_width: '0dp', layout_weight: '1', layout_marginStart: '10dp' },
      text('moon_phase', 'W', '14sp', { text: 'Creciente' }), text('moon_pct', 'W.Soft', '12sp', { text: '34 %', layout_marginTop: '3dp' })))),

  // Grande (4 × 4): tres capas de vidrio.
  widget_large: root({ padding: '16dp' },
    row({}, date('15sp', { id: '@+id/date_long', text: 'Martes 15 de diciembre', layout_width: '0dp', layout_weight: '1' }), refresh()),
    row({},
      clock('60dp'), space(),
      col({ layout_width: 'wrap_content', gravity: 'end' },
        row({ layout_width: 'wrap_content' }, icon('34dp'), temp('32dp', { layout_marginStart: '6dp' })),
        text('state', 'W', '14sp', { text: 'Despejado', layout_marginTop: '4dp' }),
        text('place_line', 'W.Soft', '12sp', { text: 'Córdoba · 29° / 16°', maxWidth: '170dp', layout_marginTop: '4dp' }))),
    space({ layout_width: 'match_parent' }),
    grid('12sp', '15sp', '12dp'),
    space({ layout_width: 'match_parent' }),
    row({ gravity: 'top' },
      col({ id: '@+id/pane_sun', layout_width: '0dp', layout_weight: '1', background: '@drawable/widget_glass_pane', padding: '12dp', layout_marginEnd: '5dp' },
        text('sun_title', 'W.Soft', '12sp', { text: 'Sol · 14 h 11 min' }),
        arc('match_parent', '50dp', { layout_marginTop: '6dp' }),
        times('12sp', { layout_marginTop: '4dp' })),
      col({ id: '@+id/pane_moon', layout_width: '0dp', layout_weight: '1', background: '@drawable/widget_glass_pane', padding: '12dp', layout_marginStart: '5dp' },
        row({}, moon('40dp'), col({ layout_width: 'wrap_content', layout_marginStart: '10dp' }, text('moon_pct', 'W', '16sp', { text: '34 %' }), text('moon_phase', 'W.Soft', '12sp', { text: 'Creciente', layout_marginTop: '3dp' }))),
        text('moon_full', 'W.Soft', '12sp', { text: 'Llena el 23 dic', layout_marginTop: '8dp' }),
        row({ layout_marginTop: '8dp' }, text('moon_rise', 'W', '12sp', { text: '↑ 11:44', contentDescription: '@string/moon_rise' }), text('moon_set', 'W', '12sp', { text: '↓ 0:13', layout_marginStart: '10dp', contentDescription: '@string/moon_set' }))))),
};

// Dos versiones de cada diseño: texto claro con sombra oscura, y texto oscuro (_dt) con sombra clara.
// La sombra no se puede cambiar desde el código en un widget, por eso va en el estilo.
const ids = {};
for (const [name, raw] of Object.entries(LAYOUTS)) {
  const xml = raw.replace(/textSize="(\d+)sp"/g, 'textSize="$1dp"');
  fs.writeFileSync(path.join(OUT, name + '.xml'), xml + '\n');
  fs.writeFileSync(path.join(OUT, name + '_dt.xml'), xml.replace(/@style\/W\b/g, '@style/WD') + '\n');
  const ink = [], soft = [];
  for (const m of xml.matchAll(/android:id="@\+id\/(\w+)"\s+style="@style\/W(\.\w+)?"/g)) {
    if (m[2] === '.Icon') continue;
    (m[2] === '.Soft' || m[2] === '.Label' ? soft : ink).push(m[1]);
  }
  ids[name] = { ink, soft };
}
const ktRows = Object.entries(ids).map(([n, v]) =>
  `        "${n}" to Texts(\n            intArrayOf(${v.ink.map(i => 'R.id.' + i).join(', ')}),\n            intArrayOf(${v.soft.map(i => 'R.id.' + i).join(', ')}),\n        ),`).join('\n');
const kt = `package io.github.ezequielpa4.zonda.widget

import io.github.ezequielpa4.zonda.R

// Generado por herramientas/layouts-widget.js. No editar a mano.
/** Textos de cada diseño según su color: principal o secundario. */
object WidgetIds {
    class Texts(val ink: IntArray, val soft: IntArray)

    val BY_LAYOUT: Map<String, Texts> = mapOf(
${ktRows}
    )
}
`;
fs.writeFileSync(path.join(__dirname, '..', 'app', 'src', 'main', 'java', 'io', 'github', 'ezequielpa4', 'zonda', 'widget', 'WidgetIds.kt'), kt);
console.log('layouts:', Object.keys(LAYOUTS).join(', '));

