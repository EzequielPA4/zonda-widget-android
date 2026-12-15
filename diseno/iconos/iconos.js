// Familia de íconos del clima de ZONDA. Grilla de 24 × 24.
// "i" es el color del texto del tema (forma principal) y "a" el acento (sol, rayo).
// Cada ícono se reconoce por la forma: el color solo acompaña.
'use strict';

const CLOUD = 'M7 19.5H17.2A3.8 3.8 0 0 0 17.9 11.97A5.6 5.6 0 0 0 7.2 10.6A4.5 4.5 0 0 0 7 19.5Z';
const cloud = (x = 0, y = 0, s = 1, c = 'i', knock = true) => ({ t: 'path', d: CLOUD, c, knock, tr: `translate(${x} ${y}) scale(${s})` });
const sun = (cx, cy, r, rays = true) => [
  { t: 'circle', cx, cy, r, c: 'a' },
  ...(rays ? Array.from({ length: 8 }, (_, k) => {
    const g = k * Math.PI / 4, r1 = r + 1.7, r2 = r + 3.1;
    return { t: 'line', x1: cx + r1 * Math.cos(g), y1: cy + r1 * Math.sin(g), x2: cx + r2 * Math.cos(g), y2: cy + r2 * Math.sin(g), c: 'a', w: 1.6 };
  }) : []),
];
// Luna creciente: un disco menos otro desplazado.
const moon = (cx, cy, r) => ({ t: 'path', c: 'a', d: `M${cx + r * 0.25} ${cy - r}A${r} ${r} 0 1 0 ${cx + r} ${cy + r * 0.45}A${r * 0.8} ${r * 0.8} 0 0 1 ${cx + r * 0.25} ${cy - r}Z` });
const lines = (pts, w = 1.9, c = 'i') => pts.map(([x1, y1, x2, y2]) => ({ t: 'line', x1, y1, x2, y2, c, w }));
const dots = (pts, r = 0.95, c = 'i') => pts.map(([cx, cy]) => ({ t: 'circle', cx, cy, r, c }));
const flake = (cx, cy, r = 1.7, c = 'i') => lines([0, 1, 2].map(k => { const g = k * Math.PI / 3 + Math.PI / 2; return [cx - r * Math.cos(g), cy - r * Math.sin(g), cx + r * Math.cos(g), cy + r * Math.sin(g)]; }), 1.5, c);
const bolt = (x, y) => ({ t: 'path', c: 'a', d: `M${x + 1.2} ${y}L${x - 2.6} ${y + 5.4}H${x + 0.2}L${x - 1.2} ${y + 9.6}L${x + 3.8} ${y + 3.6}H${x + 1}L${x + 3.2} ${y}Z` });
// Nube elevada para dejar lugar a lo que cae.
const up = () => cloud(1.7, -2.6, 0.86);

const ICONS = [
  ['despejado-dia', 'Despejado', sun(12, 12, 4.4)],
  ['despejado-noche', 'Despejado (noche)', [moon(12, 12, 7)]],
  ['casi-despejado-dia', 'Casi despejado', [...sun(10, 10, 3.8), cloud(6.2, 6.4, 0.62)]],
  ['casi-despejado-noche', 'Casi despejado (noche)', [moon(10, 9.6, 5.8), cloud(6.2, 6.4, 0.62)]],
  ['algo-nublado-dia', 'Algo nublado', [...sun(8.6, 8.6, 3.4), cloud(2.2, 2.8, 0.86)]],
  ['algo-nublado-noche', 'Algo nublado (noche)', [moon(9, 8.4, 5.4), cloud(2.2, 2.8, 0.86)]],
  ['nublado', 'Nublado', [cloud(-3.2, -3.4, 0.78, 'i2', false), cloud(0.6, 0.6, 0.95)]],
  ['niebla', 'Niebla', [cloud(1.7, -3.4, 0.86), ...lines([[4, 18.6, 16, 18.6], [7, 21.4, 20, 21.4]], 1.7)]],
  ['llovizna', 'Llovizna', [up(), ...dots([[8, 17.6], [12, 19.4], [16, 17.6], [10, 21.8], [14, 21.8]], 1.05)]],
  ['lluvia', 'Lluvia', [up(), ...lines([[9.2, 16.6, 7.8, 21.6], [13.2, 16.6, 11.8, 21.6], [17.2, 16.6, 15.8, 21.6]], 2)]],
  ['lluvia-intensa', 'Lluvia intensa', [up(), ...lines([[7.2, 16.4, 5.4, 23], [11, 16.4, 9.2, 23], [14.8, 16.4, 13, 23], [18.6, 16.4, 16.8, 23]], 2.1)]],
  ['lluvia-helada', 'Lluvia helada', [up(), ...lines([[7.8, 16.6, 6.4, 21.6], [18.2, 16.6, 16.8, 21.6]], 2), ...flake(12.2, 19.6, 2.3)]],
  ['chaparrones-dia', 'Chaparrones', [...sun(7.6, 6.6, 2.6), cloud(2.6, -0.6, 0.8), ...lines([[10.2, 18.2, 9, 22.2], [14.6, 18.2, 13.4, 22.2]], 2)]],
  ['chaparrones-noche', 'Chaparrones (noche)', [moon(8, 6.4, 4.2), cloud(2.6, -0.6, 0.8), ...lines([[10.2, 18.2, 9, 22.2], [14.6, 18.2, 13.4, 22.2]], 2)]],
  ['tormenta', 'Tormenta', [up(), bolt(12, 13.4)]],
  ['tormenta-granizo', 'Tormenta con granizo', [up(), bolt(11.6, 13.4), ...dots([[17.4, 18], [19, 21.8], [6.2, 18], [7.2, 21.8]], 1.45)]],
  ['nieve', 'Nieve', [up(), ...flake(7.6, 18.6, 2.1), ...flake(16.4, 18.6, 2.1), ...flake(12, 21.6, 2.1)]],
  ['viento-fuerte', 'Viento fuerte', [{ t: 'path', c: 'i', w: 1.8, d: 'M3 9H14.2A2.8 2.8 0 1 0 11.4 6.2M3 13.5H19A2.6 2.6 0 1 1 16.4 16.1M3 18H10.6A2.2 2.2 0 1 1 8.4 20.2' }]],
  ['desconocido', 'Sin dato', [{ t: 'circle', cx: 12, cy: 12, r: 7.5, c: 'i', w: 1.6, fill: 'none', dash: '2.2 2.6' }, ...lines([[8.8, 12, 15.2, 12]], 1.8)]],
].map(([id, label, parts]) => ({ id, label, parts: [parts].flat(3) }));

const color = (c, theme) => c === 'a' ? theme.acc : c === 'i2' ? theme.ink2 : theme.ink;
let seq = 0;
function svg(icon, theme, size) {
  const n = v => Math.round(v * 100) / 100;
  const k0 = icon.parts.findIndex(p => p.knock), id = 'g' + (++seq);
  const front = k0 < 0 ? null : icon.parts[k0];
  const defs = front && k0 > 0 ? `<defs><mask id="${id}" maskUnits="userSpaceOnUse" x="0" y="0" width="24" height="24"><rect width="24" height="24" fill="#fff"/><path d="${front.d}" transform="${front.tr}" fill="#000" stroke="#000" stroke-width="${n(2.4 / parseFloat(front.tr.split('scale(')[1]))}" stroke-linejoin="round"/></mask></defs>` : '';
  const draw = icon.parts.map(p => {
    const k = color(p.c, theme), tr = p.tr ? ` transform="${p.tr}"` : '';
    if (p.t === 'line') return `<line x1="${n(p.x1)}" y1="${n(p.y1)}" x2="${n(p.x2)}" y2="${n(p.y2)}" stroke="${k}" stroke-width="${p.w}" stroke-linecap="round"${tr}/>`;
    if (p.t === 'circle') return p.fill === 'none'
      ? `<circle cx="${p.cx}" cy="${p.cy}" r="${p.r}" fill="none" stroke="${k}" stroke-width="${p.w}" stroke-dasharray="${p.dash || ''}" stroke-linecap="round"/>`
      : `<circle cx="${n(p.cx)}" cy="${n(p.cy)}" r="${p.r}" fill="${k}"${tr}/>`;
    return p.w ? `<path d="${p.d}" fill="none" stroke="${k}" stroke-width="${p.w}" stroke-linecap="round" stroke-linejoin="round"${tr}/>`
      : `<path d="${p.d}" fill="${k}"${tr}/>`;
  });
  const body = defs ? defs + `<g mask="url(#${id})">${draw.slice(0, k0).join('')}</g>` + draw.slice(k0).join('') : draw.join('');
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 24 24" role="img" aria-label="${icon.label}">${body}</svg>`;
}

module.exports = { ICONS, svg };

