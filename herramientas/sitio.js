// Genera las imágenes del sitio web (docs/img): íconos, imagen para compartir y capturas livianas.
// Uso: node herramientas/sitio.js   (después de herramientas/tienda.js)
// Necesita Microsoft Edge o Chrome y, para achicar las capturas, PowerShell de Windows.
'use strict';
const fs = require('fs'), path = require('path'), os = require('os');
const { execFileSync } = require('child_process');

const ROOT = path.join(__dirname, '..');
const SRC = path.join(ROOT, 'diseno', 'tienda', 'fuentes');
const OUT = path.join(ROOT, 'docs', 'img');
const TMP = fs.mkdtempSync(path.join(os.tmpdir(), 'zonda-sitio-'));
fs.mkdirSync(OUT, { recursive: true });

const BROWSER = ['C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe', 'C:/Program Files/Microsoft/Edge/Application/msedge.exe',
  'C:/Program Files/Google/Chrome/Application/chrome.exe', '/usr/bin/chromium', '/usr/bin/google-chrome'].find(fs.existsSync);
if (!BROWSER) throw new Error('No encontré Edge ni Chrome');
const url = p => 'file:///' + p.replace(/\\/g, '/');

const iconHtml = fs.readFileSync(path.join(ROOT, 'diseno', 'icono-app', 'icono-final.html'), 'utf8');
const rounded = iconHtml.match(/<svg[\s\S]*?<\/svg>/g)[1];
const logo = size => rounded.replace(/width="\d+" height="\d+"/, `width="${size}" height="${size}"`);
const square = size => logo(size).replace(/(<clipPath id="[^"]+"><rect [^>]*?)rx="[^"]*"/, '$1rx="0"');

function render(name, w, h, html) {
  const file = path.join(TMP, name + '.html');
  fs.writeFileSync(file, `<!doctype html><meta charset="utf-8"><style>html,body{margin:0;width:${w}px;height:${h}px;overflow:hidden;background:transparent}svg{display:block}</style>${html}`);
  const png = path.join(OUT, name + '.png');
  execFileSync(BROWSER, ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=1', '--default-background-color=00000000',
    '--allow-file-access-from-files', `--window-size=${w},${h}`, `--screenshot=${png}`, url(file)], { stdio: 'ignore' });
  return png;
}

// Íconos: redondeado para pestañas, cuadrado para Apple (que redondea solo) y para el manifiesto.
fs.writeFileSync(path.join(ROOT, 'docs', 'favicon.svg'), logo(64).replace('<svg ', '<svg xmlns="http://www.w3.org/2000/svg" '));
render('favicon-32', 32, 32, logo(32));
render('favicon-48', 48, 48, logo(48));
render('favicon-192', 192, 192, logo(192));
render('icono-512', 512, 512, square(512));
render('apple-touch-icon', 180, 180, square(180));

// favicon.ico con dos tamaños (PNG adentro, lo aceptan todos los navegadores actuales).
const pngs = ['favicon-32', 'favicon-48'].map(n => fs.readFileSync(path.join(OUT, n + '.png')));
const head = Buffer.alloc(6 + 16 * pngs.length);
head.writeUInt16LE(0, 0); head.writeUInt16LE(1, 2); head.writeUInt16LE(pngs.length, 4);
let offset = head.length;
pngs.forEach((p, i) => {
  const size = p.readUInt32BE(16), at = 6 + 16 * i;
  head.writeUInt8(size, at); head.writeUInt8(size, at + 1); head.writeUInt16LE(1, at + 4); head.writeUInt16LE(32, at + 6);
  head.writeUInt32LE(p.length, at + 8); head.writeUInt32LE(offset, at + 12); offset += p.length;
});
fs.writeFileSync(path.join(ROOT, 'docs', 'favicon.ico'), Buffer.concat([head, ...pngs]));
fs.unlinkSync(path.join(OUT, 'favicon-48.png'));

// Imagen para compartir (WhatsApp, redes, buscadores): 1200×630.
const src = f => url(path.join(SRC, f));
render('compartir', 1200, 630, `<div style="width:1200px;height:630px;position:relative;overflow:hidden;font-family:'Segoe UI',Roboto,sans-serif;color:#fff;
  background:linear-gradient(150deg,#1c2550 0%,#3b3a72 40%,#7a4a78 70%,#e0814a 100%)">
  <div style="position:absolute;left:70px;top:0;bottom:0;width:500px;display:flex;flex-direction:column;justify-content:center">
    <div style="display:flex;align-items:center;gap:24px">${logo(118)}<div><div style="font-size:64px;font-weight:800;letter-spacing:1px;line-height:1">ZONDA</div>
    <div style="font-size:32px;opacity:.9">widget</div></div></div>
    <div style="font-size:44px;font-weight:700;line-height:1.15;margin-top:36px">Hora, clima, sol y luna en tu pantalla de inicio</div>
    <div style="font-size:27px;margin-top:20px;opacity:.88">Gratis · Sin publicidad · Para Android</div></div>
  <div style="position:absolute;right:46px;top:64px;width:560px;height:502px;border-radius:34px;overflow:hidden;box-shadow:0 20px 60px rgba(0,0,0,.45);
    background:url('${src('fondo.png')}') center/cover">
    <img src="${src('widgets/smoked_glass_ancho.png')}" style="width:100%;margin-top:64px"></div></div>`);

// Capturas livianas: las del teléfono en JPG y los widgets (con transparencia) en PNG achicado.
const jobs = [
  ['inicio.png', 'captura-inicio.jpg', 540], ['temas.png', 'captura-temas.jpg', 540], ['busqueda.png', 'captura-busqueda.jpg', 540],
  ['app.png', 'captura-app.jpg', 540], ['fondo.png', 'fondo.jpg', 900],
  ...['smoked_glass', 'transparent', 'adaptive', 'bordo', 'oled', 'light'].map(t => [`widgets/${t}_ancho.png`, `tema-${t}.png`, 570]),
  ['widgets/smoked_glass_grande.png', 'widget-grande.png', 640], ['widgets/smoked_glass_chico.png', 'widget-chico.png', 300],
  ['widgets/smoked_glass_alto.png', 'widget-alto.png', 300],
];
const ps = jobs.map(([from, to, w]) => `Shrink '${path.join(SRC, from)}' '${path.join(OUT, to)}' ${w}`).join('\n');
const script = path.join(TMP, 'achicar.ps1');
fs.writeFileSync(script, `Add-Type -AssemblyName System.Drawing
$jpg = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
$q = New-Object System.Drawing.Imaging.EncoderParameters 1
$q.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter ([System.Drawing.Imaging.Encoder]::Quality, [long]82)
function Shrink($from, $to, $w) {
  $src = [System.Drawing.Image]::FromFile($from); $h = [int]($src.Height * $w / $src.Width)
  $dst = New-Object System.Drawing.Bitmap $w, $h; $g = [System.Drawing.Graphics]::FromImage($dst)
  $g.InterpolationMode = 'HighQualityBicubic'; $g.PixelOffsetMode = 'HighQuality'; $g.DrawImage($src, 0, 0, $w, $h)
  if ($to.EndsWith('.jpg')) { $dst.Save($to, $jpg, $q) } else { $dst.Save($to, [System.Drawing.Imaging.ImageFormat]::Png) }
  $g.Dispose(); $dst.Dispose(); $src.Dispose()
}
${ps}
`);
execFileSync('powershell', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', script], { stdio: 'inherit' });

// La imagen para compartir también en JPG, que pesa menos.
fs.writeFileSync(script, `Add-Type -AssemblyName System.Drawing
$jpg = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
$q = New-Object System.Drawing.Imaging.EncoderParameters 1
$q.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter ([System.Drawing.Imaging.Encoder]::Quality, [long]86)
$i = [System.Drawing.Image]::FromFile('${path.join(OUT, 'compartir.png')}'); $b = New-Object System.Drawing.Bitmap $i; $i.Dispose()
$b.Save('${path.join(OUT, 'compartir.jpg')}', $jpg, $q); $b.Dispose()
Remove-Item '${path.join(OUT, 'compartir.png')}'
`);
execFileSync('powershell', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', script], { stdio: 'inherit' });
for (const f of fs.readdirSync(OUT)) console.log('docs/img/' + f, Math.round(fs.statSync(path.join(OUT, f)).size / 1024) + ' KB');
