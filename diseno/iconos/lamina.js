// Arma la lámina con todos los íconos sobre los seis temas. Uso: node lamina.js salida.html
'use strict';
const fs = require('fs');
const { ICONS, svg } = require('./iconos');

const busy = 'repeating-linear-gradient(35deg,#2f6f4f 0 14px,#e8d27a 14px 22px,#7a3f2a 22px 34px,#cfe3f0 34px 40px,#203a6a 40px 56px),' +
  'radial-gradient(circle at 20% 30%,#fff 0 40px,transparent 41px)';
const THEMES = [
  { name: 'Vidrio ahumado', bg: 'linear-gradient(135deg,#5C564C,#58432F 35%,#61461F 70%,#29231B)', ink: '#FFFFFF', ink2: '#CBBFAF', acc: '#FFCF66' },
  { name: 'Transparente · fondo oscuro', bg: 'linear-gradient(160deg,#0d1b2a,#1b263b 50%,#22333b)', ink: '#FFFFFF', ink2: 'rgba(255,255,255,.62)', acc: '#FFCF66', shadow: 'rgba(0,0,0,.55)' },
  { name: 'Transparente · fondo claro', bg: 'linear-gradient(160deg,#f6f3ea,#e7eef5 60%,#fdfdfd)', ink: '#1E1E1E', ink2: 'rgba(30,30,30,.55)', acc: '#B86A00', shadow: 'rgba(255,255,255,.7)' },
  { name: 'Transparente · fondo con detalle', bg: busy, ink: '#FFFFFF', ink2: 'rgba(255,255,255,.7)', acc: '#FFD36B', shadow: 'rgba(0,0,0,.75)' },
  { name: 'Adaptable (ejemplo verde)', bg: 'linear-gradient(135deg,#1f2b22,#2d3b2f)', ink: '#DCE7D6', ink2: '#9FB09A', acc: '#C3DD8F' },
  { name: 'Bordó', bg: 'linear-gradient(135deg,#5E1A2E,#3a1a33 50%,#121a35)', ink: '#FFFFFF', ink2: '#D9B9C2', acc: '#FFCF66' },
  { name: 'Oscuro puro', bg: '#000', ink: '#FFFFFF', ink2: '#9A9A9A', acc: '#FFCF66' },
  { name: 'Claro', bg: '#F3F0EA', ink: '#222222', ink2: '#8A857D', acc: '#C27400' },
];

const cell = (ic, t) => `<figure><div class="big" style="${t.shadow ? `filter:drop-shadow(0 0 1.2px ${t.shadow}) drop-shadow(0 1px 2px ${t.shadow})` : ''}">${svg(ic, t, 44)}</div>` +
  `<div class="small" style="${t.shadow ? `filter:drop-shadow(0 0 1px ${t.shadow})` : ''}">${svg(ic, t, 20)}</div></figure>`;
const labels = `<div class="row labels"><div class="name"></div>${ICONS.map(i => `<figure><span>${i.label}</span></figure>`).join('')}</div>`;
const rows = THEMES.map(t => `<div class="row" style="background:${t.bg};color:${t.ink}"><div class="name" style="${t.shadow ? `text-shadow:0 0 3px ${t.shadow}` : ''}">${t.name}</div>${ICONS.map(i => cell(i, t)).join('')}</div>`).join('');

fs.writeFileSync(process.argv[2] || 'lamina.html', `<!doctype html><meta charset="utf-8"><style>
body{margin:0;background:#c9ccd3;font:13px Roboto,'Segoe UI',sans-serif;padding:16px;width:1440px}
h1{font-size:18px;margin:0 0 4px}p{margin:0 0 12px;color:#333}
.row{display:flex;align-items:center;border-radius:14px;margin-bottom:8px;padding:8px 10px}
.labels{background:none;align-items:flex-end;padding-bottom:0}
.name{width:132px;flex:none;font-weight:500;font-size:12px;line-height:1.25}
figure{margin:0;width:62px;flex:none;display:flex;flex-direction:column;align-items:center;gap:6px}
figure span{font-size:10.5px;text-align:center;line-height:1.2;color:#222}
.small{height:20px}.big{height:44px}
</style><h1>ZONDA · íconos del clima (propuesta)</h1><p>Cada ícono a 44 px y a 20 px, sobre los seis temas. El transparente se ve sobre tres fondos de pantalla.</p>${labels}${rows}`);

