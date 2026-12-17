// Today's goal and the play streak. Pure rules, no storage or screen: main.js keeps the state in
// localStorage. Mirrors app/.../game/DailyGoals.kt (same goals on the same day).
// Days are local calendar days counted from 1970-01-01.

/** One per day in turn. Reachable for a casual player in a few runs (most runs last 10-30 s). */
const DAILY_GOALS = [
  { kind: 'SCORE', target: 600 },
  { kind: 'SURVIVE', target: 30 },
  { kind: 'NEAR_MISS', target: 3 },
  { kind: 'FUEL', target: 3 },
  { kind: 'PLAYS', target: 3 },
];

function localEpochDay(date = new Date()) {
  return Math.round(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) / 864e5);
}

function goalForDay(day) {
  const n = DAILY_GOALS.length;
  return DAILY_GOALS[((day % n) + n) % n];
}

/** run = { score, seconds, nearMisses, fuel, playsToday } */
function goalProgress(goal, run) {
  switch (goal.kind) {
    case 'SCORE': return run.score;
    case 'SURVIVE': return run.seconds;
    case 'NEAR_MISS': return run.nearMisses;
    case 'FUEL': return run.fuel;
    default: return run.playsToday;
  }
}

const EMPTY_DAILY = { day: -1, best: 0, streakDay: -1, streak: 0, bestStreak: 0 };

/** The longest streak so far (states saved before bestStreak existed still count their current streak). */
function bestStreakOf(state) {
  return Math.max(state.bestStreak || 0, state.streak || 0);
}

/** What the screens show today. streak counts days in a row with a finished run (0 if broken). */
function dailyView(state, today) {
  const goal = goalForDay(today);
  const progress = state.day === today ? state.best : 0;
  const streak = state.streakDay === today || state.streakDay === today - 1 ? state.streak : 0;
  return { goal, progress, done: progress >= goal.target, streak };
}

/** The state after a finished run today, and whether this run is the one that met today's goal. */
function recordDailyRun(state, today, run) {
  const goal = goalForDay(today);
  const before = state.day === today ? state.best : 0;
  const best = Math.max(before, goalProgress(goal, run));
  const streak = state.streakDay === today ? state.streak : state.streakDay === today - 1 ? state.streak + 1 : 1;
  return {
    state: { day: today, best, streakDay: today, streak, bestStreak: Math.max(bestStreakOf(state), streak) },
    justDone: before < goal.target && best >= goal.target,
  };
}

// ---------- Daily challenge and board keys (DailyChallenge.kt) ----------
// Days here are UTC calendar days ("YYYYMMDD") so every player shares them and firestore.rules can
// check them; a week is keyed by its Monday.

const pad2 = (n) => String(n).padStart(2, '0');

/** The UTC day of ms as "YYYYMMDD". */
function utcDayKey(ms = Date.now()) {
  const d = new Date(ms);
  return `${d.getUTCFullYear()}${pad2(d.getUTCMonth() + 1)}${pad2(d.getUTCDate())}`;
}

/** The Monday (UTC) of the week holding ms, as "YYYYMMDD". */
function utcWeekKey(ms = Date.now()) {
  const back = (new Date(ms).getUTCDay() + 6) % 7;
  return utcDayKey(ms - back * 864e5);
}

/** 32-bit FNV-1a over the key's characters, as a signed int (same as DailyChallenge.fnv1a). */
function fnv1a(text) {
  let hash = 0x811C9DC5 | 0;
  for (let i = 0; i < text.length; i++) {
    hash ^= text.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  return hash | 0;
}

/** Today's challenge: same city, car and road seed for everyone on that UTC day. One life, no continue. */
function challengeForDay(dayKey, cityIds = CITIES.map((c) => c.id), carIds = CARS.map((c) => c.id)) {
  const hash = fnv1a(dayKey);
  return {
    dayKey,
    cityId: cityIds[(hash >>> 0) % cityIds.length],
    carId: carIds[(hash >>> 8) % carIds.length],
    seed: hash,
  };
}

// ---------- Streak rewards: car paints (StreakRewards.kt) ----------
// Playing `days` days in a row (the best streak ever counts) unlocks a recolor of every car. Purely
// cosmetic. A paint is a hue turn, then saturation and brightness (1 = unchanged).
const CAR_PAINTS = [
  { id: 'stock', days: 0, hue: 0, saturation: 1, brightness: 1 },
  { id: 'shift', days: 3, hue: 90, saturation: 1, brightness: 1 },
  { id: 'flip', days: 7, hue: 180, saturation: 1, brightness: 1 },
  { id: 'twist', days: 14, hue: 270, saturation: 1, brightness: 1 },
  { id: 'chrome', days: 30, hue: 0, saturation: 0.12, brightness: 1.12 },
];

function paintById(id) { return CAR_PAINTS.find((p) => p.id === id) || CAR_PAINTS[0]; }
function paintUnlocked(paint, bestStreak) { return bestStreak >= paint.days; }
function nextPaint(bestStreak) { return CAR_PAINTS.find((p) => !paintUnlocked(p, bestStreak)) || null; }
/** The highest paint a streak going from before to after just unlocked, or null. */
function paintJustUnlocked(before, after) {
  return [...CAR_PAINTS].reverse().find((p) => p.days > before && p.days <= after) || null;
}
/** A saved paint the player may use, else stock. */
function usablePaint(id, bestStreak) {
  const p = paintById(id);
  return paintUnlocked(p, bestStreak) ? p : CAR_PAINTS[0];
}

/** The paint as a 4x5 row-major RGBA matrix (offsets 0), same numbers as StreakRewards.colorMatrix. */
function paintMatrix(paint) {
  const r = (paint.hue * Math.PI) / 180, c = Math.cos(r), s = Math.sin(r);
  const hue = [
    [0.213 + c * 0.787 - s * 0.213, 0.715 - c * 0.715 - s * 0.715, 0.072 - c * 0.072 + s * 0.928],
    [0.213 - c * 0.213 + s * 0.143, 0.715 + c * 0.285 + s * 0.140, 0.072 - c * 0.072 - s * 0.283],
    [0.213 - c * 0.213 - s * 0.787, 0.715 - c * 0.715 + s * 0.715, 0.072 + c * 0.928 + s * 0.072],
  ];
  const v = paint.saturation;
  const sat = [
    [0.213 + 0.787 * v, 0.715 - 0.715 * v, 0.072 - 0.072 * v],
    [0.213 - 0.213 * v, 0.715 + 0.285 * v, 0.072 - 0.072 * v],
    [0.213 - 0.213 * v, 0.715 - 0.715 * v, 0.072 + 0.928 * v],
  ];
  const out = new Array(20).fill(0);
  for (let i = 0; i < 3; i++) for (let k = 0; k < 3; k++) {
    let sum = 0;
    for (let j = 0; j < 3; j++) sum += sat[i][j] * hue[j][k];
    out[i * 5 + k] = sum * paint.brightness;
  }
  out[18] = 1;
  return out;
}
