// Behind-the-car "highway" mode — the simulation half. Ported from
// app/src/main/java/.../game/highway/HighwayEngine.kt and HighwayRoad.kt; keep the numbers in
// sync by hand. Pure logic (no DOM, no clocks): time only advances through tick(dt), and the
// random source is injectable, so node --test can drive it deterministically.

const HW_LANE_COUNT = 5;
/** Width of one lane in road half-widths (the whole road is 2). */
const HW_LANE_SPACING = 2 / HW_LANE_COUNT;
/** How far ahead (world units) the road is drawn and traffic is spawned. */
const HW_DRAW_DISTANCE = 60;
/** Depth, in world units, shown at the bottom screen row. */
const HW_D0 = 1;
/** Where the player's car sits, as a fraction of the road height measured from the horizon. */
const HW_PLAYER_T = 0.80;
/** Distance ahead of the camera at which the player's car is — traffic here is a collision. */
const HW_PLAYER_DZ = HW_D0 / HW_PLAYER_T;
/**
 * How the road is projected. A pure 1/dz perspective makes a car crawl for most of its approach and
 * then cross the lower half of the screen in a few frames, and pinches the road to a point at the
 * horizon. Here the depth mapping is softened (t = A / (dz + soften), so a car moves down the screen
 * far more evenly) and the road keeps a real width at the horizon.
 */
const HW_DEPTH_SOFTEN = 4;
const HW_DEPTH_SCALE = HW_PLAYER_T * (HW_PLAYER_DZ + HW_DEPTH_SOFTEN);
/** Screen row fraction t (0 horizon .. 1 bottom edge) of something dz ahead of the camera. */
function tForDz(dz) { return HW_DEPTH_SCALE / (dz + HW_DEPTH_SOFTEN); }
/** Inverse of tForDz: the depth shown at row fraction t. */
function dzForT(t) { return HW_DEPTH_SCALE / t - HW_DEPTH_SOFTEN; }
/** Road half-width at the horizon, relative to the bottom edge (1 would be the old, parallel road). */
const HW_ROAD_FAR_WIDTH = 0.30;
/** Road half-width at the bottom edge, as a fraction of the screen width (the road nearly fills it at the car). */
const HW_ROAD_NEAR_HALF = 0.56;
/** Road half-width in pixels at row fraction t. */
function roadHalfWidth(t, screenWidth) {
  return screenWidth * HW_ROAD_NEAR_HALF * (HW_ROAD_FAR_WIDTH + (1 - HW_ROAD_FAR_WIDTH) * t);
}
/** Things this close to the draw distance fade in, so nothing pops into view. */
const HW_FADE_DISTANCE = 14;
/** 0..1 opacity of something dz ahead: fades in over the last HW_FADE_DISTANCE before the draw distance. */
function fadeForDz(dz) { return Math.min(1, Math.max(0, (HW_DRAW_DISTANCE - dz) / HW_FADE_DISTANCE)); }

// Repeating road patterns (stripes, dashes, rumble strips) pass the eye at speed / wavelength times a
// second. Around 8-30 Hz a high-contrast pattern flickers and tires the eyes (and near half the frame rate
// it strobes or even seems to run backward), so above HW_BLUR_START_HZ the pattern is blended toward its
// average color, fully by HW_BLUR_FULL_HZ: the same thing motion blur does on a real camera.
const HW_BLUR_START_HZ = 6;
const HW_BLUR_FULL_HZ = 11;
/** 0 (crisp) .. 1 (fully blended): how much a pattern of this wavelength (world units) blurs at this speed. */
function patternBlur(speed, wavelength) {
  return Math.min(1, Math.max(0, (speed / wavelength - HW_BLUR_START_HZ) / (HW_BLUR_FULL_HZ - HW_BLUR_START_HZ)));
}

/** The horizon's height as a fraction of the screen height. */
const HW_HORIZON_FRACTION = 0.25;
/** Lateral centers of the traffic lanes (road half-widths), left to right. */
const HW_LANE_CENTERS = Array.from({ length: HW_LANE_COUNT }, (_, i) => -1 + HW_LANE_SPACING * (i + 0.5));

/**
 * Road curvature at world distance z: smooth S-bends with straight stretches (the envelope
 * dips toward zero now and then). Positive bends the road to the right.
 */
function curveAt(z) {
  const a = Math.sin(z / 55);
  const b = Math.sin(z / 23 + 1.3);
  const envelope = Math.sin(z / 140) * 0.5 + 0.5;
  return (0.011 * a + 0.005 * b) * (0.25 + 0.75 * envelope);
}

/**
 * The visible road as horizontal strips from the bottom edge up to the horizon, recomputed every
 * frame into preallocated arrays. Screen row fraction t (0 at the horizon, 1 at the bottom) maps
 * to depth dz = dzForT(t); the road's half-width is roadHalfWidth(t).
 */
/**
 * Steepest sideways run of the road's center line, in pixels per pixel climbed. Near the horizon the
 * bend's projected offset grows very fast, which laid the far end of a curve almost flat and squashed it;
 * the steps are eased toward this slope instead (gentle steps are left as they are).
 */
const HW_BEND_MAX_SLOPE = 1.0;
/** How much that sideways run may change from one strip to the next (per pixel climbed), so an S-bend far
 * away turns smoothly instead of folding into a sharp V at the horizon. */
const HW_BEND_MAX_TURN = 0.2;

class RoadStrips {
  constructor(capacity = 200) {
    this.capacity = capacity;
    this.count = 0;
    this.yTop = new Float32Array(capacity);
    this.yBottom = new Float32Array(capacity);
    /** Screen x of the road's center line in this strip. The bottom strip is always dead center (the road does not
     * slide when the car changes lanes); a bend only shows further up. */
    this.centerX = new Float32Array(capacity);
    /** Screen pixels per road half-width in this strip. */
    this.halfWidth = new Float32Array(capacity);
    this.dz = new Float32Array(capacity);
    /** 0 or 1: which of the two alternating stripe shades this strip uses. */
    this.band = new Uint8Array(capacity);
    /** Where the far end would sit without the slope limit (the skyline follows this). */
    this.farCenterX = 0;
  }

  compute(cameraZ, screenWidth, horizonY, bottomY, rowHeight, stripeLength) {
    const roadHeight = bottomY - horizonY;
    const hw0 = screenWidth * 0.5;
    let n = 0;
    let prevDz = 0;
    let dxAcc = 0;
    let xOff = 0;
    let bendAtBottom = 0;
    let rawPrev = 0;
    const maxStep = HW_BEND_MAX_SLOPE * rowHeight;
    const maxTurn = HW_BEND_MAX_TURN * rowHeight;
    let stepPrev = 0;
    let y = bottomY;
    while (n < this.capacity && y - rowHeight > horizonY + 1) {
      const t = ((y - rowHeight / 2) - horizonY) / roadHeight;
      // The bend is worked out on the plain 1/t depth (so its shape is unchanged); the width and the
      // stripes use the softened depth.
      const dBend = HW_D0 / t;
      const step = dBend - prevDz;
      // Double integral of the curvature: the road's lateral drift grows with distance.
      dxAcc += curveAt(cameraZ + dBend) * step;
      xOff += dxAcc * step;
      prevDz = dBend;
      const d = dzForT(t);

      this.yBottom[n] = y;
      this.yTop[n] = y - rowHeight;
      this.halfWidth[n] = roadHalfWidth(t, screenWidth);
      const bend = xOff * hw0 * t;
      if (n === 0) bendAtBottom = bend;
      const raw = screenWidth / 2 + bend - bendAtBottom;
      if (n === 0) this.centerX[n] = raw;
      else {
        const target = maxStep * Math.tanh((raw - rawPrev) / maxStep);
        const step = n === 1 ? target : stepPrev + Math.min(maxTurn, Math.max(-maxTurn, target - stepPrev));
        this.centerX[n] = this.centerX[n - 1] + step;
        stepPrev = step;
      }
      rawPrev = raw;
      this.dz[n] = d;
      this.band[n] = Math.floor((cameraZ + d) / stripeLength) & 1;
      n++;
      y -= rowHeight;
    }
    this.count = n;
    this.farCenterX = n === 0 ? screenWidth / 2 : rawPrev;
  }

  /** Road center x at screen row y, interpolated between the two nearest strips (no stair-stepping). */
  centerXAt(y, bottomY, rowHeight) {
    const last = this.count - 1;
    if (last < 0) return 0;
    const f = (bottomY - y) / rowHeight - 0.5;
    const i0 = Math.min(last, Math.max(0, Math.floor(f)));
    const i1 = Math.min(last, i0 + 1);
    const k = Math.min(1, Math.max(0, f - i0));
    return this.centerX[i0] + (this.centerX[i1] - this.centerX[i0]) * k;
  }

  /** Index of the strip containing screen row y, clamped to the valid range. */
  indexForY(y, bottomY, rowHeight) {
    return Math.min(Math.max(0, this.count - 1), Math.max(0, Math.floor((bottomY - y) / rowHeight)));
  }
}

/**
 * How far the skyline slides against the road's bend, as a fraction of how far the road's far end
 * sits from the screen center. A skyline that follows the accumulated bend just keeps drifting in
 * one direction on a long curve; this one leans the other way while the road bends (road to the
 * right: scenery a little to the left) and settles back to center on a straight.
 */
const HW_SKYLINE_FOLLOW = 0.2;

/** Scroll, in pixels, for the skyline: positive moves it left (the road is bending right). */
function skylineScroll(strips, screenWidth) {
  return strips.count === 0 ? 0 : (strips.farCenterX - screenWidth / 2) * HW_SKYLINE_FOLLOW;
}

/**
 * Kinds of obstacle ahead. Vehicles move with traffic (wider/taller ones slower); cones and
 * barriers stand still on the road (speed 0, so they rush at you at your own speed). halfWidth is
 * in road half-widths and heightFactor (height / width) matches the sprite.
 */
const TRAFFIC_KINDS = {
  SEDAN: { name: 'SEDAN', halfWidth: 0.14, heightFactor: 0.74, minSpeed: 9, maxSpeed: 13, sprite: 'assets/rear/traffic_rear_sedan.webp', color: '#8D99AE' },
  SUV: { name: 'SUV', halfWidth: 0.15, heightFactor: 0.88, minSpeed: 8.5, maxSpeed: 12.5, sprite: 'assets/rear/traffic_rear_suv.webp', color: '#5C6478' },
  BUS: { name: 'BUS', halfWidth: 0.19, heightFactor: 1.05, minSpeed: 7, maxSpeed: 10.5, sprite: 'assets/rear/traffic_rear_bus.webp', color: '#A7AFBF' },
  TRUCK: { name: 'TRUCK', halfWidth: 0.18, heightFactor: 1.29, minSpeed: 6, maxSpeed: 9.5, sprite: 'assets/rear/traffic_rear_truck.webp', color: '#7F8CA8' },
  CONE: { name: 'CONE', halfWidth: 0.09, heightFactor: 1.35, minSpeed: 0, maxSpeed: 0, sprite: 'assets/rear/hw_cone.webp', color: '#FF7A1A' },
  BARRIER: { name: 'BARRIER', halfWidth: 0.17, heightFactor: 1.1, minSpeed: 0, maxSpeed: 0, sprite: 'assets/rear/hw_barrier.webp', color: '#FFE03A' },
};

/** Level 1 at the start, +1 every LEVEL_SECONDS. */
/**
 * Mulberry32 seeded dice for the daily challenge, the same generator as SeededRandom in DailyChallenge.kt.
 * seed is a 32-bit integer; returns () => [0, 1).
 */
function seededRandom(seed) {
  let a = seed | 0;
  return () => {
    a = (a + 0x6D2B79F5) | 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function levelAt(elapsedSeconds) { return 1 + Math.floor(elapsedSeconds / HW.LEVEL_SECONDS); }
function topSpeedForLevel(level) { return Math.min(HW.TOP_SPEED_CAP, HW.EARLY_TOP_SPEED + HW.LEVEL_SPEED_STEP * (level - 1)); }

const HW = {
  START_SPEED: 20,
  /** Top speed at level 1. Every LEVEL_SECONDS the level goes up and the top speed steps up by LEVEL_SPEED_STEP. */
  EARLY_TOP_SPEED: 27,
  LEVEL_SECONDS: 25,
  LEVEL_SPEED_STEP: 3.0,
  TOP_SPEED_CAP: 56,
  /** Reference speed for speed-scaled effects (curve push, screen effects); not a cap. */
  MAX_SPEED: 33,
  RAMP_SECONDS: 60,
  ACCELERATION: 1.4,
  /** The lane-chasing spring: ~22 rad/s, damping ratio ~0.7 — a lane takes ~0.15 s, a few percent overshoot. */
  LANE_SPRING: 480,
  LANE_DAMPING: 31,
  LATERAL_STEP: 1 / 120,
  CENTRIFUGAL: 40,
  /** Player's drawn width and its (slightly smaller) hitbox half-width, in road half-widths. */
  PLAYER_DRAW_WIDTH: 0.28,
  PLAYER_HALF_WIDTH: 0.125,
  COLLISION_DEPTH: 0.45,
  REMOVE_BEHIND: 4,
  SCORE_PER_UNIT: 2.4,
  NEAR_MISS_SCORE: 50,
  NEAR_MISS_FUEL: 3,
  /** Extra lateral distance beyond touching that still counts as a near miss. */
  NEAR_MISS_MARGIN: 0.10,
  NEAR_MISS_FLASH_SECONDS: 0.9,
  // Fuel and pickups (the drain is gentle: pickups sit in lanes you also have to dodge in).
  MAX_FUEL: 100,
  FUEL_DRAIN_PER_SECOND: 3.5,
  FUEL_REFILL_AMOUNT: 26,
  ITEM_SPAWN_CHANCE: 0.18,
  POWERUP_SPAWN_CHANCE: 0.05,
  ITEM_SCORE_BONUS: 50,
  POWERUP_SCORE_BONUS: 25,
  SHIELD_DURATION_SECONDS: 6,
  MAGNET_DURATION_SECONDS: 8,
  /** A pickup's hitbox half-width, and the seconds it keeps clear of obstacles in its lane. */
  ITEM_HALF_WIDTH: 0.10,
  ITEM_CLEARANCE_SECONDS: 0.7,
  /** World units ahead within which the magnet reels fuel cans in, and how fast (per second). */
  MAGNET_RANGE: 9,
  MAGNET_PULL_RATE: 10,
  // Spawn events: seconds between attempts, easy -> hard, over DENSITY_RAMP_SECONDS.
  DENSITY_RAMP_SECONDS: 30,
  SPAWN_EASY_INTERVAL: 0.72,
  SPAWN_HARD_INTERVAL: 0.30,
  SPAWN_RETRY_INTERVAL: 0.08,

  /** Obstacle lane choice: noise (seconds) on how long a lane has been empty, and a pull toward the player's lane. */
  LANE_SPREAD_NOISE: 2.5,
  LANE_NEAR_PLAYER_BIAS: 0.15,

  // The late game: after RAMP_SECONDS the run keeps getting harder, so a skilled player is never
  // safe forever. `late` climbs 0 -> 1 over LATE_RAMP_SECONDS (and a bit past it).
  /** When the late game starts, and how long it takes to reach full strength. */
  LATE_START_SECONDS: 30,
  LATE_RAMP_SECONDS: 80,
  /** How far past the hard end of the gap ramp (1) obstacle spacing goes at late = 1. */
  LATE_GAP_EXTRA: 0.75,
  /** Fraction cut from the spawn interval at late = 1. */
  LATE_INTERVAL_CUT: 0.7,
  /** Extra fuel drain per second at late = 1. */
  LATE_FUEL_DRAIN: 1.0,
  /** Share of obstacle spawns that become a "gate" (a row of static obstacles with one open lane) at late = 1. */
  GATE_CHANCE: 0.85,
  /** Obstacles that are cones/barriers weigh this much more at late = 1 (moving traffic weighs less). */
  LATE_STATIC_WEIGHT: 4.5,
  LATE_MOVING_WEIGHT: 0.55,
  // Minimum seconds between two obstacles passing the player in the same lane, easy -> hard.
  SEPARATION_EASY: 0.37,
  SEPARATION_HARD: 0.19,
  // Extra seconds required per lane of distance between two obstacles, easy -> hard.
  LANE_GAP_EASY: 0.3,
  /** Extra seconds required between two obstacles in the SAME lane, easy -> hard. */
  SAME_LANE_EXTRA_EASY: 0.45,
  SAME_LANE_EXTRA_HARD: 0.28,
  LANE_GAP_HARD: 0.17,
  MIN_CLOSING_SPEED: 1,
};

/** Seconds two obstacles laneDistance lanes apart must pass the player apart at the given difficulty. */
function requiredGapSeconds(laneDistance, difficulty) {
  const separation = HW.SEPARATION_EASY + (HW.SEPARATION_HARD - HW.SEPARATION_EASY) * difficulty;
  const perLane = HW.LANE_GAP_EASY + (HW.LANE_GAP_HARD - HW.LANE_GAP_EASY) * difficulty;
  // Two obstacles in the same lane need extra room too: otherwise that lane is always the easiest slot and
  // obstacles queue up in one lane while the rest of the road stays empty.
  const sameLane = laneDistance === 0 ? HW.SAME_LANE_EXTRA_EASY + (HW.SAME_LANE_EXTRA_HARD - HW.SAME_LANE_EXTRA_EASY) * difficulty : 0;
  return separation + perLane * laneDistance + sameLane;
}

function laneIndexOf(lateral) {
  let best = 0;
  for (let i = 1; i < HW_LANE_CENTERS.length; i++) {
    if (Math.abs(HW_LANE_CENTERS[i] - lateral) < Math.abs(HW_LANE_CENTERS[best] - lateral)) best = i;
  }
  return best;
}

/**
 * Simulation for the game: pure logic, one lane per press (moveLane), fuel, pickups and near misses.
 */
class HighwayEngine {
  /** onSfx(eventName), random() -> [0,1) (inject a seeded one in tests). */
  constructor(onSfx = () => {}, random = Math.random) {
    this.onSfx = onSfx;
    this.baseRandom = random;
    this.random = random;
    this.status = 'READY';
    this.paused = false;
    this.gameOverReason = null;
    this.traffic = [];
    this.items = [];
    this.nextId = 0; // not reset by start(), so ids stay unique across restarts
    this._reset();
  }

  /** -1..1: how far the car still has to travel to its lane; the renderer leans the sprite by it. */
  get steerLean() {
    return Math.min(1, Math.max(-1, (HW_LANE_CENTERS[this.laneIndex] - this.playerX) / HW_LANE_SPACING));
  }

  _reset() {
    this.traffic = [];
    this.items = []; // pickups: { id, lx, z, type: 'FUEL' | 'SHIELD' | 'MAGNET' }
    this.z = 0; // camera position along the road (world units)
    this.laneIndex = HW_LANE_CENTERS.length >> 1; // lane the player is heading for
    this.playerX = HW_LANE_CENTERS[this.laneIndex]; // lateral position in road half-widths (a spring chasing that lane)
    this.lateralVelocity = 0;
    this.speed = HW.START_SPEED;
    this.score = 0;
    this.bonusScore = 0;
    this.fuel = HW.MAX_FUEL;
    this.shieldTimeLeft = 0;
    this.magnetTimeLeft = 0;
    this.nearMissCount = 0;
    this.fuelCollected = 0;
    this.fuelWarningPlayed = false;
    this.nearMissFlash = 0; // seconds left of the "NEAR MISS" flash
    this.late = 0;
    this.level = 1;
    this.gapDifficulty = 0;
    this.laneLastSpawn = HW_LANE_CENTERS.map(() => -10);
    this.elapsedSeconds = 0;
    this.heading = 0; // accumulated road heading; the renderer scrolls the skyline by it
    this.spawnCooldown = 1;
    this.pendingRoll = -1; // the spawn roll waiting for a fair spot (-1 = none)
  }

  /** Starts a new run. With a seed the road is the same every time (the daily challenge). */
  start(seed = null) {
    this.random = seed != null ? seededRandom(seed) : this.baseRandom;
    this._reset();
    this.status = 'RUNNING';
    this.paused = false;
    this.gameOverReason = null;
  }

  pause() { if (this.status === 'RUNNING') this.paused = true; }
  resume() { this.paused = false; }

  /** Heads one lane left (-1) or right (+1); the car glides there in a fraction of a second. */
  moveLane(delta) {
    if (this.status !== 'RUNNING' || this.paused) return;
    this.laneIndex = Math.min(HW_LANE_CENTERS.length - 1, Math.max(0, this.laneIndex + delta));
  }

  tick(dtSeconds) {
    if (this.status !== 'RUNNING' || this.paused) return;
    const dt = Math.min(dtSeconds, 0.05);
    this.elapsedSeconds += dt;
    if (this.nearMissFlash > 0) this.nearMissFlash = Math.max(0, this.nearMissFlash - dt);
    this.shieldTimeLeft = Math.max(0, this.shieldTimeLeft - dt);
    this.magnetTimeLeft = Math.max(0, this.magnetTimeLeft - dt);

    // Difficulty (speed, how tight the gaps are) eases from 0 to 1 over RAMP_SECONDS; traffic density
    // ramps up much faster, over DENSITY_RAMP_SECONDS, so the road fills early.
    const rampDifficulty = Math.min(1, Math.max(0, this.elapsedSeconds / HW.RAMP_SECONDS));
    const density = Math.min(1, Math.max(0, this.elapsedSeconds / HW.DENSITY_RAMP_SECONDS));
    // After the ramp the game keeps tightening: speed, traffic, static obstacles, gates and fuel use.
    const late = Math.min(1, Math.max(0, (this.elapsedSeconds - HW.LATE_START_SECONDS) / HW.LATE_RAMP_SECONDS));
    this.late = late;
    // Gaps between obstacles keep tightening through the late game, past the "hard" end of the ramp.
    const difficulty = rampDifficulty + HW.LATE_GAP_EXTRA * late;
    this.gapDifficulty = difficulty;

    // Speed: auto-accelerates toward the current level's top speed, so each level is a felt jump.
    this.level = levelAt(this.elapsedSeconds);
    const topSpeed = topSpeedForLevel(this.level);
    this.speed = Math.min(topSpeed, this.speed + HW.ACCELERATION * dt);
    this.z += this.speed * dt;
    this.heading += curveAt(this.z) * this.speed * dt;

    // Fuel drains all the time; cans and near misses refill it.
    this.fuel = Math.max(0, this.fuel - (HW.FUEL_DRAIN_PER_SECOND + HW.LATE_FUEL_DRAIN * late) * dt);
    if (!this.fuelWarningPlayed && this.fuel <= HW.MAX_FUEL * 0.2) {
      this.fuelWarningPlayed = true;
      this.onSfx('FUEL_LOW_WARNING');
    }
    if (this.fuel <= 0) {
      this.onSfx('FUEL_EMPTY');
      this._endGame('FUEL_EMPTY');
      return;
    }

    // Chase the target lane with a damped spring (small sub-steps keep it stable), while bends in
    // the road push the car outward.
    const laneX = HW_LANE_CENTERS[this.laneIndex];
    const steps = Math.max(1, Math.ceil(dt / HW.LATERAL_STEP));
    const h = dt / steps;
    const push = curveAt(this.z + HW_PLAYER_DZ) * (this.speed / HW.MAX_SPEED) * HW.CENTRIFUGAL;
    for (let i = 0; i < steps; i++) {
      this.lateralVelocity += (HW.LANE_SPRING * (laneX - this.playerX) - HW.LANE_DAMPING * this.lateralVelocity) * h;
      this.playerX += (this.lateralVelocity - push) * h;
    }

    this.spawnCooldown -= dt;
    if (this.spawnCooldown <= 0) {
      this.spawnCooldown = this._spawnSomething(difficulty, late)
        ? (HW.SPAWN_EASY_INTERVAL + (HW.SPAWN_HARD_INTERVAL - HW.SPAWN_EASY_INTERVAL) * density) *
          (1 - HW.LATE_INTERVAL_CUT * late) * (0.7 + 0.6 * this.random())
        : HW.SPAWN_RETRY_INTERVAL;
    }

    const playerZ = this.z + HW_PLAYER_DZ;
    for (let i = this.traffic.length - 1; i >= 0; i--) {
      const car = this.traffic[i];
      car.z += car.speed * dt;
      const relative = car.z - playerZ;
      const lateral = Math.abs(car.lx - this.playerX);
      if (Math.abs(relative) < HW.COLLISION_DEPTH && lateral < HW.PLAYER_HALF_WIDTH + car.kind.halfWidth) {
        if (this.shieldTimeLeft > 0) {
          // The shield smashes through: the obstacle is gone, the run goes on.
          this.onSfx('SHIELD_HIT');
          this.traffic.splice(i, 1);
          continue;
        }
        this.onSfx('CRASH');
        this._endGame('COLLISION');
        return;
      }
      if (!car.passed && relative < -HW.COLLISION_DEPTH) {
        car.passed = true;
        if (lateral < HW.PLAYER_HALF_WIDTH + car.kind.halfWidth + HW.NEAR_MISS_MARGIN) {
          this.bonusScore += HW.NEAR_MISS_SCORE;
          this.fuel = Math.min(HW.MAX_FUEL, this.fuel + HW.NEAR_MISS_FUEL);
          this.nearMissCount++;
          this.nearMissFlash = HW.NEAR_MISS_FLASH_SECONDS;
          this.onSfx('NEAR_MISS');
        }
      }
      if (relative < -HW.REMOVE_BEHIND) this.traffic.splice(i, 1);
    }

    for (let i = this.items.length - 1; i >= 0; i--) {
      const item = this.items[i];
      const relative = item.z - playerZ;
      // The magnet draws fuel cans from any lane toward the car as they come within reach.
      if (this.magnetTimeLeft > 0 && item.type === 'FUEL' && relative > -HW.COLLISION_DEPTH && relative < HW.MAGNET_RANGE) {
        item.lx += (this.playerX - item.lx) * Math.min(1, dt * HW.MAGNET_PULL_RATE);
      }
      if (Math.abs(relative) < HW.COLLISION_DEPTH && Math.abs(item.lx - this.playerX) < HW.PLAYER_HALF_WIDTH + HW.ITEM_HALF_WIDTH) {
        this._collect(item);
        this.items.splice(i, 1);
        continue;
      }
      if (relative < -HW.REMOVE_BEHIND) this.items.splice(i, 1);
    }
    this.score = this._currentScore();
  }

  _endGame(reason) {
    this.status = 'GAME_OVER';
    this.gameOverReason = reason;
    this.score = this._currentScore();
  }

  _collect(item) {
    if (item.type === 'FUEL') {
      this.bonusScore += HW.ITEM_SCORE_BONUS;
      this.fuel = Math.min(HW.MAX_FUEL, this.fuel + HW.FUEL_REFILL_AMOUNT);
      this.fuelCollected++;
      this.onSfx('COIN');
    } else if (item.type === 'SHIELD') {
      this.bonusScore += HW.POWERUP_SCORE_BONUS;
      this.shieldTimeLeft = HW.SHIELD_DURATION_SECONDS;
      this.onSfx('POWERUP');
    } else {
      this.bonusScore += HW.POWERUP_SCORE_BONUS;
      this.magnetTimeLeft = HW.MAGNET_DURATION_SECONDS;
      this.onSfx('POWERUP');
    }
  }

  _currentScore() { return Math.floor(this.z * HW.SCORE_PER_UNIT) + this.bonusScore; }

  /** Seconds until something at thingZ moving at thingSpeed reaches the player (0 if it already has). */
  _secondsUntilPassing(thingZ, thingSpeed) {
    const gap = thingZ - (this.z + HW_PLAYER_DZ);
    if (gap <= 0) return 0;
    return gap / Math.max(HW.MIN_CLOSING_SPEED, this.speed - thingSpeed);
  }

  /**
   * Lanes in the order a new obstacle should try them: the ones that have gone longest without one first
   * (with some noise), so obstacles spread across the road instead of queuing up in one lane, and lanes
   * near the player slightly first so the player has to keep moving.
   */
  _obstacleLaneOrder() {
    const lanes = HW_LANE_CENTERS.map((_, i) => i);
    const key = (lane) => this.laneLastSpawn[lane] + this.random() * HW.LANE_SPREAD_NOISE - Math.abs(lane - this.laneIndex) * HW.LANE_NEAR_PLAYER_BIAS;
    return lanes.map((lane) => [lane, key(lane)]).sort((a, b) => a[1] - b[1]).map((p) => p[0]);
  }

  _shuffledLanes() {
    const lanes = HW_LANE_CENTERS.map((_, i) => i);
    for (let i = lanes.length - 1; i > 0; i--) { // Fisher-Yates
      const j = Math.floor(this.random() * (i + 1));
      [lanes[i], lanes[j]] = [lanes[j], lanes[i]];
    }
    return lanes;
  }

  /**
   * One spawn event: mostly obstacles, sometimes a fuel can, rarely a
   * shield or magnet. Returns whether anything was added (a fair spot may not exist right now).
   */
  _spawnSomething(difficulty, late = 0) {
    // The roll sticks until it succeeds, so a crowded road doesn't keep re-rolling toward the
    // pickups (which always fit) and skew the mix.
    if (this.pendingRoll < 0) this.pendingRoll = this.random();
    const roll = this.pendingRoll;
    let added;
    if (roll < HW.POWERUP_SPAWN_CHANCE) added = this._spawnItem(this.random() < 0.5 ? 'SHIELD' : 'MAGNET');
    else if (roll < HW.POWERUP_SPAWN_CHANCE + HW.ITEM_SPAWN_CHANCE) added = this._spawnItem('FUEL');
    else added = this.random() < HW.GATE_CHANCE * late ? this._spawnGate(difficulty, late) : this._spawnTraffic(difficulty, late);
    if (added) this.pendingRoll = -1;
    return added;
  }

  /** A pickup goes in a lane where no obstacle will pass at nearly the same moment. */
  _spawnItem(type) {
    const spawnZ = this.z + HW_DRAW_DISTANCE - 1;
    const passIn = this._secondsUntilPassing(spawnZ, 0);
    for (const lane of this._shuffledLanes()) {
      const clear =
        !this.traffic.some((o) => !o.passed && laneIndexOf(o.lx) === lane &&
          Math.abs(this._secondsUntilPassing(o.z, o.speed) - passIn) < HW.ITEM_CLEARANCE_SECONDS) &&
        !this.items.some((o) => laneIndexOf(o.lx) === lane &&
          Math.abs(this._secondsUntilPassing(o.z, 0) - passIn) < HW.ITEM_CLEARANCE_SECONDS);
      if (!clear) continue;
      this.items.push({ id: this.nextId++, lx: HW_LANE_CENTERS[lane], z: spawnZ, type });
      return true;
    }
    return false;
  }

  /** The kind of the next obstacle: sedans and SUVs early; more cones and barriers (which stand still) later. */
  _pickKind(late) {
    const moving = 1 - (1 - HW.LATE_MOVING_WEIGHT) * late;
    const still = 1 + (HW.LATE_STATIC_WEIGHT - 1) * late;
    const weights = [
      [TRAFFIC_KINDS.SEDAN, 6 * moving], [TRAFFIC_KINDS.SUV, 5 * moving], [TRAFFIC_KINDS.BUS, 2 * moving],
      [TRAFFIC_KINDS.TRUCK, 2 * moving], [TRAFFIC_KINDS.CONE, 3 * still], [TRAFFIC_KINDS.BARRIER, 2 * still],
    ];
    let roll = this.random() * weights.reduce((sum, w) => sum + w[1], 0);
    for (const [kind, weight] of weights) {
      roll -= weight;
      if (roll < 0) return kind;
    }
    return TRAFFIC_KINDS.BARRIER;
  }

  /**
   * A gate: a row of cones/barriers across all lanes but one, all arriving together. The open lane is
   * near the player (within two lanes) so it can always be reached in time, and it is kept free of other
   * obstacles around that moment. The row gets wider (fewer open lanes) as `late` grows. Returns whether
   * a gate was added.
   */
  _spawnGate(difficulty, late) {
    const lanes = HW_LANE_CENTERS.length;
    const blocked = Math.min(lanes - 1, 2 + Math.floor(late * 2.99));
    const open = Math.min(lanes - 1, Math.max(0, this.laneIndex + Math.floor(this.random() * 5) - 2));
    const spawnZ = this.z + HW_DRAW_DISTANCE - 1;
    const passIn = this._secondsUntilPassing(spawnZ, 0);
    const openClear = !this.traffic.some((other) =>
      !other.passed && laneIndexOf(other.lx) === open &&
      Math.abs(this._secondsUntilPassing(other.z, other.speed) - passIn) < HW.SEPARATION_EASY + 0.4);
    if (!openClear) return false;
    // The blocked lanes: the ones nearest the open lane first, so the gate reads as one wall with a gap.
    const order = HW_LANE_CENTERS.map((_, i) => i).filter((i) => i !== open)
      .sort((a, b) => Math.abs(a - open) - Math.abs(b - open) || this.random() - 0.5).slice(0, blocked);
    for (const lane of order) {
      const fair = !this.traffic.some((other) =>
        !other.passed &&
        Math.abs(this._secondsUntilPassing(other.z, other.speed) - passIn) < requiredGapSeconds(Math.abs(lane - laneIndexOf(other.lx)), difficulty));
      if (!fair) return false;
    }
    order.forEach((lane, i) => {
      const kind = (i + lane) % 2 === 0 ? TRAFFIC_KINDS.BARRIER : TRAFFIC_KINDS.CONE;
      this.traffic.push({ id: this.nextId++, lx: HW_LANE_CENTERS[lane], z: spawnZ, speed: 0, kind, passed: false });
    });
    return true;
  }

  /**
   * Adds one obstacle, or none if no lane can take it fairly. Changing lanes takes time, so two
   * obstacles in different lanes must pass the player far enough apart for the move between them
   * (scaled with the lane distance) — otherwise random spawns create walls nobody can dodge. The
   * required gaps tighten as difficulty rises. Returns whether an obstacle was added.
   */
  _spawnTraffic(difficulty, late = 0) {
    const kind = this._pickKind(late);
    const carSpeed = kind.minSpeed + (kind.maxSpeed - kind.minSpeed) * this.random();
    const spawnZ = this.z + HW_DRAW_DISTANCE - 1;
    const passIn = this._secondsUntilPassing(spawnZ, carSpeed);

    for (const lane of this._obstacleLaneOrder()) {
      const fair = !this.traffic.some((other) =>
        !other.passed &&
        Math.abs(this._secondsUntilPassing(other.z, other.speed) - passIn) < requiredGapSeconds(Math.abs(lane - laneIndexOf(other.lx)), difficulty));
      if (!fair) continue;
      this.laneLastSpawn[lane] = this.elapsedSeconds;
      this.traffic.push({ id: this.nextId++, lx: HW_LANE_CENTERS[lane], z: spawnZ, speed: carSpeed, kind, passed: false });
      return true;
    }
    return false;
  }
}
