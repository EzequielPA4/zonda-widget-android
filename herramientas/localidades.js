// Arma app/src/main/assets/localidades.tsv a partir de los archivos de GeoNames (CC BY 4.0, geonames.org).
// Uso: node herramientas/localidades.js <carpeta con ar/AR.txt, c500/cities500.txt y admin1CodesASCII.txt>
// Incluye todas las localidades de Argentina y, del resto del mundo, las de 15.000 habitantes o más.
// Columnas: nombre, provincia, código de país, latitud, longitud (dos decimales), población.
'use strict';
const fs = require('fs'), path = require('path');
const dir = process.argv[2];
const admin = new Map(fs.readFileSync(path.join(dir, 'admin1CodesASCII.txt'), 'utf8').split('\n')
  .map(l => l.split('\t')).filter(c => c.length > 1).map(c => [c[0], c[1]]));
// GeoNames da las provincias argentinas sin tildes; acá se escriben como corresponde.
const AR_PROV = { 'Cordoba': 'Córdoba', 'Tucuman': 'Tucumán', 'Neuquen': 'Neuquén', 'Entre Rios': 'Entre Ríos', 'Rio Negro': 'Río Negro',
  'Buenos Aires F.D.': 'Ciudad de Buenos Aires', 'Tierra del Fuego': 'Tierra del Fuego' };
const rows = [];
const seen = new Set();
function add(c) {
  const [, name, , , lat, lon, fclass, , cc, , a1, , , , pop] = c;
  if (fclass !== 'P') return;
  const la = (+lat).toFixed(2), lo = (+lon).toFixed(2);
  let prov = admin.get(cc + '.' + a1) || '';
  if (cc === 'AR') prov = AR_PROV[prov] || prov;
  const key = name + '|' + prov + '|' + cc;
  if (seen.has(key)) return;
  seen.add(key);
  rows.push([name, prov, cc, la, lo, +pop || 0]);
}
for (const l of fs.readFileSync(path.join(dir, 'ar', 'AR.txt'), 'utf8').split('\n')) { const c = l.split('\t'); if (c.length > 14) add(c); }
for (const l of fs.readFileSync(path.join(dir, 'c500', 'cities500.txt'), 'utf8').split('\n')) {
  const c = l.split('\t'); if (c.length > 14 && c[8] !== 'AR' && +c[14] >= 15000) add(c);
}
// Más pobladas primero: así el autocompletado sugiere antes la ciudad grande que el paraje homónimo.
rows.sort((a, b) => b[5] - a[5]);
const out = path.join(__dirname, '..', 'app', 'src', 'main', 'assets');
fs.mkdirSync(out, { recursive: true });
fs.writeFileSync(path.join(out, 'localidades.tsv'), rows.map(r => r.join('\t')).join('\n') + '\n');
console.log(rows.length, 'localidades');
