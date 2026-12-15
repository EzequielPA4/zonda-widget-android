// Tres ideas de ícono de la app ZONDA. Grilla de ícono adaptable de 108 × 108, con zona segura en el círculo de 66.
// Uso: node ideas.js salida.html
'use strict';
const fs = require('fs');

const BG = '<defs><linearGradient id="cielo" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="108" y2="108"><stop offset="0" stop-color="#3C5A8A"/><stop offset=".55" stop-color="#6B5A7E"/><stop offset="1" stop-color="#E08A5A"/></linearGradient></defs><rect width="108" height="108" fill="url(#cielo)"/>';

// Cada idea dibuja su primer plano con dos tintas: "f" (forma) y "s" (sol o acento).
const halo = (d, w, bg) => '<path d="' + d + '" fill="none" stroke="' + bg + '" stroke-width="' + (w + 6) + '" stroke-linecap="round" stroke-linejoin="round"/>';
const line = (d, w, f) => '<path d="' + d + '" fill="none" stroke="' + f + '" stroke-width="' + w + '" stroke-linecap="round" stroke-linejoin="round"/>';
const IDEAS = [
  {
    name: 'A · Ráfaga y sol', note: 'Un sol bajo atravesado por dos ráfagas que terminan en rulo. Se lee como "viento a pleno cielo".',
    fg: (f, s, bg) => `<circle cx="64" cy="42" r="16" fill="${s}"/>` + ["M28 58H68A8 8 0 1 0 60 50", "M36 72H74A7 7 0 1 1 67 79"].map(d => halo(d, 6.5, bg) + line(d, 6.5, f)).join(""),
  },
  {
    name: 'B · Z de viento', note: 'La letra Z hecha con tres trazos de viento; el último se enrosca. Funciona como monograma.',
    fg: (f, s, bg) => line("M34 38H72L38 72H70A7 7 0 1 0 63 65", 7, f) + `<circle cx="77" cy="34" r="5.5" fill="${s}"/>`,
  },
  {
    name: 'C · Arco del día', note: 'El arco del sol del widget con el sol en lo alto y una ráfaga que cruza el horizonte. Une el ícono con el diseño.',
    fg: (f, s, bg) => line("M30 64A24 24 0 0 1 78 64", 4, f) + `<circle cx="54" cy="40" r="10" fill="${s}" stroke="${bg}" stroke-width="5" paint-order="stroke"/>` + ["M24 64H68A7 7 0 1 0 61 57", "M38 76H84"].map(d => halo(d, 5.5, bg) + line(d, 5.5, f)).join(""),
  },
];

const icon = (idea, size, mode) => {
  const clip = `<clipPath id="m${size}${mode}"><rect width="108" height="108" rx="${mode === 'redondo' ? 54 : 26}"/></clipPath>`;
  if (mode === 'mono') return `<svg width="${size}" height="${size}" viewBox="0 0 108 108"><defs>${clip}</defs><g clip-path="url(#m${size}${mode})"><rect width="108" height="108" fill="#DDE3EA"/>${idea.fg('#2A3440', '#2A3440', '#DDE3EA')}</g></svg>`;
  return `<svg width="${size}" height="${size}" viewBox="0 0 108 108"><defs>${clip}</defs><g clip-path="url(#m${size}${mode})">${BG}${idea.fg('#FFFFFF', '#FFD27A', 'url(#cielo)')}</g></svg>`;
};

const cards = IDEAS.map(i => `<section><h2>${i.name}</h2><div class="row">${icon(i, 168, 'redondo')}${icon(i, 168, 'cuadrado')}${icon(i, 168, 'mono')}` +
  `<div class="smalls">${icon(i, 48, 'redondo')}${icon(i, 32, 'redondo')}${icon(i, 32, 'mono')}</div></div><p>${i.note}</p></section>`).join('');

fs.writeFileSync(process.argv[2] || 'ideas.html', `<!doctype html><meta charset="utf-8"><style>
body{margin:0;padding:20px;background:#eef0f3;font:14px Roboto,'Segoe UI',sans-serif;width:1100px;color:#222}
h1{font-size:20px;margin:0 0 4px}h2{font-size:16px;margin:0 0 10px}p{margin:10px 0 0;color:#444}
section{background:#fff;border-radius:16px;padding:16px;margin-top:14px}
.row{display:flex;gap:22px;align-items:center}.smalls{display:flex;gap:18px;align-items:center;margin-left:12px;padding:14px;border-radius:12px;background:#1d2430}
</style><h1>ZONDA · tres ideas de ícono</h1><p>Cada idea: máscara redonda, máscara cuadrada, versión monocroma para íconos temáticos y, sobre fondo oscuro, tamaños de 48 y 32 px.</p>${cards}`);
