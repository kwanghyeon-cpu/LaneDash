// Behind-the-car "highway" mode — the drawing half. Ported from ui/screens/HighwayScreen.kt and
// HighwayFx.kt. Needs highway-engine.js and art.js (drawCitySkylineSprite, drawRoadHaze,
// drawGroundShadow, hexA, updateFxQuality / fxState) to be loaded first.

// Long enough that the light/dark bands pass slowly (a full light+dark cycle is twice this).
const HW_STRIPE_LENGTH = 3;

// Lane dividers are short dashes, like a real highway: one dash per HW_DASH_PERIOD world units. Far
// away a dash is thinner than a screen row and would shimmer, so past HW_DASH_FADE_DISTANCE the
// divider is drawn as a faint continuous line instead.
const HW_DASH_PERIOD = 4;
const HW_DASH_FRACTION = 0.33;
const HW_DASH_FADE_DISTANCE = 20;
// Clean casual look: soft grass, slate asphalt, concrete curbs and pale sidewalks, white lines (mirrors HighwayScreen.kt).
const HW_SMOOTH_GRASS = '#5DB86A';
const HW_ASPHALT = '#4A505D';
const HW_CURB_COLOR = '#CFCBC3';
const HW_SIDEWALK_COLOR = '#E4DFD5';
/** Outer edge of the curb, in road half-widths (the sidewalk runs from here to HW_SIDEWALK_OUTER). */
const HW_CURB_OUTER = 1.06;
/** Scale applied to the road layer so its vibration never exposes an empty edge. */
const HW_SHAKE_ZOOM = 1.02;
const HW_MAX_LEAN_DEGREES = 4;
const HW_VIGNETTE_MAX_ALPHA = 0.5;
/** Pickup badge radius, in road half-widths at the same depth. */
const HW_ITEM_RADIUS = 0.17;

const hwStrips = new RoadStrips();

/** Blends two #RRGGBB colors; t = 0 gives a, t = 1 gives b. */
/** Like mixHex, but returns #RRGGBB so the result can be mixed again. */
function mixHexToHex(a, b, t) {
  const pa = parseInt(a.slice(1), 16);
  const pb = parseInt(b.slice(1), 16);
  const ch = (shift) => Math.round(((pa >> shift) & 255) * (1 - t) + ((pb >> shift) & 255) * t);
  return '#' + [16, 8, 0].map((shift) => ch(shift).toString(16).padStart(2, '0')).join('');
}

function mixHex(a, b, t) {
  const pa = parseInt(a.slice(1), 16);
  const pb = parseInt(b.slice(1), 16);
  const ch = (shift) => Math.round(((pa >> shift) & 255) * (1 - t) + ((pb >> shift) & 255) * t);
  return `rgb(${ch(16)},${ch(8)},${ch(0)})`;
}

const HW_ROADSIDE_SPACING = 5;
/** Lateral positions (road half-widths): lamps stand on the sidewalk, trees on the grass beyond it. */
const HW_LAMP_LATERAL = 1.17;
/** A pair of lamps stands at every this-many roadside slots. */
const HW_LAMP_EVERY = 4;
const HW_TREE_LATERAL = 1.52;
const HW_SIDEWALK_OUTER = 1.25;
const HW_POLE_COLOR = '#566072';
const HW_LAMP_LIGHT = '#FFF4D6';
const HW_TREE_DARK = '#2E7D46';
const HW_TREE_MID = '#3FA35A';
const HW_TREE_LIGHT = '#7ACB7E';
const HW_TRUNK_COLOR = '#6B5A4C';

/**
 * A tidy boulevard: slim lamps in pairs on both sidewalks, round two-tone trees on the grass, all
 * scrolling past at the road's own pace. Drawn far to near so near ones overlap far ones, and faded
 * toward the haze with distance.
 */
function drawHighwayRoadside(ctx, w, h, cameraZ, horizonY, rowH, city) {
  const roadH = h - horizonY;
  const firstIndex = Math.floor(cameraZ / HW_ROADSIDE_SPACING) + 1;
  const slots = Math.floor(HW_DRAW_DISTANCE / HW_ROADSIDE_SPACING) + 1;
  for (let n = slots; n >= 0; n--) { // far to near
    const index = firstIndex + n;
    const dz = index * HW_ROADSIDE_SPACING - cameraZ;
    if (dz < HW_D0 || dz > HW_DRAW_DISTANCE) continue;
    const t = tForDz(dz);
    const y = horizonY + roadH * t;
    const hw = roadHalfWidth(t, w);
    const cx = hwStrips.centerXAt(y, h, rowH);
    const objScale = 0.35 + 0.65 * t; // objects shrink with distance faster than the wide far road
    const fog = (1 - t) * 0.3;
    ctx.globalAlpha = fadeForDz(dz);

    // Trees on both sides, every slot, a little in and out so the row does not look stamped.
    const r = hw * 0.3 * objScale;
    const shadow = 'rgba(20,60,30,0.2)';
    const dark = mixHex(HW_TREE_DARK, city.haze, fog), mid = mixHex(HW_TREE_MID, city.haze, fog);
    const light = mixHex(HW_TREE_LIGHT, city.haze, fog), trunk = mixHex(HW_TRUNK_COLOR, city.haze, fog);
    for (const side of [-1, 1]) {
      const lateral = HW_TREE_LATERAL + ((index + (side > 0 ? 1 : 0)) % 2) * 0.38;
      const tx = cx + side * lateral * hw;
      const size = r * (((index * 7 + (side > 0 ? 3 : 0)) % 5) * 0.06 + 0.88);
      ctx.fillStyle = shadow;
      ctx.beginPath(); ctx.ellipse(tx, y, size * 1.15, size * 0.3, 0, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = trunk;
      ctx.beginPath(); ctx.moveTo(tx - size * 0.13, y); ctx.lineTo(tx - size * 0.07, y - size * 1.3);
      ctx.lineTo(tx + size * 0.07, y - size * 1.3); ctx.lineTo(tx + size * 0.13, y); ctx.closePath(); ctx.fill();
      const cy = y - size * 1.75;
      ctx.fillStyle = dark; // the crown: three overlapping puffs, lit from the upper left
      ctx.beginPath();
      ctx.arc(tx - size * 0.42, cy + size * 0.18, size * 0.62, 0, Math.PI * 2);
      ctx.arc(tx + size * 0.42, cy + size * 0.18, size * 0.62, 0, Math.PI * 2);
      ctx.arc(tx, cy - size * 0.22, size * 0.72, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = mid;
      ctx.beginPath();
      ctx.arc(tx - size * 0.36, cy + size * 0.08, size * 0.48, 0, Math.PI * 2);
      ctx.arc(tx - size * 0.04, cy - size * 0.3, size * 0.56, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = light;
      ctx.beginPath(); ctx.ellipse(tx - size * 0.22, cy - size * 0.5, size * 0.26, size * 0.17, -0.5, 0, Math.PI * 2); ctx.fill();
    }

    // Lamps: a pair every HW_LAMP_EVERY slots (sparse, so they mark the pace without crowding), curving over the road.
    if (index % HW_LAMP_EVERY === 0) {
      const poleH = hw * 1.6 * objScale;
      const base = Math.max(1.5, hw * 0.06 * objScale), top = base * 0.6;
      const pole = mixHex(HW_POLE_COLOR, city.haze, fog);
      for (const side of [-1, 1]) {
        const px = cx + side * HW_LAMP_LATERAL * hw;
        const reach = -side * hw * 0.3 * objScale;
        const topY = y - poleH;
        ctx.fillStyle = shadow;
        ctx.beginPath(); ctx.ellipse(px, y, base * 2.2, base * 0.7, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = pole;
        ctx.beginPath(); // tapered pole that bends into the arm
        ctx.moveTo(px - base / 2, y);
        ctx.lineTo(px - top / 2, topY + poleH * 0.1);
        ctx.quadraticCurveTo(px - top / 2, topY - top / 2, px + reach, topY - top / 2);
        ctx.lineTo(px + reach, topY + top / 2);
        ctx.quadraticCurveTo(px + top / 2, topY + top / 2, px + top / 2, topY + poleH * 0.1);
        ctx.lineTo(px + base / 2, y);
        ctx.closePath(); ctx.fill();
        // Slim LED head with a soft glow beneath it.
        const headW = hw * 0.15 * objScale, headH = Math.max(2, top * 1.5);
        const hx = px + reach - (side < 0 ? headW * 0.85 : headW * 0.15);
        ctx.fillStyle = 'rgba(255,236,180,0.22)';
        ctx.beginPath(); ctx.ellipse(hx + headW / 2, topY + headH * 2, headW * 0.9, headH * 2.4, 0, 0, Math.PI * 2); ctx.fill();
        ctx.fillStyle = pole;
        ctx.beginPath(); ctx.roundRect(hx, topY - headH * 0.2, headW, headH, headH / 2); ctx.fill();
        ctx.fillStyle = HW_LAMP_LIGHT;
        ctx.fillRect(hx + headW * 0.12, topY + headH * 0.55, headW * 0.76, Math.max(1, headH * 0.3));
      }
    }
  }
  ctx.globalAlpha = 1;
}

const HW_SPEED_LINE_COUNT = 14;

/**
 * Streaks rushing outward from near the vanishing point, only once you are well past cruising
 * speed (speedRatio 0..1 of the top speed), so the top end feels different from the start.
 */
function drawHighwaySpeedLines(ctx, w, h, speedRatio, elapsedSeconds, focalY) {
  const strength = Math.min(1, Math.max(0, (speedRatio - 0.6) / 0.4));
  if (strength <= 0.02) return;
  const cx = w / 2;
  const maxR = Math.hypot(cx, h - focalY);
  const stroke = Math.max(2, w * 0.0035);
  ctx.lineCap = 'butt';
  for (let i = 0; i < HW_SPEED_LINE_COUNT; i++) {
    const phase = (elapsedSeconds * 1.9 + i * 0.371) % 1;
    const side = i % 2 === 0 ? 1 : -1;
    const spread = (((i * 53) % 100) / 100 - 0.5) * 1.7; // ~ -49..49 degrees in radians
    const dirX = side * Math.cos(spread);
    const dirY = Math.sin(spread);
    const r0 = maxR * (0.28 + 0.62 * phase);
    const r1 = r0 + maxR * (0.04 + 0.14 * phase);
    ctx.strokeStyle = `rgba(255,255,255,${(strength * 0.42 * phase).toFixed(3)})`;
    ctx.lineWidth = stroke * (0.6 + phase);
    ctx.beginPath();
    ctx.moveTo(cx + dirX * r0, focalY + dirY * r0);
    ctx.lineTo(cx + dirX * r1, focalY + dirY * r1);
    ctx.stroke();
  }
}

/** Rear-view sprite, bottom-anchored; the height follows the image's own aspect ratio. */
function drawHighwayRearSprite(ctx, img, cx, bottomY, width, leanRadians, fallbackColor) {
  if (!img || !img.complete || img.naturalWidth === 0) {
    const height = width * 0.8;
    drawGroundShadow(ctx, cx, bottomY, width, height);
    ctx.fillStyle = fallbackColor;
    ctx.fillRect(cx - width / 2, bottomY - height, width, height);
    return;
  }
  const height = width * img.naturalHeight / img.naturalWidth;
  drawGroundShadow(ctx, cx, bottomY, width, height);
  // Leaning pivots on the tires' contact line so the car rolls into the turn, not off its shadow.
  ctx.save();
  ctx.translate(cx, bottomY);
  ctx.rotate(leanRadians);
  ctx.drawImage(img, -width / 2, -height, width, height);
  ctx.restore();
}

let hwVignette = { key: '', gradient: null };

/** Tunnel vision: the screen edges darken as the speed climbs. */
function drawHighwayVignette(ctx, w, h, speedRatio) {
  const alpha = Math.min(1, Math.max(0, (speedRatio - 0.5) / 0.5)) * HW_VIGNETTE_MAX_ALPHA;
  if (alpha <= 0.01) return;
  const key = `${w}x${h}`;
  if (hwVignette.key !== key) {
    const g = ctx.createRadialGradient(w / 2, h * 0.55, 0, w / 2, h * 0.55, Math.hypot(w, h) * 0.55);
    g.addColorStop(0.5, 'rgba(0,0,0,0)');
    g.addColorStop(1, 'rgba(0,0,0,1)');
    hwVignette = { key, gradient: g };
  }
  ctx.globalAlpha = alpha;
  ctx.fillStyle = hwVignette.gradient;
  ctx.fillRect(0, 0, w, h);
  ctx.globalAlpha = 1;
}

/** Draws one full highway frame. `images` maps sprite path -> HTMLImageElement. */
function drawHighwayFrame(ctx, w, h, engine, city, car, images) {
  const horizonY = h * HW_HORIZON_FRACTION;
  const roadH = h - horizonY;
  const rowH = Math.max(3, roadH / 110);
  const speedRatio = Math.min(1, Math.max(0, engine.speed / HW.MAX_SPEED));
  const fancy = !fxState.low;

  // Road vibration: a slow, small sway that grows with speed (a fast jitter of the whole picture tires
  // the eyes). The slight zoom keeps the shifted frame from showing an empty edge.
  const amplitude = h * 0.0004 * speedRatio * speedRatio;
  const shakeY = Math.sin(engine.z * 0.45) * amplitude;
  ctx.save();
  ctx.translate(w / 2, h / 2 + shakeY);
  ctx.scale(HW_SHAKE_ZOOM, HW_SHAKE_ZOOM);
  ctx.translate(-w / 2, -h / 2);

  // The road first: the skyline reads its bend (see skylineScroll).
  hwStrips.compute(engine.z, w, horizonY, h, rowH, HW_STRIPE_LENGTH);
  const drewSky = drawCitySkylineSprite(ctx, images[city.sprite], w, horizonY, skylineScroll(hwStrips, w), 1);
  if (!drewSky) {
    const grad = ctx.createLinearGradient(0, 0, 0, horizonY);
    grad.addColorStop(0, city.skyTop);
    grad.addColorStop(1, city.skyBottom);
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, w, horizonY);
  }

  // Stripes, curbs and dashes blend toward their average color when they would flicker.
  const bandBlur = patternBlur(engine.speed, HW_STRIPE_LENGTH * 2) * 0.5;
  const dashBlur = patternBlur(engine.speed, HW_DASH_PERIOD);
  drawSmoothRoad(ctx, w, h, horizonY, roadH, engine, city, bandBlur, dashBlur);

  drawHighwayRoadside(ctx, w, h, engine.z, horizonY, rowH, city);
  drawHighwayFrameRest(ctx, w, h, horizonY, roadH, rowH, speedRatio, fancy, engine, city, car, images);
}

/**
 * The road is one continuous shape through the strip centers, so its
 * edges and curves are smooth; grass is a soft gradient and the speed bands are faint.
 */
function drawSmoothRoad(ctx, w, h, horizonY, roadH, engine, city, bandBlur, dashBlur) {
  const n = hwStrips.count;
  if (n < 2) return;
  // Edge points: the screen bottom, each strip's middle row, then the horizon.
  const ys = [h + 2], cx = [hwStrips.centerX[0]], hw = [hwStrips.halfWidth[0]];
  for (let i = 0; i < n; i++) {
    ys.push((hwStrips.yTop[i] + hwStrips.yBottom[i]) / 2);
    cx.push(hwStrips.centerX[i]);
    hw.push(hwStrips.halfWidth[i]);
  }
  ys.push(horizonY); cx.push(hwStrips.centerX[n - 1]); hw.push(roadHalfWidth(0, w));
  const m = ys.length;
  const quad = (path, k, a0, a1) => { // between edge points k and k+1, lateral a0..a1 in half-widths
    path.moveTo(cx[k] + a0 * hw[k], ys[k]);
    path.lineTo(cx[k] + a1 * hw[k], ys[k]);
    path.lineTo(cx[k + 1] + a1 * hw[k + 1], ys[k + 1]);
    path.lineTo(cx[k + 1] + a0 * hw[k + 1], ys[k + 1]);
    path.closePath();
  };
  const bandOf = (k) => hwStrips.band[Math.min(n - 1, Math.max(0, k - 1))];
  const faint = 1 - bandBlur * 2;

  // Grass: a soft gradient that lightens into the haze, with barely-there mowing bands.
  const grass = mixHexToHex(HW_SMOOTH_GRASS, city.haze, 0.08);
  const g = ctx.createLinearGradient(0, horizonY, 0, h);
  g.addColorStop(0, mixHex(grass, city.haze, 0.25));
  g.addColorStop(1, mixHex(grass, '#1E5C2A', 0.25));
  ctx.fillStyle = g;
  ctx.fillRect(0, horizonY, w, roadH);
  const mow = new Path2D();
  for (let k = 0; k < m - 1; k++) if (bandOf(k)) { mow.rect(0, ys[k + 1], w, ys[k] - ys[k + 1] + 0.5); }
  ctx.fillStyle = `rgba(255,255,255,${(0.05 * faint).toFixed(3)})`;
  ctx.fill(mow);

  // Sidewalk: pale pavers between the curb and the grass. The joints pass by with the road, which
  // keeps the sense of speed now that the curb is plain concrete.
  const walk = new Path2D(), walkEdge = new Path2D(), joints = new Path2D();
  for (let k = 0; k < m - 1; k++) {
    quad(walk, k, -HW_SIDEWALK_OUTER, -HW_CURB_OUTER); quad(walk, k, HW_CURB_OUTER, HW_SIDEWALK_OUTER);
    quad(walkEdge, k, -HW_SIDEWALK_OUTER - 0.02, -HW_SIDEWALK_OUTER); quad(walkEdge, k, HW_SIDEWALK_OUTER, HW_SIDEWALK_OUTER + 0.02);
    if (bandOf(k) !== bandOf(k + 1)) {
      const y = ys[k + 1], jh = Math.max(0.7, (ys[k] - ys[k + 1]) * 0.18);
      for (const side of [-1, 1]) {
        const x0 = cx[k + 1] + side * HW_CURB_OUTER * hw[k + 1], x1 = cx[k + 1] + side * HW_SIDEWALK_OUTER * hw[k + 1];
        joints.rect(Math.min(x0, x1), y - jh / 2, Math.abs(x1 - x0), jh);
      }
    }
  }
  const wg = ctx.createLinearGradient(0, horizonY, 0, h);
  wg.addColorStop(0, mixHex(HW_SIDEWALK_COLOR, city.haze, 0.35));
  wg.addColorStop(1, HW_SIDEWALK_COLOR);
  ctx.fillStyle = wg; ctx.fill(walk);
  ctx.fillStyle = `rgba(120,110,95,${(0.22 * faint).toFixed(3)})`; ctx.fill(joints);
  ctx.fillStyle = mixHex('#B3AB9C', city.haze, 0.2); ctx.fill(walkEdge);

  // Curb: plain concrete with a lit top edge and a thin shadow where it meets the road.
  const curb = new Path2D(), curbTop = new Path2D(), gutter = new Path2D();
  for (let k = 0; k < m - 1; k++) {
    quad(curb, k, -HW_CURB_OUTER, -1); quad(curb, k, 1, HW_CURB_OUTER);
    quad(curbTop, k, -HW_CURB_OUTER, -HW_CURB_OUTER + 0.02); quad(curbTop, k, HW_CURB_OUTER - 0.02, HW_CURB_OUTER);
    quad(gutter, k, -1.012, -1); quad(gutter, k, 1, 1.012);
  }
  ctx.fillStyle = mixHex(HW_CURB_COLOR, city.haze, 0.15); ctx.fill(curb);
  ctx.fillStyle = 'rgba(255,255,255,0.55)'; ctx.fill(curbTop);
  ctx.fillStyle = 'rgba(20,22,30,0.35)'; ctx.fill(gutter);

  // Asphalt: one cool slate shape for every city, lighter into the haze, darker toward its edges.
  const road = new Path2D();
  road.moveTo(cx[0] - hw[0], ys[0]);
  for (let k = 1; k < m; k++) road.lineTo(cx[k] - hw[k], ys[k]);
  for (let k = m - 1; k >= 0; k--) road.lineTo(cx[k] + hw[k], ys[k]);
  road.closePath();
  const asphalt = mixHexToHex(HW_ASPHALT, city.haze, 0.08);
  const rg = ctx.createLinearGradient(0, horizonY, 0, h);
  rg.addColorStop(0, mixHex(asphalt, city.haze, 0.4));
  rg.addColorStop(0.5, mixHex(asphalt, '#FFFFFF', 0.02));
  rg.addColorStop(1, mixHex(asphalt, '#22252D', 0.3));
  ctx.fillStyle = rg;
  ctx.fill(road);
  const shoulders = new Path2D(), sheen = new Path2D();
  for (let k = 0; k < m - 1; k++) {
    quad(shoulders, k, -1, -0.8); quad(shoulders, k, 0.8, 1);
    if (bandOf(k)) quad(sheen, k, -1, 1);
  }
  ctx.fillStyle = 'rgba(15,18,26,0.12)'; ctx.fill(shoulders);
  ctx.fillStyle = `rgba(255,255,255,${(0.02 * faint).toFixed(3)})`; ctx.fill(sheen);

  // Solid white edge lines and white lane dashes, all as continuous quads.
  const edges = new Path2D(), dashes = new Path2D(), farLines = new Path2D(), blurred = new Path2D();
  for (let k = 0; k < m - 1; k++) {
    quad(edges, k, -0.965, -0.935); quad(edges, k, 0.935, 0.965);
    const depth = hwStrips.dz[Math.min(n - 1, Math.max(0, k - 1))];
    const phase = (engine.z + depth) / HW_DASH_PERIOD;
    const on = phase - Math.floor(phase) < HW_DASH_FRACTION;
    for (let d = 1; d < HW_LANE_COUNT; d++) {
      const a = -1 + HW_LANE_SPACING * d;
      if (depth > HW_DASH_FADE_DISTANCE) quad(farLines, k, a - 0.012, a + 0.012);
      else {
        if (on) quad(dashes, k, a - 0.017, a + 0.017);
        if (dashBlur > 0) quad(blurred, k, a - 0.017, a + 0.017);
      }
    }
  }
  ctx.fillStyle = 'rgba(255,255,255,0.9)'; ctx.fill(edges);
  ctx.fillStyle = 'rgba(255,255,255,0.28)'; ctx.fill(farLines);
  if (dashBlur > 0) { ctx.fillStyle = `rgba(255,255,255,${(0.85 * HW_DASH_FRACTION * dashBlur).toFixed(3)})`; ctx.fill(blurred); }
  ctx.fillStyle = `rgba(255,255,255,${(0.85 * (1 - dashBlur)).toFixed(3)})`; ctx.fill(dashes);
}

/** Everything after the road surface and roadside: haze, pickups, traffic, the player, effects. */
function drawHighwayFrameRest(ctx, w, h, horizonY, roadH, rowH, speedRatio, fancy, engine, city, car, images) {
  if (fancy) {
    drawRoadHaze(ctx, city, w, horizonY, roadH);
    drawHighwaySpeedLines(ctx, w, h, speedRatio, engine.elapsedSeconds, horizonY + roadH * 0.2);
  }

  // Pickups, far to near; they hover just above the road with a small shadow.
  const itemsFarToNear = engine.items.slice().sort((a, b) => b.z - a.z);
  for (const item of itemsFarToNear) {
    const dz = item.z - engine.z;
    if (dz < 1 || dz > HW_DRAW_DISTANCE) continue;
    const t = tForDz(dz);
    const y = horizonY + roadH * t;
    const half = roadHalfWidth(t, w);
    const pulse = 1 + 0.08 * Math.sin(engine.elapsedSeconds * 6 + item.id);
    const radius = HW_ITEM_RADIUS * half * pulse;
    const cx = hwStrips.centerXAt(y, h, rowH) + item.lx * half;
    ctx.save();
    ctx.globalAlpha = fadeForDz(dz);
    const color = item.type === 'FUEL' ? FUEL_ITEM_COLOR : item.type === 'SHIELD' ? SHIELD_ITEM_COLOR : MAGNET_ITEM_COLOR;
    // A pickup must never be mistaken for a car: a pad ringed on the road, a halo, a white rim and
    // a gentle bob — none of which a vehicle or an obstacle has.
    ctx.strokeStyle = hexA(color, 0.85);
    ctx.lineWidth = Math.max(2, radius * 0.14);
    ctx.beginPath();
    ctx.ellipse(cx, y, radius * 1.5, radius * 0.38, 0, 0, Math.PI * 2);
    ctx.stroke();
    const cy = y - radius * 1.35 + Math.sin(engine.elapsedSeconds * 4 + item.id) * radius * 0.12;
    const halo = ctx.createRadialGradient(cx, cy, 0, cx, cy, radius * 2.3);
    halo.addColorStop(0, hexA(color, 0.6));
    halo.addColorStop(1, hexA(color, 0));
    ctx.fillStyle = halo;
    ctx.beginPath();
    ctx.arc(cx, cy, radius * 2.3, 0, Math.PI * 2);
    ctx.fill();
    if (item.type === 'FUEL') drawFuelCanItem(ctx, cx, cy, radius);
    else if (item.type === 'SHIELD') drawShieldItem(ctx, cx, cy, radius);
    else drawMagnetItem(ctx, cx, cy, radius);
    ctx.strokeStyle = 'rgba(255,255,255,0.9)';
    ctx.lineWidth = Math.max(1.5, radius * 0.1);
    ctx.beginPath();
    ctx.arc(cx, cy, radius * 1.1, 0, Math.PI * 2);
    ctx.stroke();
    ctx.restore();
  }

  // Traffic, far to near so closer cars paint over farther ones.
  const sorted = engine.traffic.slice().sort((a, b) => b.z - a.z);
  for (const traffic of sorted) {
    const dz = traffic.z - engine.z;
    if (dz < 1 || dz > HW_DRAW_DISTANCE) continue;
    const t = tForDz(dz);
    const y = horizonY + roadH * t;
    const half = roadHalfWidth(t, w);
    const width = traffic.kind.halfWidth * 2 * half;
    const cx = hwStrips.centerXAt(y, h, rowH) + traffic.lx * half;
    ctx.save();
    ctx.globalAlpha = fadeForDz(dz);
    drawHighwayRearSprite(ctx, images[traffic.kind.sprite], cx, y, width, 0, traffic.kind.color);
    ctx.restore();
  }

  // The road is fixed at the bottom of the screen: the car moves across it.
  const playerY = horizonY + roadH * HW_PLAYER_T;
  const playerHalf = roadHalfWidth(HW_PLAYER_T, w);
  const playerCx = hwStrips.centerXAt(playerY, h, rowH) + engine.playerX * playerHalf;
  const playerWidth = HW.PLAYER_DRAW_WIDTH * playerHalf;
  const playerImg = images[car.rearSprite];
  const playerHeight = playerImg && playerImg.naturalWidth ? playerWidth * playerImg.naturalHeight / playerImg.naturalWidth : playerWidth * 0.8;
  drawHighwayRearSprite(
    ctx, playerImg, playerCx, playerY, playerWidth,
    engine.steerLean * HW_MAX_LEAN_DEGREES * Math.PI / 180, '#E63946',
  );
  // Power-up effects around the car.
  const bodyY = playerY - playerHeight / 2;
  if (engine.magnetTimeLeft > 0) drawMagnetAura(ctx, playerCx, bodyY, playerWidth * 0.62, playerHeight * 0.95, engine.elapsedSeconds * 60);
  if (engine.shieldTimeLeft > 0) {
    // Blinks during the last 1.5 s so you see it about to run out.
    const ending = engine.shieldTimeLeft < 1.5;
    const alpha = ending && Math.floor(engine.shieldTimeLeft * 8) % 2 === 0 ? 0.3 : 1;
    drawShieldBubble(ctx, playerCx, bodyY, playerWidth * 0.58, playerHeight * 0.85, alpha);
  }

  ctx.restore();
  if (fancy) drawHighwayVignette(ctx, w, h, speedRatio);
}
