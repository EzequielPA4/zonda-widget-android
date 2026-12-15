// Clima: un panel de vidrio con la temperatura, 8 datos, el arco del sol y la fase de la luna.
const PLACE = { name: "Córdoba", latitude: -31.42, longitude: -64.18, zone: "America/Argentina/Cordoba" };
const M = Modifier, { Normal, Medium, SemiBold } = FontWeight, middle = Alignment.CenterVertically;
const K = { ink: "#FFFFFF", soft: "#E9DFD2", rim: "#A08C72", pane: Color(0x1CFFFFFF), edge: Color(0x3DFFFFFF), cloud: "#E3E8F0", gold: "#FFCF66", dusk: "#4A5568", from: "#FFD27A", to: "#FF8C5A", tail: "#B8A68E" };
const GLASS = Brush.linearGradient(["#5C564C", "#58432F", "#61461F", "#29231B"]);   // smoked glass, in the tones of the person's own wallpaper

const say = (text, size, weight = Normal, color = K.ink, m = M, more) => Text(String(text), m, { fontSize: size, fontWeight: weight, color, letterSpacing: 0, maxLines: 1, overflow: TextOverflow.Ellipsis, ...more });
const fits = (room, pitch, ctx) => Math.max(1, Math.floor(room / (pitch * Math.min(ctx.fontScale, 1.2)) + (ctx.fontScale > 1 ? 0.15 : 0)));
const line = (width = 2) => ({ style: Stroke({ width, cap: StrokeCap.Round }) });
const clamp = (v, low, high) => Math.max(low, Math.min(high, v)), deg = v => Math.round(v) + "°", pct = v => (v == null ? "s/d" : Math.round(v) + " %");

// from start.js and parts.js, as they are
const DAY = 86400000;
const dayAt = (year, month, day) => Date.UTC(year, month - 1, day) / DAY;
const FORMATS = new Map(), formatOf = (locale, options) => { const key = locale + JSON.stringify(options); if (!FORMATS.has(key)) FORMATS.set(key, new Intl.DateTimeFormat(locale, options)); return FORMATS.get(key); };
const dayOf = (when, zone) => { const p = {}; for (const { type, value } of formatOf("en-US", { timeZone: zone, year: "numeric", month: "numeric", day: "numeric" }).formatToParts(new Date(when))) p[type] = +value; return dayAt(p.year, p.month, p.day); };
const moonPhase = k => {
  const T = k / 1236.85, E = 1 - 0.002516 * T, r = Math.PI / 180, q = Math.round((k % 1 + 1) % 1 * 4);
  const M = (2.5534 + 29.1053567 * k) * r, A = (201.5643 + 385.81693528 * k + 0.0107582 * T * T) * r, F = (160.7108 + 390.67050284 * k - 0.0016118 * T * T) * r, O = (124.7746 - 1.56375588 * k) * r, s = Math.sin, c = Math.cos;
  const fix = q % 2 === 0
    ? (q ? -0.40614 : -0.4072) * s(A) + (q ? 0.17302 : 0.17241) * E * s(M) + (q ? 0.01614 : 0.01608) * s(2 * A) + (q ? 0.01043 : 0.01039) * s(2 * F) + (q ? 0.00734 : 0.00739) * E * s(A - M) - (q ? 0.00515 : 0.00514) * E * s(A + M) + (q ? 0.00209 : 0.00208) * E * E * s(2 * M)
      - 0.00111 * s(A - 2 * F) - 0.00057 * s(A + 2 * F) + 0.00056 * E * s(2 * A + M) - 0.00042 * s(3 * A) + 0.00042 * E * s(M + 2 * F) + 0.00038 * E * s(M - 2 * F) - 0.00024 * E * s(2 * A - M) - 0.00017 * s(O)
    : -0.62801 * s(A) + 0.17172 * E * s(M) - 0.01183 * E * s(A + M) + 0.00862 * s(2 * A) + 0.00804 * s(2 * F) + 0.00454 * E * s(A - M) + 0.00204 * E * E * s(2 * M) - 0.0018 * s(A - 2 * F) - 0.0007 * s(A + 2 * F) - 0.0004 * s(3 * A)
      - 0.00034 * E * s(2 * A - M) + 0.00032 * E * s(M + 2 * F) + 0.00032 * E * s(M - 2 * F) - 0.00028 * E * E * s(A + 2 * M) + 0.00027 * E * s(2 * A + M) - 0.00017 * s(O)
      + (q === 1 ? 1 : -1) * (0.00306 - 0.00038 * E * c(M) + 0.00026 * c(A));
  return (2451550.09766 + 29.530588861 * k + 0.00015437 * T * T + fix - 2440587.5) * DAY - 70000;
};
const MOON_0 = 10962.76, MOON_MONTH = 29.530588861;
const MOON_NAMES = ["New Moon", "Waxing Crescent", "First Quarter", "Waxing Gibbous", "Full Moon", "Waning Gibbous", "Last Quarter", "Waning Crescent"];
const nextMoonPhases = (now, n = 4) => { let k = Math.floor((now / DAY - MOON_0) / MOON_MONTH * 4) / 4 - 0.5; while (moonPhase(k) <= now) k += 0.25; return Array.from({ length: n }, (_, i) => ({ at: moonPhase(k + i / 4), name: MOON_NAMES[Math.round(((k + i / 4) % 1 + 1) % 1 * 4) % 4 * 2] })); };
const moonAt = (now, zone) => {
  const next = nextMoonPhases(now, 1)[0], q = MOON_NAMES.indexOf(next.name) / 2, k = Math.round((next.at / DAY - MOON_0) / MOON_MONTH * 4) / 4, before = moonPhase(k - 0.25);
  const turn = (((q - 1 + (now - before) / (next.at - before)) / 4) % 1 + 1) % 1, today = dayOf(now, zone);
  const name = dayOf(next.at, zone) === today ? next.name : dayOf(before, zone) === today ? MOON_NAMES[(q + 3) % 4 * 2] : MOON_NAMES[Math.floor(turn * 4) * 2 + 1];
  return { turn, lit: (1 - Math.cos(turn * 2 * Math.PI)) / 2, waxing: turn < 0.5, name };
};
const paint = (d, parts) => parts.flat(20).forEach(part => part && part(d));
const oval = (x, y, w, h, color, more) => d => d.drawOval({ color, topLeft: Offset(x, y), size: Size(w, h), ...more });
const box = (x, y, ...parts) => d => d.translate(x, y, () => paint(d, parts));
const draw = (steps, w, h, color, more) => d => d.drawPath({ path: Path(steps.map(([k, ...v]) => k + v.map((n, i) => Math.round(n * (i % 2 ? h : w) * 100) / 100).join(" ")).join("")), color, ...more });
const moon = (x, y, d, k, lit, shade, waxing = true) => { const c = 0.276, t = (1 - 2 * Math.min(1, Math.max(0, k))) * 0.5, m = v => (waxing ? v : 1 - v);
  return box(x, y, oval(0, 0, d, d, shade), draw([["M", 0.5, 0], ["C", m(0.5 + c), 0, m(1), 0.5 - c, m(1), 0.5], ["C", m(1), 0.5 + c, m(0.5 + c), 1, 0.5, 1], ["C", m(0.5 + t * 0.5523), 1, m(0.5 + t), 0.5 + c, m(0.5 + t), 0.5], ["C", m(0.5 + t), 0.5 - c, m(0.5 + t * 0.5523), 0, 0.5, 0], ["Z"]], d, d, lit)); };
const SKY_GLYPHS = { low: "M5 17.4C3.3 17.4 2 16.1 2 14.4C2 12.9 3.1 11.6 4.6 11.4C5.3 9.6 7 8.4 9 8.4C11.4 8.4 13.3 10.1 13.7 12.4C14.9 12.7 15.8 13.7 15.8 14.9C15.8 16.3 14.7 17.4 13.3 17.4Z", mid: "M5.6 15.6C3.7 15.6 2.2 14.1 2.2 12.2C2.2 10.5 3.5 9 5.2 8.8C6 6.4 7.9 4.6 10.2 4.6C12.9 4.6 15.1 6.8 15.5 9.6C16.9 9.9 17.8 11.2 17.8 12.6C17.8 14.3 16.6 15.6 15 15.6Z", high: "M5.6 12.4C3.7 12.4 2.2 10.9 2.2 9C2.2 7.3 3.5 5.8 5.2 5.6C6 3.6 7.9 2.2 10.2 2.2C12.9 2.2 15.1 4.2 15.5 6.8C16.9 7.1 17.8 8.2 17.8 9.6C17.8 11.2 16.6 12.4 15 12.4Z",
  sun: "M9.4 6.8C9.9 5.2 11.4 4.2 13 4.2C15.1 4.2 16.8 5.9 16.8 8C16.8 9.1 16.3 10.1 15.6 10.8C15.3 10.7 15.1 10.6 14.9 10.6C14 8.4 11.9 6.9 9.4 6.8Z", rays: "M13 1L13 2.2M17.9 3.1L17.1 3.9M20 8L18.8 8M8.1 3.1L8.9 3.9", moon: "M10.4 6.9C10.5 4.6 11.9 2.7 13.9 2C13.5 4.9 15.6 7.6 18.6 7.7C18.1 9.3 16.9 10.5 15.4 11C15.2 10.9 15.1 10.8 14.9 10.7C14.1 8.7 12.4 7.3 10.4 6.9Z",
  rain: "M6.4 14.6L5.4 17.8M10.4 14.6L9.4 17.8M14.4 14.6L13.4 17.8", drizzle: "M6 14.8L5.7 15.8M10 16.6L9.7 17.6M14 14.8L13.7 15.8", snow: "M6 15.2L6 15.3M10 15.2L10 15.3M14 15.2L14 15.3M8 17.8L8 17.9M12 17.8L12 17.9", fog: "M4 14.9L14 14.9M6 17.6L16 17.6", storm: "M10.8 13.2L7.6 16.6L9.8 16.6L9 19.4L12.6 15.6L10.2 15.6Z" };
const skyGlyph = (kind, s, cloud, sun, says, night) => kind === "clear" ? Icon(night ? "moonFilled" : "sunFilled", M.size(s), { tint: sun, contentDescription: says }) : Canvas(M.size(s).semantics({ contentDescription: says }), { viewport: [20, 20] }, d => {
  const fill = (k, color) => d.drawPath({ path: Path(SKY_GLYPHS[k]), color }), rule = (k, color, w = 13) => d.drawPath({ path: Path(SKY_GLYPHS[k]), color, ...line(s / w) });
  if (kind === "partly") { fill("low", cloud); fill(night ? "moon" : "sun", sun); if (!night) rule("rays", sun, 16); } else if (kind === "cloud") fill("mid", cloud); else { fill("high", cloud); if (kind === "storm") fill(kind, sun); else rule(kind, cloud, kind === "snow" ? 11 : 13); } });

// The height of the moon over the horizon in degrees (main terms of Meeus, chapter 47), and its rise and set from a moment on.
const moonHeight = (ms, lat, lon) => {
  const r = Math.PI / 180, s = x => Math.sin(x * r), c = x => Math.cos(x * r), n = ms / DAY + 2440587.5 - 2451545, T = n / 36525;
  const L = 218.3165 + 481267.8813 * T, D = 297.8502 + 445267.1115 * T, S = 357.5291 + 35999.0503 * T, A = 134.9634 + 477198.8676 * T, F = 93.2721 + 483202.0175 * T;
  const x = L + 6.289 * s(A) + 1.274 * s(2 * D - A) + 0.658 * s(2 * D) + 0.214 * s(2 * A) - 0.185 * s(S) - 0.114 * s(2 * F) + 0.059 * s(2 * D - 2 * A) + 0.057 * s(2 * D - S - A) + 0.053 * s(2 * D + A) + 0.046 * s(2 * D - S) - 0.041 * s(S - A) - 0.035 * s(D) - 0.03 * s(S + A);
  const y = 5.128 * s(F) + 0.281 * s(A + F) + 0.278 * s(A - F) + 0.173 * s(2 * D - F) + 0.055 * s(2 * D - A + F) + 0.046 * s(2 * D - A - F) + 0.033 * s(2 * D + F);
  const p = 0.9508 + 0.0518 * c(A) + 0.0095 * c(2 * D - A) + 0.0078 * c(2 * D) + 0.0028 * c(2 * A), e = 23.439 - 0.013 * T;
  const dec = Math.asin(s(y) * c(e) + c(y) * s(e) * s(x)) / r, ra = Math.atan2(s(x) * c(e) - Math.tan(y * r) * s(e), c(x)) / r, h = 280.4606 + 360.98564737 * n + lon - ra;
  return Math.asin(s(lat) * s(dec) + c(lat) * c(dec) * c(h)) / r - 0.7275 * p + 0.567;
};
// The lit share of the moon, from the angle between it and the sun.
const moonLit = ms => { const r = Math.PI / 180, s = x => Math.sin(x * r), n = ms / DAY + 2440587.5 - 2451545, T = n / 36525, D = 297.8502 + 445267.1115 * T, S = 357.5291 + 35999.0503 * T, A = 134.9634 + 477198.8676 * T; return (1 - Math.cos((D + 6.289 * s(A) - 2.1 * s(S) + 1.274 * s(2 * D - A) + 0.658 * s(2 * D) + 0.214 * s(2 * A) + 0.11 * s(D)) * r)) / 2; };
const MOONS = new Map(), moonTimes = from => { if (!MOONS.has(from)) { const out = {}; for (let t = from, a = moonHeight(t, PLACE.latitude, PLACE.longitude); t < from + 26 * 3600000 && !(out.rise && out.set); t += 600000) { const b = moonHeight(t + 600000, PLACE.latitude, PLACE.longitude); if (a * b < 0) out[a < 0 ? "rise" : "set"] ??= t + 600000 * a / (a - b); a = b; } MOONS.set(from, out); } return MOONS.get(from); };

const word = c => (c === 0 ? "Despejado" : c === 1 ? "Casi despejado" : c === 2 ? "Algo nublado" : c === 3 ? "Nublado" : c <= 48 ? "Niebla" : [56, 57, 66, 67].includes(c) ? "Lluvia helada" : c <= 57 ? "Llovizna" : c <= 67 ? "Lluvia" : c <= 77 ? "Nieve" : c <= 82 ? "Chaparrones" : c <= 86 ? "Nevadas" : "Tormenta");
const skyOf = (c, day, s) => skyGlyph(c <= 1 ? "clear" : c <= 2 ? "partly" : c === 3 ? "cloud" : c <= 48 ? "fog" : c <= 57 ? "drizzle" : (c >= 71 && c <= 77) || c === 85 || c === 86 ? "snow" : c >= 95 ? "storm" : "rain", s, K.cloud, K.gold, word(c), !day);
const uvWord = v => (v < 3 ? "Bajo" : v < 6 ? "Moderado" : v < 8 ? "Alto" : v < 11 ? "Muy alto" : "Extremo");
const FROM = ["N", "NE", "E", "SE", "S", "SO", "O", "NO"], TO = ["arrowDown", "arrowDownLeft", "arrowLeft", "arrowUpLeft", "arrowUp", "arrowUpRight", "arrowRight", "arrowDownRight"];

widget = {
  initialState: { sky: null },
  refreshMinutes: 30,
  actions: { async refresh(ctx) { await widget.load(ctx); } },
  async load(ctx) {
    const r = await fetch("https://api.open-meteo.com/v1/forecast?latitude=" + PLACE.latitude + "&longitude=" + PLACE.longitude
      + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,wind_direction_10m,pressure_msl"
      + "&hourly=temperature_2m,weather_code,dew_point_2m,visibility,uv_index&forecast_hours=24"
      + "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset&forecast_days=3"
      + "&timezone=auto&timeformat=unixtime&temperature_unit=" + ctx.units.temperature + "&wind_speed_unit=kmh");   // the person asked for km/h, whatever the phone's own units are
    if (!r.ok) throw new Error("HTTP " + r.status);
    const d = await r.json(), c = d.current, h = d.hourly, y = d.daily, meter = d.hourly_units?.visibility === "ft" ? 0.3048 : 1;
    ctx.state.sky = { got: ctx.now, temp: c.temperature_2m, code: c.weather_code, feels: c.apparent_temperature, humid: c.relative_humidity_2m, wind: c.wind_speed_10m, from: c.wind_direction_10m, press: c.pressure_msl, speed: "km/h",
      hours: h.time.map((t, i) => ({ at: t * 1000, temp: h.temperature_2m[i], code: h.weather_code[i], dew: h.dew_point_2m[i], see: h.visibility?.[i] == null ? null : h.visibility[i] * meter, uv: h.uv_index?.[i] ?? null })),
      days: y.time.map((t, i) => ({ at: t * 1000, hi: y.temperature_2m_max[i], lo: y.temperature_2m_min[i], rain: y.precipitation_probability_max[i], rise: y.sunrise[i] * 1000, set: y.sunset[i] * 1000 })) };
  },
  timeline(ctx) { const next = Math.ceil((ctx.now + 1000) / 3600000) * 3600000, d = new Date(ctx.now), last = next + 5 * 3600000;
    const days = [1, 2].map(i => ({ at: new Date(d.getFullYear(), d.getMonth(), d.getDate() + i).getTime() + 1000, state: {} })).filter(x => x.at > last + 1000);   // the date turns at midnight, also when no load comes
    return [...Array.from({ length: 6 }, (_, i) => ({ at: next + i * 3600000, state: {} })), ...days]; },
  render(ctx) {
    const W = ctx.width, H = ctx.height, f = ctx.size, w = ctx.state.sky, E = 16, fs = ctx.fontScale, inW = W - 2 * E, flat = f === "wide" && H < 160;
    const key = IconButton(M.size(32), { onClick: action("refresh") }, Icon("arrowClockwise", M.size(18), { bold: true, tint: K.ink, contentDescription: "Actualizar" }));
    const root = kids => Surface({ color: GLASS, contentColor: K.ink }, Box(M.fillMaxSize(), Box(M.matchParentSize().border(1.5, K.rim, WidgetCornerShape)), CompositionLocalProvider(LocalLayoutDirection.provides(LayoutDirection.Ltr), kids)));
    const gap = M.weight(1), rule = HorizontalDivider({ thickness: 1, color: K.rim });
    const pane = (m, v, ...kids) => Column(m.background(K.pane, RoundedCornerShape(18)).border(1, K.edge, RoundedCornerShape(18)).padding({ horizontal: 12, vertical: v }), kids);
    // The time of day ticks by itself, with no code. The date is that of the same clock.
    const face = z => TextClock({ format12Hour: "h:mm", format24Hour: "HH:mm", color: K.ink, fontSize: z, fontWeight: Medium });
    const dayText = width => { const s = formatOf("es-AR", { weekday: width, day: "numeric", month: width, timeZone: ctx.timeZone }).format(new Date(ctx.now)).replace(/[.,]/g, ""); return s[0].toUpperCase() + s.slice(1); }, longDay = dayText("long"), shortDay = dayText("short").replace(" de ", " ");
    const clock = ms => (ms == null ? "s/d" : formatOf("es-AR", { hour: "numeric", minute: "2-digit", hourCycle: ctx.units.hours === 12 ? "h12" : "h23", timeZone: PLACE.zone }).formatToParts(new Date(ms)).filter(x => /hour|minute/.test(x.type)).map(x => (x.type === "hour" ? String(+x.value) : x.value.padStart(2, "0"))).join(":"));
    const time = (up, ms, z, says) => Row({ verticalAlignment: middle, horizontalArrangement: Arrangement.spacedBy(3) }, Icon(up ? "arrowUp" : "arrowDown", M.size(z), { tint: K.ink, contentDescription: says }), say(clock(ms), z));

    // The moon needs no data from the net: its phase, its next full day, its rise and set. South of the equator the waxing side is the left one.
    const m = { ...moonAt(ctx.now, PLACE.zone), lit: moonLit(ctx.now) }, full = nextMoonPhases(ctx.now, 4).find(x => x.name === "Full Moon"), mt = moonTimes(dayOf(ctx.now, PLACE.zone) * DAY + 3 * 3600000);
    const phase = m.name === "Full Moon" ? "Llena" : m.name === "New Moon" ? "Nueva" : m.waxing ? "Creciente" : "Menguante", lit = Math.round(m.lit * 100) + " %", fullDay = formatOf("es-AR", { day: "numeric", month: "short", timeZone: PLACE.zone }).format(new Date(full.at)).replace(" de ", " ").replace(".", "");
    const disc = s => Canvas(M.size(s).semantics({ contentDescription: "Luna, " + phase }), d => paint(d, [moon(0, 0, s, m.lit, K.gold, K.dusk, !m.waxing)]));
    const moonBlock = (s, slim) => Row(M.fillMaxWidth(), { verticalAlignment: middle, horizontalArrangement: Arrangement.spacedBy(inW < 130 ? 6 : slim ? 10 : 16) }, disc(inW < 130 ? 26 : s), Column(M.weight(1), { verticalArrangement: Arrangement.spacedBy(4) },
      say(slim ? phase : lit + " · " + phase, inW < 130 ? 12 : slim ? 14 : 16), say(slim ? lit : "Iluminada · llena el " + fullDay, inW < 130 ? 12 : 13, Normal, K.soft), slim ? null : Row({ horizontalArrangement: Arrangement.spacedBy(14) }, time(true, mt.rise, 14, "Sale"), time(false, mt.set, 14, "Se pone"))));

    if (!w) {
      const words = say(ctx.loadError ? "Sin datos aún" : "Un momento", W < 160 ? 13 : 15, Medium, K.ink, M, { maxLines: 2 });
      if (flat) return root(Row(M.fillMaxSize().padding(E), { verticalAlignment: middle, horizontalArrangement: Arrangement.spacedBy(8) }, face(34), Column(M.weight(1), say(shortDay, 12, Normal, K.soft), words), key));
      const s = clamp(Math.min(inW * 0.5, H - 260 * fs), 36, 180), z = inW < 130 ? 34 : f === "large" ? 60 : 44;
      const head = [Row(M.fillMaxWidth(), { verticalAlignment: middle }, face(z), Spacer(gap), inW < 180 ? null : key), say(inW < 300 ? shortDay : longDay, inW < 130 ? 12 : 14, Normal, K.soft)];
      const foot = Row(M.fillMaxWidth(), { verticalAlignment: middle }, Column(M.weight(1), words), inW < 180 ? key : null);
      if (f === "wide" || f === "small") return root(Column(M.fillMaxSize().padding(E), head, Spacer(gap), foot, f === "wide" && H >= 196 ? [Spacer(gap), moonBlock(48)] : null));
      return root(Column(M.fillMaxSize().padding(E), { horizontalAlignment: Alignment.CenterHorizontally }, Column(M.fillMaxWidth(), head), Spacer(gap), disc(s), Spacer(M.height(10)), say(lit + " · " + phase, W < 150 ? 12 : 16), Spacer(M.height(4)), say("Llena el " + fullDay, 12, Normal, K.soft), Spacer(gap), foot));
    }
    // Between 2 loads the hour that has begun stands for "now".
    const hour = w.hours.filter(h => h.at <= ctx.now).pop() ?? w.hours[0], late = ctx.now - w.got > 3600000 && ctx.now - hour.at < 3600000, old = Math.floor((ctx.now - w.got) / 3600000);
    const code = late ? hour.code : w.code, temp = deg(late ? hour.temp : w.temp), today = w.days.filter(d => d.at <= ctx.now).pop() ?? w.days[0], isDay = ctx.now >= today.rise && ctx.now < today.set;
    const state = old >= 2 ? "Hace " + old + " h" : word(code), span = deg(today.hi) + " / " + deg(today.lo), unit = ctx.units.temperature === "fahrenheit" ? "°F" : "°C";
    const way = Math.round((w.from ?? 0) / 45) % 8, uv = hour.uv == null ? null : Math.round(hour.uv), km = hour.see == null ? null : hour.see / 1000;
    const facts = [["Viento " + FROM[way], Math.round(w.wind) + " " + w.speed, TO[way]], ["Humedad", pct(w.humid)], ["Sensación", deg(w.feels)], ["Visibilidad", km == null ? "s/d" : km >= 10 ? "+10 km" : (km < 1 ? km.toFixed(1) : Math.round(km)) + " km"],
      ["Índice UV", uv == null ? "s/d" : uv + " · " + uvWord(uv)], ["Presión", w.press == null ? "s/d" : Math.round(w.press) + " hPa"], ["Rocío", hour.dew == null ? "s/d" : deg(hour.dew)], ["Lluvia hoy", pct(today.rain)]];
    const value = (x, z) => Row({ verticalAlignment: middle, horizontalArrangement: Arrangement.spacedBy(3) }, say(x[1], z), x[2] ? Icon(x[2], M.size(z), { tint: K.ink }) : null);
    const cells = (list, shares, a, b) => Row(M.fillMaxWidth(), list.map((x, i) => Column(M.weight(shares[i]), { verticalArrangement: Arrangement.spacedBy(3) }, say(x[0], a, Normal, K.soft), value(x, b))));
    const FOUR = [1.4, 1.05, 0.95, 0.98], grid = (a, b, space) => [cells(facts.slice(0, 4), FOUR, a, b), Spacer(M.height(space)), cells(facts.slice(4), FOUR, a, b)];
    const big = z => Text(String(temp.replace("°", z > 40 || inW > 130 ? unit : "°")), { fontSize: z, fontWeight: Normal, color: K.ink, letterSpacing: 0, maxLines: 1 });
    const length = Math.round((today.set - today.rise) / 60000), sunSays = Math.floor(length / 60) + " h " + (length % 60) + " min";

    // The way of the sun: over the line by day, under it by night. The disc on it stands at this hour.
    const arc = (aw, ah) => {
      const mini = aw < 100, r = mini ? 4 : 6, x0 = aw * 0.15, x1 = aw * 0.85, base = ah - r - 5, top = r + 2, t = ctx.now, q = v => Math.round(v * 10) / 10;
      const u = t < today.rise ? (t - today.at) / (today.rise - today.at) - 1 : t < today.set ? (t - today.rise) / (today.set - today.rise) : (t - today.set) / Math.max(1, today.at + DAY - today.set);
      const low = base + 5, sx = t < today.rise ? x0 + u * (x0 - r) : t < today.set ? x0 + u * (x1 - x0) : x1 + Math.min(1, u) * (aw - r - x1), sy = isDay ? base - Math.sin(Math.PI * u) * (base - top) : base + Math.min(1, Math.abs(u)) * 5;
      const way = Array.from({ length: 61 }, (_, i) => q(x0 + (x1 - x0) * i / 60) + " " + q(base - Math.sin(Math.PI * i / 60) * (base - top))).join("L");
      return Canvas(M.size(aw, ah).semantics({ contentDescription: isDay ? "El sol está sobre el horizonte" : "El sol está bajo el horizonte" }), d => {
        d.drawLine({ color: K.rim, start: Offset(0, base), end: Offset(aw, base), strokeWidth: 1 });
        d.drawPath({ path: Path("M" + r + " " + low + "L" + q(x0) + " " + base + "M" + q(x1) + " " + base + "L" + q(aw - r) + " " + low), color: K.tail, ...line(3) });
        d.drawPath({ path: Path("M" + way), brush: Brush.horizontalGradient([K.from, K.to]), ...line(3) });
        [x0, x1].forEach(x => { d.drawCircle({ color: K.ink, radius: mini ? 3.5 : 5, center: Offset(x, base) }); d.drawCircle({ color: "#2B2A35", radius: mini ? 1.8 : 2.8, center: Offset(x, base) }); });
        d.drawCircle({ color: isDay ? K.gold : K.cloud, radius: r, center: Offset(sx, sy) });
      });
    };
    const ends = z => Row(M.fillMaxWidth(), { horizontalArrangement: Arrangement.SpaceBetween }, time(true, today.rise, z, "Amanece"), time(false, today.set, z, "Anochece"));
    const place = PLACE.name + " · " + span, sky = s => skyOf(code, isDay, s);

    const row = (space, ...kids) => Row(M.fillMaxWidth(), { verticalAlignment: middle, horizontalArrangement: Arrangement.spacedBy(space) }, kids);
    if (flat) return root(Row(M.fillMaxSize().padding({ horizontal: E, vertical: 12 }), { verticalAlignment: middle, horizontalArrangement: Arrangement.spacedBy(8) }, Column(face(34), say(shortDay, 12, Normal, K.soft)), Spacer(gap), W < 330 ? null : sky(34),
      Column(big(26), say(span, 12, Normal, K.soft)), W < 440 ? null : Column({ verticalArrangement: Arrangement.spacedBy(4) }, say(state, 13), say("Lluvia " + pct(today.rain), 12, Normal, K.soft)), key));

    if (W >= 330 && H >= 380) {
      // 3 layers of glass: the time beside the weather, the 8 values, the sun beside the moon.
      const tower = H >= 520, half = (inW - 10) / 2, sun = (aw, ah) => Column({ verticalArrangement: Arrangement.spacedBy(6) }, say("Sol · " + sunSays, 12, Normal, K.soft), arc(aw, ah), ends(12));
      const night = Column({ verticalArrangement: Arrangement.spacedBy(8) }, row(10, disc(40), Column({ verticalArrangement: Arrangement.spacedBy(3) }, say(lit, 16), say(phase, 12, Normal, K.soft))), say("Llena el " + fullDay, 12, Normal, K.soft), row(10, time(true, mt.rise, 12, "Sale la luna"), time(false, mt.set, 12, "Se pone la luna")));
      return root(Column(M.fillMaxSize().padding(E), row(8, say(longDay, 15, Normal, K.ink, gap), key),
        row(8, face(60), Spacer(gap), Column({ horizontalAlignment: Alignment.End, verticalArrangement: Arrangement.spacedBy(4) }, Row({ verticalAlignment: middle, horizontalArrangement: Arrangement.spacedBy(6) }, sky(34), big(32)), say(state, 14), say(place, 12, Normal, K.soft))),
        Spacer(gap), pane(M.fillMaxWidth(), 12, grid(12, 15, 14)), Spacer(gap),
        tower ? [pane(M.fillMaxWidth(), 12, sun(inW - 24, clamp(H - 450 * fs, 60, 240))), Spacer(gap), pane(M.fillMaxWidth(), 12, moonBlock(60))]
          : Row(M.fillMaxWidth().height(IntrinsicSize.Min), { horizontalArrangement: Arrangement.spacedBy(10) }, pane(M.width(half).fillMaxHeight(), 12, sun(half - 24, 50)), pane(M.width(half).fillMaxHeight(), 12, night))));
    }
    if (f === "wide" || W >= 330) {
      const wideCell = W >= 330, foot = H >= 198;
      const now = wideCell ? Row(M.fillMaxWidth(), { verticalAlignment: Alignment.Bottom, horizontalArrangement: Arrangement.spacedBy(10) }, face(46), Column(M.weight(1).padding({ bottom: 6 }), { verticalArrangement: Arrangement.spacedBy(4) }, say(shortDay, 14), say(state, 12, Normal, K.soft)),
        Column(M.padding({ bottom: 6 }), { horizontalAlignment: Alignment.End }, Row({ verticalAlignment: middle, horizontalArrangement: Arrangement.spacedBy(6) }, foot ? sky(30) : null, big(28)), say(span, 12, Normal, K.soft)), foot ? null : key)
        : [row(6, face(38), Spacer(gap), big(26), key), say(shortDay + " · " + state, 12, Normal, K.soft)];
      return root(Column(M.fillMaxSize().padding({ horizontal: E, vertical: 12 }), now, Spacer(gap),
        pane(M.fillMaxWidth(), 7, wideCell ? grid(12, 14, 6) : [cells(facts.slice(0, 3), [1.2, 1, 1], 12, 13), H < 210 ? null : [Spacer(M.height(6)), cells(facts.slice(5), [1.2, 1, 1], 12, 13)]]),
        foot && wideCell ? [Spacer(gap), row(6, arc(inW < 340 ? 64 : 76, 28), time(true, today.rise, 12, "Amanece"), time(false, today.set, 12, "Anochece"), Spacer(gap), disc(20), say(inW < 340 ? lit : lit + " " + phase.toLowerCase(), 12), key)] : null));
    }
    // Narrow cells: the head, the way of the sun, the moon, and all the rest as rows.
    const slim = inW < 130, tall = H >= 280, low = H < 340, z = slim ? 12 : 13;
    const rest = [...facts, ...(tall ? [["Luz", sunSays]] : [["Amanece", clock(today.rise)], ["Anochece", clock(today.set)]]), ...(tall && !low ? [] : [["Luna", lit], ["Fase", phase]]), ["Luna llena", fullDay], ["Sale luna", clock(mt.rise)], ["Baja luna", clock(mt.set)]];
    const broad = inW >= 200, cz = broad ? 46 : slim ? 34 : tall ? 46 : 40, used = 2 * E + cz * 1.2 * fs + (broad ? 36 : tall ? 60 : 66) * fs + 8 + (tall ? 44 + 24 * fs + 20 : 0) + (tall && !low ? 58 : 0), k = Math.min(rest.length, fits(H - used, slim ? 40 : 25, ctx));
    const list = LazyColumn(M.weight(1), items(rest, { key: x => x[0] }, x => slim ? Column(M.fillMaxWidth().fillParentMaxHeight(1 / k), { verticalArrangement: Arrangement.Center }, say(x[0], 12, Normal, K.soft), value(x, 14))
      : Row(M.fillMaxWidth().fillParentMaxHeight(1 / k), { verticalAlignment: middle }, say(x[0], z, Normal, K.soft, M.weight(1)), value(x, z))));
    const now = broad ? [row(6, face(cz), Spacer(gap), sky(30), big(26)), row(6, Column(M.weight(1), { verticalArrangement: Arrangement.spacedBy(3) }, say(shortDay + " · " + state, 13), say(place, 12, Normal, K.soft)), key)]
      : [face(cz), say(shortDay, slim ? 12 : 14), row(4, slim ? null : sky(28), big(26), Spacer(gap), key), tall || slim || old >= 2 ? say(state, 12) : null, !tall && !slim && old >= 2 ? null : say(slim ? span : place, 12, Normal, K.soft)];
    if (slim && !tall) return root(Column(M.fillMaxSize().padding({ horizontal: E, vertical: 14 }), { verticalArrangement: Arrangement.SpaceBetween }, now));
    return root(Column(M.fillMaxSize().padding(E), now, Spacer(M.height(8)), tall ? [arc(inW, 44), Spacer(M.height(4)), ends(slim ? 12 : 13), Spacer(M.height(8))] : null, list, tall && !low ? [Spacer(M.height(6)), rule, Spacer(M.height(8)), moonBlock(36, true)] : null));
  },
};
