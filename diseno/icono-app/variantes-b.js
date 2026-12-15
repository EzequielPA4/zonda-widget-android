// Variantes de la idea B (Z de viento) con un sol que diga "clima". Uso: node variantes-b.js salida.html
'use strict';
const fs = require('fs');

const BG = '<defs><linearGradient id="cielo" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="108" y2="108"><stop offset="0" stop-color="#3C5A8A"/><stop offset=".55" stop-color="#6B5A7E"/><stop offset="1" stop-color="#E08A5A"/></linearGradient></defs><rect width="108" height="108" fill="url(#cielo)"/>';
const Z = 'M34 40H72L38 74H70A7 7 0 1 0 63 67';
const stroke = (d, w, c) => `<path d="${d}" fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"/>`;
// La Z con un borde del color del fondo, para que se separe del sol.
const zed = (f, bg, w = 7) => stroke(Z, w + 6, bg) + stroke(Z, w, f);
const rays = (cx, cy, r1, r2, n, c, w, from = 0, to = 360) => Array.from({ length: n }, (_, k) => {
  const g = (from + (to - from) * k / (n - 1)) * Math.PI / 180;
  return `<line x1="${cx + r1 * Math.cos(g)}" y1="${cy + r1 * Math.sin(g)}" x2="${cx + r2 * Math.cos(g)}" y2="${cy + r2 * Math.sin(g)}" stroke="${c}" stroke-width="${w}" stroke-linecap="round"/>`;
}).join('');

const IDEAS = [
  {
    name: 'B1 · Sol detrás de la Z', note: 'Un sol grande con rayos asoma por detrás de la esquina superior de la Z.',
    fg: (f, s, bg) => `<circle cx="70" cy="38" r="13" fill="${s}"/>` + rays(70, 38, 17, 22, 8, s, 3.4, 0, 315) + zed(f, bg),
  },
  {
    name: 'B2 · El trazo nace en el sol', note: 'El trazo de arriba de la Z sale de un sol con rayos, como una ráfaga que nace del cielo.',
    fg: (f, s, bg) => stroke('M42 40H72L38 74H70A7 7 0 1 0 63 67', 7, f) + `<circle cx="33" cy="40" r="9" fill="${s}"/>` + rays(33, 40, 13, 17.5, 7, s, 3, 60, 300),
  },
  {
    name: 'B3 · Z sobre el disco solar', note: 'La Z en primer plano sobre un sol entero, como un medallón. Es la que más dice "clima" de lejos.',
    fg: (f, s, bg) => `<circle cx="56" cy="54" r="24" fill="${s}"/>` + zed(f, bg),
  },
];

const icon = (idea, size, mode) => {
  const id = `m${size}${mode}${idea.name[1]}`;
  const clip = `<clipPath id="${id}"><rect width="108" height="108" rx="${mode === 'redondo' ? 54 : 26}"/></clipPath>`;
  const body = mode === 'mono'
    ? `<rect width="108" height="108" fill="#DDE3EA"/>${idea.fg('#2A3440', '#2A3440', '#DDE3EA')}`
    : `${BG}${idea.fg('#FFFFFF', '#FFD27A', 'url(#cielo)')}`;
  return `<svg width="${size}" height="${size}" viewBox="0 0 108 108"><defs>${clip}</defs><g clip-path="url(#${id})">${body}</g></svg>`;
};

const cards = IDEAS.map(i => `<section><h2>${i.name}</h2><div class="row">${icon(i, 168, 'redondo')}${icon(i, 168, 'cuadrado')}${icon(i, 168, 'mono')}` +
  `<div class="smalls">${icon(i, 48, 'redondo')}${icon(i, 32, 'redondo')}${icon(i, 32, 'mono')}</div></div><p>${i.note}</p></section>`).join('');

fs.writeFileSync(process.argv[2] || 'variantes-b.html', `<!doctype html><meta charset="utf-8"><style>
body{margin:0;padding:20px;background:#eef0f3;font:14px Roboto,'Segoe UI',sans-serif;width:1100px;color:#222}
h1{font-size:20px;margin:0 0 4px}h2{font-size:16px;margin:0 0 10px}p{margin:10px 0 0;color:#444}
section{background:#fff;border-radius:16px;padding:16px;margin-top:14px}
.row{display:flex;gap:22px;align-items:center}.smalls{display:flex;gap:18px;align-items:center;margin-left:12px;padding:14px;border-radius:12px;background:#1d2430}
</style><h1>ZONDA · la Z con sol</h1><p>Cada variante: máscara redonda, máscara cuadrada, versión monocroma y, sobre fondo oscuro, 48 y 32 px.</p>${cards}`);
