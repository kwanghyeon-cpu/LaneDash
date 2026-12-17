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

const EMPTY_DAILY = { day: -1, best: 0, streakDay: -1, streak: 0 };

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
    state: { day: today, best, streakDay: today, streak },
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
