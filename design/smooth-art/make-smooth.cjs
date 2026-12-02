// Usage: node design/smooth-art/make-smooth.cjs   (needs ImageMagick `magick`)
// Turns the Gemini originals in design/smooth-art/originals/ into the game art, as WebP, for both builds:
//   <city>         -> web/assets/cities/city_<city>.webp  + app drawable-nodpi/city_<city>.webp
//                     (cropped to the skyline, flat ground strip in the grass color, seamless edges)
//   <sprite>       -> web/assets/rear/<sprite>.webp       + app drawable-nodpi/<sprite>.webp
//                     (white background removed, trimmed, 384 px wide)
//   home_portrait  -> web/assets/ui/home_portrait.webp    + app drawable-nodpi/home_portrait.webp
// WebP at q88 keeps the soft gradients clean at a small fraction of the PNG size.
const fs = require('fs');
const path = require('path');
const { execFileSync } = require('child_process');
const ROOT = path.join(__dirname, '..', '..');
const SRC = path.join(__dirname, 'originals');
const WEB = path.join(ROOT, 'web', 'assets');
const APP = path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi');
const TMP = path.join(require('os').tmpdir(), 'lanedash-smooth');
for (const d of ['cities', 'rear', 'ui'].map((x) => path.join(WEB, x)).concat(TMP)) fs.mkdirSync(d, { recursive: true });
const magick = (...args) => execFileSync('magick', args, { maxBuffer: 1 << 28, stdio: ['ignore', 'pipe', 'pipe'] });
/** Writes tmp PNG as WebP to web/assets/<dir>/<name>.webp and the app drawable of the same name. */
function publish(tmpPng, dir, name) {
  const web = path.join(WEB, dir, name + '.webp');
  magick(tmpPng, '-quality', '88', '-define', 'webp:alpha-quality=100', '-define', 'webp:method=6', web);
  fs.copyFileSync(web, path.join(APP, name + '.webp'));
  return (fs.statSync(web).size / 1e3).toFixed(0) + 'KB';
}

const mix = (a, b, t) => {
  const pa = parseInt(a.slice(1), 16), pb = parseInt(b.slice(1), 16);
  const ch = (s) => Math.round(((pa >> s) & 255) * (1 - t) + ((pb >> s) & 255) * t);
  return '#' + [16, 8, 0].map((s) => ch(s).toString(16).padStart(2, '0')).join('').toUpperCase();
};
// Must match web/js/catalog.js haze and drawSmoothRoad's grass at the horizon.
const HAZE = { seoul: '#D39A8E', tokyo: '#A3B8DA', newyork: '#9DCBE6', paris: '#2B556B' };
const SMOOTH_GRASS = '#5DB86A';
const horizonGrass = (haze) => mix(mix(SMOOTH_GRASS, haze, 0.08), haze, 0.25);
const STRIP = 56;    // px of flat ground kept under the skyline
const SEAM = 64;     // px cross-faded so the right edge flows into the left edge
const MAX_W = 2400;  // keeps the file small
const ASPECT = 2.45; // width:height after trimming empty sky off the top, so a landmark never shows twice on screen
// The generator's sparkle watermark pokes above the ground strip; cover it with the wall just above it.
// [x, y, w, h] of the patch to cover, per city (source pixels); the rest of the mark is in the flattened ground.
const WATERMARK = { seoul: [2585, 1368, 110, 26] };

const files = fs.existsSync(SRC) ? fs.readdirSync(SRC).filter((f) => /\.(png|webp|jpe?g)$/i.test(f)) : [];
for (const f of files) {
  const id = path.parse(f).name;
  const src = path.join(SRC, f);
  if (HAZE[id]) backdrop(id, src);
  else if (id === 'home_portrait') title(id, src);
  else sprite(id, src);
}

/** Title screen: fills 1080x2160 (the app crops it top-weighted, the web centers it). */
function title(id, src) {
  const out = path.join(TMP, `${id}_out.png`);
  // Watermark on the road at bottom-right: cover it with plain road from just to its left.
  const [x, y, w, h] = [1365, 2580, 120, 120];
  const cover = ['(', '+clone', '-crop', `${w}x${h}+${x - w - 20}+${y}`, ')', '-geometry', `+${x}+${y}`, '-composite'];
  magick(src, ...cover, '-resize', '1080x2160^', '-gravity', 'center', '-extent', '1080x2160', '-strip', '-define', 'png:compression-level=9', out);
  console.log(`title ${id}: 1080x2160, ${publish(out, 'ui', id)} (check the bottom-right corner for a watermark)`);
}

function backdrop(id, src) {
  const [W, H] = magick('identify', '-format', '%w %h', src).toString().trim().split(' ').map(Number);
  const raw = magick(src, '-depth', '8', 'rgb:-');
  const px = (x, y) => { const o = (y * W + x) * 3; return raw[o] << 16 | raw[o + 1] << 8 | raw[o + 2]; };
  const near = (a, b) => Math.abs((a >> 16) - (b >> 16)) + Math.abs(((a >> 8) & 255) - ((b >> 8) & 255)) + Math.abs((a & 255) - (b & 255)) <= 24;
  // Walk up from the bottom-left ground color while rows stay (nearly) that color; the right edge is skipped
  // because the generator's watermark sits there.
  const flat = px(10, H - 1);
  let g = H - 1;
  for (; g > H / 2; g--) {
    let same = 0, total = 0;
    for (let x = 0; x < W - 300; x += 4) { total++; if (near(px(x, g), flat)) same++; }
    if (same / total < 0.95) break;
  }
  const grass = horizonGrass(HAZE[id]);
  const keep = g + 1 + STRIP;
  const t = (n) => path.join(TMP, `${id}_${n}.png`);
  const top = Math.max(0, Math.round(keep - W / ASPECT));
  const wm = WATERMARK[id];
  const cover = wm ? ['(', '+clone', '-crop', `${wm[2]}x${wm[3]}+${wm[0]}+${wm[1] - wm[3]}`, ')', '-geometry', `+${wm[0]}+${wm[1]}`, '-composite'] : [];
  // ...and the last few rows of it just above the ground line become ground.
  const tip = wm ? ['-fill', grass, '-draw', `rectangle ${wm[0]},${wm[1] + wm[3]} ${wm[0] + wm[2]},${g + 1}`] : [];
  magick(src, ...cover, ...tip, '-fill', grass, '-draw', `rectangle 0,${g + 1} ${W},${keep}`, '-crop', `${W}x${keep - top}+0+${top}`, '+repage', t('trim'));
  magick(t('trim'), '-crop', `${SEAM}x${keep - top}+${W - SEAM}+0`, '+repage', t('tail'));
  magick(t('trim'), '-crop', `${SEAM}x${keep - top}+0+0`, '+repage', t('head'));
  magick(t('trim'), '-crop', `${W - 2 * SEAM}x${keep - top}+${SEAM}+0`, '+repage', t('mid'));
  magick(t('tail'), t('head'), '(', '-size', `${keep - top}x${SEAM}`, 'gradient:black-white', '-rotate', '-90', ')', '-compose', 'over', '-composite', t('blend'));
  const out = path.join(TMP, `${id}_out.png`);
  magick(t('blend'), t('mid'), '+append', '+repage', '-resize', `${MAX_W}x>`, '-strip', '-define', 'png:compression-level=9', out);
  console.log(`city ${id}: src ${W}x${H}, ground row ${g}, grass ${grass}, ${publish(out, 'cities', 'city_' + id)}`);
}

function sprite(id, src) {
  const [W, H] = magick('identify', '-format', '%w %h', src).toString().trim().split(' ').map(Number);
  const out = path.join(TMP, `${id}_out.png`);
  // Flood the white background from every corner (the outline keeps the white license plate inside),
  // eat the 1 px white fringe, trim, and size like the pixel sprites.
  const fills = [[0, 0], [W - 1, 0], [0, H - 1], [W - 1, H - 1]].flatMap(([x, y]) => ['-draw', `color ${x},${y} floodfill`]);
  // The generator's sparkle watermark sits in the bottom-right margin; whiten that corner first so it can't
  // survive as a floating island that the trim would keep.
  const corner = ['-fill', 'white', '-draw', `rectangle ${Math.round(W * 0.88)},${Math.round(H * 0.88)} ${W},${H}`];
  magick(src, ...corner, '-alpha', 'set', '-fuzz', '8%', '-fill', 'none', ...fills,
    '-channel', 'A', '-morphology', 'Erode', 'Disk:1.5', '+channel',
    '-trim', '+repage', '-resize', '384x', '-strip', '-define', 'png:compression-level=9', out);
  const dims = magick('identify', '-format', '%wx%h', out).toString().trim();
  console.log(`sprite ${id}: ${dims}, ${publish(out, 'rear', id)}`);
}
