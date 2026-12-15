// Ícono definitivo de ZONDA (Z con sol y nubes, a partir del boceto de Ezequiel).
// Genera la vista previa en SVG y los drawables vectoriales del ícono adaptable.
// Uso: node icono-final.js <carpeta res de la app> <salida.html>
'use strict';
const fs = require('fs'), path = require('path');

const SKY = [['0', '#33498A'], ['0.55', '#6A4F7E'], ['1', '#F28A3C']];
const CLOUD = [['0', '#8E86BC'], ['0.5', '#B98AA0'], ['1', '#F6B07A']];
// Nubes del fondo: dos capas de cúmulos que ocupan el borde de abajo.
const CLOUDS_BACK = 'M0,66C8,60 18,60 26,65C30,57 42,57 46,66C49,64 54,64 57,67L57,108L0,108Z M54,74C59,66 71,65 77,71C82,64 96,63 108,69L108,108L54,108Z';
const CLOUDS_FRONT = 'M0,78C8,72 19,72 25,79C31,72 43,72 48,80C55,74 67,74 71,81C77,75 90,73 98,79C102,77 105,77 108,78L108,108L0,108Z';
// Z de viento: trazo de arriba, diagonal, trazo de abajo que termina en rulo.
const Z = 'M31,38H70L34,76H62A10,10 0,0 0,62 56A4.6,4.6 0,0 0,62 65.2';
// Parte de la Z que pasa delante del sol: ahí lleva un contorno del color del cielo.
const Z_NEAR_SUN = 'M56,38H70L60,48';
// Todo se dibuja en 108 y se achica al centro: el launcher solo muestra los 72 del medio.
const K = 0.66, T = 54 * (1 - K);
const SUN = { cx: 74, cy: 35, r: 11 };
const RAYS = [-160, -120, -80, -40, 0, 40].map(a => {
  const g = a * Math.PI / 180, r1 = SUN.r + 5, r2 = SUN.r + 10;
  const p = v => Math.round(v * 100) / 100;
  return `M${p(SUN.cx + r1 * Math.cos(g))},${p(SUN.cy + r1 * Math.sin(g))}L${p(SUN.cx + r2 * Math.cos(g))},${p(SUN.cy + r2 * Math.sin(g))}`;
}).join('');
const SUN_DISC = `M${SUN.cx - SUN.r},${SUN.cy}a${SUN.r},${SUN.r} 0,1 0,${2 * SUN.r},0a${SUN.r},${SUN.r} 0,1 0,${-2 * SUN.r},0Z`;

// ---------- Vista previa SVG ----------
const grad = (id, stops, x1, y1, x2, y2) => `<linearGradient id="${id}" gradientUnits="userSpaceOnUse" x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}">${stops.map(([o, c]) => `<stop offset="${o}" stop-color="${c}"/>`).join('')}</linearGradient>`;
const svgIcon = (size, shape, mono = false) => {
  const rx = shape === 'circle' ? 54 : 26, id = `c${size}${shape}${mono ? 'm' : ''}`;
  const bg = mono ? '<rect width="108" height="108" fill="#DDE3EA"/>'
    : `<rect width="108" height="108" fill="url(#sky)"/><path d="${CLOUDS_BACK}" fill="url(#cloud)" opacity=".75"/><path d="${CLOUDS_FRONT}" fill="url(#cloud)"/>`;
  const ink = mono ? '#2A3440' : '#FFFFFF', sun = mono ? '#2A3440' : '#FFD266', halo = mono ? '#DDE3EA' : 'url(#sky)';
  const fg = `<path d="${RAYS}" stroke="${sun}" stroke-width="3.6" stroke-linecap="round"/><path d="${SUN_DISC}" fill="${sun}"/>` +
    `<path d="${Z_NEAR_SUN}" fill="none" stroke="${halo}" stroke-width="15" stroke-linecap="round" stroke-linejoin="round"/>` +
    `<path d="${Z}" fill="none" stroke="${ink}" stroke-width="7.4" stroke-linecap="round" stroke-linejoin="round"/>`;
  return `<svg width="${size}" height="${size}" viewBox="18 18 72 72"><defs>${grad('sky', SKY, 0, 0, 108, 108)}${grad('cloud', CLOUD, 0, 70, 108, 108)}<clipPath id="${id}"><rect x="18" y="18" width="72" height="72" rx="${rx * 72 / 108}"/></clipPath></defs><g clip-path="url(#${id})">${bg}<g transform="translate(${T} ${T}) scale(${K})">${fg}</g></g></svg>`;
};

// ---------- Drawables de Android ----------
const vGrad = (stops, x1, y1, x2, y2) => `<aapt:attr name="android:fillColor"><gradient android:type="linear" android:startX="${x1}" android:startY="${y1}" android:endX="${x2}" android:endY="${y2}">${stops.map(([o, c]) => `<item android:offset="${o}" android:color="#FF${c.slice(1)}"/>`).join('')}</gradient></aapt:attr>`;
const vector = body => `<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por diseno/icono-app/icono-final.js. No editar a mano. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
${body}
</vector>
`;
const background = vector(
  `    <path android:pathData="M0,0H108V108H0Z">${vGrad(SKY, 0, 0, 108, 108)}</path>
    <path android:pathData="${CLOUDS_BACK}" android:fillAlpha="0.75">${vGrad(CLOUD, 0, 70, 108, 108)}</path>
    <path android:pathData="${CLOUDS_FRONT}">${vGrad(CLOUD, 0, 70, 108, 108)}</path>`);
// En el ícono adaptable el contorno de la Z se logra con el color del cielo detrás del sol.
const group = b => `    <group android:translateX="${T}" android:translateY="${T}" android:scaleX="${K}" android:scaleY="${K}">
${b}
    </group>`;
const foreground = (ink, sun, withHalo) => vector(group(`    <path android:pathData="${RAYS}" android:strokeColor="${sun}" android:strokeWidth="3.6" android:strokeLineCap="round"/>
    <path android:pathData="${SUN_DISC}" android:fillColor="${sun}"/>
${withHalo ? `    <path android:pathData="${Z_NEAR_SUN}" android:strokeWidth="15" android:strokeLineCap="round" android:strokeLineJoin="round">
        <aapt:attr name="android:strokeColor"><gradient android:type="linear" android:startX="0" android:startY="0" android:endX="108" android:endY="108">${SKY.map(([o, c]) => `<item android:offset="${o}" android:color="#FF${c.slice(1)}"/>`).join('')}</gradient></aapt:attr>
    </path>
` : ''}    <path android:pathData="${Z}" android:strokeColor="${ink}" android:strokeWidth="7.4" android:strokeLineCap="round" android:strokeLineJoin="round"/>`));

const [res, html] = process.argv.slice(2);
if (res) {
  fs.writeFileSync(path.join(res, 'drawable', 'ic_launcher_background.xml'), background);
  fs.writeFileSync(path.join(res, 'drawable', 'ic_launcher_foreground.xml'), foreground('#FFFFFFFF', '#FFFFD266', true));
  // Monocromo: el sistema tiñe la forma; el sol se separa de la Z con un hueco.
  fs.writeFileSync(path.join(res, 'drawable', 'ic_launcher_monochrome.xml'), vector(group(
    `    <path android:pathData="${RAYS}" android:strokeColor="#FF000000" android:strokeWidth="3.6" android:strokeLineCap="round"/>
    <path android:pathData="${SUN_DISC}" android:fillColor="#FF000000"/>
    <path android:pathData="${Z}" android:strokeColor="#FF000000" android:strokeWidth="7.4" android:strokeLineCap="round" android:strokeLineJoin="round"/>`)));
}
if (html) {
  fs.writeFileSync(html, `<!doctype html><meta charset="utf-8"><style>body{margin:0;padding:20px;background:#eef0f3;font:14px Roboto,'Segoe UI',sans-serif;width:900px}
.row{display:flex;gap:22px;align-items:center}.dark{display:flex;gap:18px;align-items:center;padding:14px;border-radius:12px;background:#1d2430}</style>
<h2>ZONDA · ícono final (vector)</h2><div class="row">${svgIcon(168, 'circle')}${svgIcon(168, 'rounded')}${svgIcon(168, 'rounded', true)}<div class="dark">${svgIcon(48, 'circle')}${svgIcon(32, 'circle')}${svgIcon(32, 'rounded', true)}</div></div>`);
}
