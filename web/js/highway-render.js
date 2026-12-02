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
const HW_GRASS = '#2E7D32';
const HW_GRASS_DARK = '#276B2A';
const HW_RUMBLE_RED = '#C4343A';
const HW_RUMBLE_WHITE = '#D8D8D8';
/**
 * Art style trial: 'pixel' (retro, default) or 'smooth' (clean casual illustration), picked with ?art=smooth.
 * Smooth mode draws the road as continuous shapes and loads sprites from assets/smooth/ when present.
 */
let HW_ART_STYLE = (typeof location !== 'undefined' && new URLSearchParams(location.search).get('art') === 'smooth') ? 'smooth' : 'pixel';
const HW_SMOOTH_GRASS = '#5DB86A';
const HW_SMOOTH_CURB_A = '#EF7B6B';
const HW_SMOOTH_CURB_B = '#F6F1E7';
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
/** Lateral position (road half-widths) of lamp posts and bushes, just outside the rumble strip. */
const HW_LAMP_LATERAL = 1.34;
const HW_BUSH_LATERAL = 1.62;

/**
 * Lamp posts on one side and bushes on the other, alternating, scrolling past at the road's own
 * pace — nothing tells you how fast you are going like objects whizzing by at the edge. Drawn
 * before the road haze so far ones fade into it.
 */
function drawHighwayRoadside(ctx, w, h, cameraZ, horizonY, rowH, city) {
  const roadH = h - horizonY;
  const posts = new Path2D();
  const lamps = new Path2D();
  const bushes = new Path2D();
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
    const lampSide = index % 2 === 0 ? -1 : 1;

    const postW = Math.max(1, hw * 0.035);
    // Posts and bushes shrink with distance faster than the (wide) far road does.
    const objScale = 0.35 + 0.65 * t;
    const postH = hw * 1.5 * objScale;
    const lampX = cx + lampSide * HW_LAMP_LATERAL * hw;
    posts.rect(lampX - postW / 2, y - postH, postW, postH);
    // The arm reaches over the road, with the light at its tip.
    const armEndX = lampX - lampSide * hw * 0.26;
    posts.rect(Math.min(lampX, armEndX), y - postH, Math.abs(armEndX - lampX), postW);
    const lampW = hw * 0.11 * objScale;
    lamps.rect(armEndX - lampW / 2, y - postH + postW, lampW, postW * 1.2);

    const bushR = hw * 0.16 * objScale;
    const bushX = cx - lampSide * HW_BUSH_LATERAL * hw;
    bushes.moveTo(bushX + bushR * 1.3, y - bushR * 0.75);
    bushes.ellipse(bushX, y - bushR * 0.75, bushR * 1.3, bushR * 0.75, 0, 0, Math.PI * 2);
  }
  ctx.fillStyle = mixHex('#1F5E27', city.haze, 0.2);
  ctx.fill(bushes);
  ctx.fillStyle = mixHex('#3A3F4B', city.haze, 0.15);
  ctx.fill(posts);
  ctx.fillStyle = '#FFE9A8';
  ctx.fill(lamps);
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

  // Stripes, rumble strips and dashes blend toward their average color when they would flicker.
  const bandBlur = patternBlur(engine.speed, HW_STRIPE_LENGTH * 2) * 0.5;
  const dashBlur = patternBlur(engine.speed, HW_DASH_PERIOD);
  const grassLight = mixHexToHex(HW_GRASS, city.haze, 0.2);
  const grassDark = mixHexToHex(HW_GRASS_DARK, city.haze, 0.2);
  ctx.fillStyle = mixHex(grassLight, grassDark, bandBlur);
  ctx.fillRect(0, horizonY, w, roadH);

  if (HW_ART_STYLE === 'smooth') drawSmoothRoad(ctx, w, h, horizonY, roadH, engine, city, bandBlur, dashBlur);
  else drawPixelRoad(ctx, w, horizonY, roadH, engine, city, bandBlur, dashBlur, grassLight, grassDark);

  drawHighwayRoadside(ctx, w, h, engine.z, horizonY, rowH, city);
  drawHighwayFrameRest(ctx, w, h, horizonY, roadH, rowH, speedRatio, fancy, engine, city, car, images);
}

/** The original retro look: every screen row is a flat strip, so edges step like 16-bit racers. */
function drawPixelRoad(ctx, w, horizonY, roadH, engine, city, bandBlur, dashBlur, grassLight, grassDark) {
  const darkGrass = new Path2D();
  const roadLight = new Path2D();
  const roadDark = new Path2D();
  const rumbleRed = new Path2D();
  const rumbleWhite = new Path2D();
  const laneMarks = new Path2D();
  const laneMarksFar = new Path2D();
  const laneMarksBlurred = new Path2D();
  for (let i = 0; i < hwStrips.count; i++) {
    const top = hwStrips.yTop[i];
    const height = hwStrips.yBottom[i] + 0.5 - top;
    const cx = hwStrips.centerX[i];
    const hw = hwStrips.halfWidth[i];
    const odd = hwStrips.band[i] === 1;
    if (odd) darkGrass.rect(0, top, w, height);
    const rumble = hw * 0.14;
    const rumblePath = odd ? rumbleWhite : rumbleRed;
    rumblePath.rect(cx - hw - rumble, top, rumble, height);
    rumblePath.rect(cx + hw, top, rumble, height);
    (odd ? roadDark : roadLight).rect(cx - hw, top, hw * 2, height);
    const depth = hwStrips.dz[i];
    const dashPhase = (engine.z + depth) / HW_DASH_PERIOD;
    const far = depth > HW_DASH_FADE_DISTANCE;
    const half = hw * 0.02;
    const dashOn = dashPhase - Math.floor(dashPhase) < HW_DASH_FRACTION;
    for (let divider = 1; divider < HW_LANE_COUNT; divider++) {
      const x = cx + (-1 + HW_LANE_SPACING * divider) * hw - half;
      if (far) laneMarksFar.rect(x, top, half * 2, height);
      else {
        if (dashOn) laneMarks.rect(x, top, half * 2, height);
        if (dashBlur > 0) laneMarksBlurred.rect(x, top, half * 2, height);
      }
    }
  }
  ctx.fillStyle = mixHex(grassDark, grassLight, bandBlur);
  ctx.fill(darkGrass);
  ctx.fillStyle = mixHex(HW_RUMBLE_RED, HW_RUMBLE_WHITE, bandBlur);
  ctx.fill(rumbleRed);
  ctx.fillStyle = mixHex(HW_RUMBLE_WHITE, HW_RUMBLE_RED, bandBlur);
  ctx.fill(rumbleWhite);
  ctx.fillStyle = mixHex(city.roadColor, '#FFFFFF', 0.10 - 0.05 * bandBlur);
  ctx.fill(roadLight);
  ctx.fillStyle = mixHex(city.roadColor, '#FFFFFF', 0.05 + 0.05 * bandBlur);
  ctx.fill(roadDark);
  ctx.fillStyle = hexA(city.roadLineColor, 0.4);
  ctx.fill(laneMarksFar);
  // Blurred dashes become a steady line as bright as the dashes are on average.
  if (dashBlur > 0) {
    ctx.fillStyle = hexA(city.roadLineColor, 0.9 * HW_DASH_FRACTION * dashBlur);
    ctx.fill(laneMarksBlurred);
  }
  ctx.fillStyle = hexA(city.roadLineColor, 0.9 * (1 - dashBlur));
  ctx.fill(laneMarks);
}

/**
 * Clean casual look (trial, ?art=smooth): the road is one continuous shape through the strip centers, so its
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

  // Curb: soft coral and cream blocks just outside the road edge.
  const curbA = new Path2D(), curbB = new Path2D();
  for (let k = 0; k < m - 1; k++) {
    const p = bandOf(k) ? curbA : curbB;
    quad(p, k, -1.12, -1); quad(p, k, 1, 1.12);
  }
  ctx.fillStyle = mixHex(HW_SMOOTH_CURB_A, HW_SMOOTH_CURB_B, bandBlur); ctx.fill(curbA);
  ctx.fillStyle = mixHex(HW_SMOOTH_CURB_B, HW_SMOOTH_CURB_A, bandBlur); ctx.fill(curbB);

  // Asphalt: one shape, a little lighter toward the horizon, with faint bands.
  const road = new Path2D();
  road.moveTo(cx[0] - hw[0], ys[0]);
  for (let k = 1; k < m; k++) road.lineTo(cx[k] - hw[k], ys[k]);
  for (let k = m - 1; k >= 0; k--) road.lineTo(cx[k] + hw[k], ys[k]);
  road.closePath();
  const rg = ctx.createLinearGradient(0, horizonY, 0, h);
  rg.addColorStop(0, mixHex(city.roadColor, city.haze, 0.35));
  rg.addColorStop(1, mixHex(city.roadColor, '#FFFFFF', 0.06));
  ctx.fillStyle = rg;
  ctx.fill(road);
  const sheen = new Path2D();
  for (let k = 0; k < m - 1; k++) if (bandOf(k)) quad(sheen, k, -1, 1);
  ctx.fillStyle = `rgba(255,255,255,${(0.035 * faint).toFixed(3)})`;
  ctx.fill(sheen);

  // Solid white edge lines and lane dashes, all as continuous quads.
  const edges = new Path2D(), dashes = new Path2D(), farLines = new Path2D(), blurred = new Path2D();
  for (let k = 0; k < m - 1; k++) {
    quad(edges, k, -0.97, -0.94); quad(edges, k, 0.94, 0.97);
    const depth = hwStrips.dz[Math.min(n - 1, Math.max(0, k - 1))];
    const phase = (engine.z + depth) / HW_DASH_PERIOD;
    const on = phase - Math.floor(phase) < HW_DASH_FRACTION;
    for (let d = 1; d < HW_LANE_COUNT; d++) {
      const a = -1 + HW_LANE_SPACING * d;
      if (depth > HW_DASH_FADE_DISTANCE) quad(farLines, k, a - 0.015, a + 0.015);
      else {
        if (on) quad(dashes, k, a - 0.02, a + 0.02);
        if (dashBlur > 0) quad(blurred, k, a - 0.02, a + 0.02);
      }
    }
  }
  ctx.fillStyle = 'rgba(255,255,255,0.85)'; ctx.fill(edges);
  ctx.fillStyle = hexA(city.roadLineColor, 0.35); ctx.fill(farLines);
  if (dashBlur > 0) { ctx.fillStyle = hexA(city.roadLineColor, 0.9 * HW_DASH_FRACTION * dashBlur); ctx.fill(blurred); }
  ctx.fillStyle = hexA(city.roadLineColor, 0.9 * (1 - dashBlur)); ctx.fill(dashes);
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
