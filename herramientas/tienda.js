// Genera las imágenes para la página del proyecto y para Google Play.
// Uso: node herramientas/tienda.js
// Entradas: diseno/tienda/fuentes (capturas del teléfono sin barra de estado y widgets dibujados por CapturasTest).
// Salidas: docs/tienda (capturas 1080×1920, imagen destacada 1024×500, ícono 512×512) y docs/logo.svg.
// Necesita Microsoft Edge (o Chrome) para pasar el HTML a PNG.
'use strict';
const fs = require('fs'), path = require('path'), os = require('os');
const { execFileSync } = require('child_process');

const ROOT = path.join(__dirname, '..');
const SRC = path.join(ROOT, 'diseno', 'tienda', 'fuentes');
const OUT = path.join(ROOT, 'docs', 'tienda');
const TMP = fs.mkdtempSync(path.join(os.tmpdir(), 'zonda-tienda-'));
fs.mkdirSync(OUT, { recursive: true });

const BROWSERS = [
  'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
  'C:/Program Files/Microsoft/Edge/Application/msedge.exe',
  'C:/Program Files/Google/Chrome/Application/chrome.exe',
  '/usr/bin/chromium', '/usr/bin/google-chrome',
];
const BROWSER = BROWSERS.find(fs.existsSync);
if (!BROWSER) throw new Error('No encontré Edge ni Chrome');

const url = p => 'file:///' + p.replace(/\\/g, '/');
const src = f => url(path.join(SRC, f));

// ---------- Logo (el mismo vector del ícono de la app) ----------
const iconHtml = fs.readFileSync(path.join(ROOT, 'diseno', 'icono-app', 'icono-final.html'), 'utf8');
const rounded = iconHtml.match(/<svg[\s\S]*?<\/svg>/g)[1];
const logo = size => rounded.replace(/width="\d+" height="\d+"/, `width="${size}" height="${size}"`);
// Google Play recorta las esquinas: el ícono va cuadrado, sin redondeo.
const square = size => logo(size).replace(/(<clipPath id="[^"]+"><rect [^>]*?)rx="[^"]*"/, '$1rx="0"');
fs.writeFileSync(path.join(ROOT, 'docs', 'logo.svg'), logo(512).replace('<svg ', '<svg xmlns="http://www.w3.org/2000/svg" '));

const FONT = `'Segoe UI Variable Display','Segoe UI',Roboto,'Helvetica Neue',Arial,sans-serif`;
const BG = 'linear-gradient(160deg,#1c2550 0%,#3b3a72 38%,#7a4a78 68%,#e0814a 100%)';
const base = (w, h, body, extra = '') => `<!doctype html><meta charset="utf-8"><style>
*{box-sizing:border-box}html,body{margin:0;width:${w}px;height:${h}px;overflow:hidden}
body{font-family:${FONT};color:#fff;background:${BG};position:relative}
.glow{position:absolute;border-radius:50%;filter:blur(90px);opacity:.55}
h1{font-size:76px;line-height:1.08;font-weight:700;margin:0;letter-spacing:-1px}
p.sub{font-size:38px;line-height:1.3;margin:22px 0 0;color:rgba(255,255,255,.86);font-weight:400}
.head{position:absolute;left:80px;right:80px;top:110px}
.card{position:absolute;left:60px;right:60px;border-radius:44px;overflow:hidden;box-shadow:0 30px 80px rgba(0,0,0,.45),0 0 0 2px rgba(255,255,255,.12)}
.card img{display:block;width:100%}
.fade{position:absolute;left:0;right:0;bottom:0;height:160px;background:linear-gradient(transparent,rgba(28,37,80,.0))}
${extra}</style><body><div class="glow" style="width:620px;height:620px;left:-180px;top:-160px;background:#5b6cff"></div>
<div class="glow" style="width:700px;height:700px;right:-260px;bottom:-200px;background:#ff9a4d"></div>${body}</body>`;

const shot = (title, sub, inner) => base(1080, 1920, `<div class="head"><h1>${title}</h1><p class="sub">${sub}</p></div>${inner}`);
const wallpaper = `url('${src('fondo.png')}') center/cover`;

const pages = {
  // 1. El widget en un teléfono real.
  '01-widget': shot('Tu cielo,<br>de un vistazo', 'Hora, clima, sol y luna en un solo widget.',
    `<div class="card" style="top:470px;height:1130px"><img src="${src('inicio.png')}"></div>
    <div style="position:absolute;left:60px;right:60px;top:1660px;display:flex;gap:18px;justify-content:center">${['6 temas', 'Sin publicidad', 'Software libre'].map(t => `<div style="padding:18px 30px;border-radius:40px;background:rgba(255,255,255,.14);border:2px solid rgba(255,255,255,.25);font-size:36px;font-weight:600">${t}</div>`).join('')}</div>`),
  // 2. Elegir el tema mirando la vista previa.
  '02-elegir-tema': shot('Elegí el tema<br>viendo cómo queda', 'Vista previa real sobre tu fondo de pantalla.',
    `<div class="card" style="top:470px;height:1390px"><img src="${src('temas.png')}"></div>`),
  // 3. Los seis temas.
  '03-temas': shot('Seis temas', 'Vidrio ahumado, transparente, adaptable al fondo, bordó, oscuro puro y claro.',
    `<div class="card" style="top:430px;height:1440px;background:${wallpaper};padding:26px 20px">
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:34px 4px">
      ${[['smoked_glass', 'Vidrio ahumado'], ['transparent', 'Transparente'], ['adaptive', 'Adaptable'], ['bordo', 'Bordó'], ['oled', 'Oscuro puro'], ['light', 'Claro']]
        .map(([k, n]) => `<div style="text-align:center"><img src="${src('widgets/' + k + '_ancho.png')}" style="width:100%">
          <div style="display:inline-block;margin-top:-14px;padding:4px 16px;border-radius:18px;background:rgba(0,0,0,.45);font-size:28px;font-weight:600">${n}</div></div>`).join('')}
      </div></div>`),
  // 4. Los tamaños.
  '04-tamanos': shot('Del tamaño<br>que quieras', 'Chico, ancho, alto o grande: cada tamaño muestra lo importante, sin textos cortados.',
    `<div class="card" style="top:470px;height:1390px;background:${wallpaper};padding:30px 24px">
      <div style="display:flex;justify-content:space-between;align-items:flex-start">
        <img src="${src('widgets/smoked_glass_chico.png')}" style="width:49%">
        <img src="${src('widgets/smoked_glass_mini.png')}" style="width:49%"></div>
      <img src="${src('widgets/smoked_glass_ancho.png')}" style="width:100%;display:block;margin-top:24px">
    </div>`),
  // 5. El lugar.
  '05-lugar': shot('Tu ciudad,<br>sin dar tu ubicación', 'Más de 47.000 localidades dentro de la app. O usá tu ubicación aproximada, si querés.',
    `<div class="card" style="top:560px;height:1300px"><img src="${src('busqueda.png')}" style="margin-top:-560px"></div>`),
  // 6. Sin publicidad.
  '06-libre': shot('Sin publicidad.<br>Sin cuentas.<br>Sin rastreo.', 'Software libre, hecho en Córdoba.',
    `<div class="card" style="top:640px;height:1220px"><img src="${src('app.png')}"></div>`),
};

// Imagen destacada de Google Play (1024×500).
pages['destacada'] = base(1024, 500, `
  <div style="position:absolute;left:56px;top:0;bottom:0;display:flex;flex-direction:column;justify-content:center;width:430px">
    <div style="display:flex;align-items:center;gap:22px">${logo(104)}<div>
      <div style="font-size:52px;font-weight:800;letter-spacing:1px;line-height:1">ZONDA</div>
      <div style="font-size:28px;font-weight:500;opacity:.9">widget</div></div></div>
    <div style="font-size:34px;font-weight:600;margin-top:28px;line-height:1.2">Reloj y clima transparente</div>
    <div style="font-size:21px;margin-top:12px;opacity:.85">Hora, clima, sol y luna en un solo widget. Libre y sin publicidad.</div>
  </div>
  <div style="position:absolute;right:34px;top:50px;width:470px;height:400px;border-radius:30px;overflow:hidden;background:${wallpaper};box-shadow:0 18px 50px rgba(0,0,0,.45)">
    <img src="${src('widgets/smoked_glass_ancho.png')}" style="width:100%;margin-top:44px"></div>`);

// Ícono de 512×512 para Google Play.
pages['icono-512'] = `<!doctype html><style>html,body{margin:0;width:512px;height:512px;overflow:hidden;background:transparent}svg{display:block}</style>${square(512)}`;

const sizes = { destacada: [1024, 500], 'icono-512': [512, 512] };
for (const [name, html] of Object.entries(pages)) {
  const file = path.join(TMP, name + '.html');
  fs.writeFileSync(file, html);
  const [w, h] = sizes[name] || [1080, 1920];
  const png = path.join(OUT, name + '.png');
  execFileSync(BROWSER, ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=1',
    '--allow-file-access-from-files', `--window-size=${w},${h}`, `--screenshot=${png}`, url(file)], { stdio: 'ignore' });
  console.log('docs/tienda/' + name + '.png');
}
