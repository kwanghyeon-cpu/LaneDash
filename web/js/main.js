// App shell: screen navigation, asset preloading, select-screen previews, and the game loop.

// ---------- APP FRAME SIZING ----------
// The whole app (every screen, not just gameplay) lives inside a fixed-aspect portrait "device"
// frame instead of stretching edge-to-edge across the browser window — see #app-frame in
// style.css. It fills as much of the browser window as it can while keeping FRAME_ASPECT,
// letterboxing rather than stretching when the window's own ratio differs.
const appFrame = document.getElementById('app-frame');

const FRAME_ASPECT = 9 / 16;

function resizeAppFrame() {
  const availW = window.innerWidth;
  const availH = window.innerHeight;
  let w = availW;
  let h = w / FRAME_ASPECT;
  if (h > availH) {
    h = availH;
    w = h * FRAME_ASPECT;
  }
  w = Math.round(w);
  h = Math.round(h);
  appFrame.style.width = w + 'px';
  appFrame.style.height = h + 'px';
  const canvas = document.getElementById('game-canvas');
  canvas.width = w;
  canvas.height = h;
}
window.addEventListener('resize', resizeAppFrame);
resizeAppFrame();

const HIGH_SCORE_KEY = 'lane_dash_highway_high_score';

// The last city and car are remembered, so after the first run PLAY goes straight to the road
// (same as GameSessionViewModel.kt).
const CITY_KEY = 'lane_dash_city';
const CAR_KEY = 'lane_dash_car';

const state = {
  selectedCityId: cityById(localStorage.getItem(CITY_KEY)).id,
  selectedCarId: carById(localStorage.getItem(CAR_KEY)).id,
  hasSavedRide: localStorage.getItem(CITY_KEY) !== null && localStorage.getItem(CAR_KEY) !== null,
  highScore: Number(localStorage.getItem(HIGH_SCORE_KEY) || 0),
};

// Bump this whenever an asset file is replaced in place (same filename, new pixels) — the
// dev server sends no cache-control headers, so browsers otherwise keep serving stale
// bytes for a path they've already fetched, same issue as the JS/CSS ?v= busters.
const ASSET_VERSION = 4;

const images = {};
function preloadImage(path) {
  if (images[path]) return images[path];
  const img = new Image();
  img.src = path + '?v=' + ASSET_VERSION;
  images[path] = img;
  return img;
}
[
  ...CITIES.map(c => c.sprite),
  ...CARS.map(c => c.rearSprite),
  ...Object.values(TRAFFIC_KINDS).map(k => k.sprite),
].forEach(preloadImage);

const audio = new AudioManager();

// ---------- VIBRATION ----------
// Short buzzes on crashes / pickups where the browser supports it (mostly Android Chrome);
// mirrors HapticsManager.kt. Silently does nothing elsewhere.
const VIBRATION_KEY = 'lane_dash_vibration';
let vibrationEnabled = localStorage.getItem(VIBRATION_KEY) !== 'off';
const VIBRATION_MS = { CRASH: 220, FUEL_EMPTY: 120, NEAR_MISS: 25, COIN: 25, POWERUP: 25, SHIELD_HIT: 25 };

function vibrateFor(event) {
  const ms = VIBRATION_MS[event];
  if (!vibrationEnabled || !ms || !navigator.vibrate) return;
  navigator.vibrate(ms);
}

// Share links — keep in sync with GameUi.kt.
const WEB_PLAY_URL = 'https://khcompany.app/LaneDash/web/';
const STORE_URL = 'https://play.google.com/store/apps/details?id=com.khcompany.lanedash';

// Completed runs today (resets at local midnight), shown on the game-over card.
const PLAYS_DAY_KEY = 'lane_dash_plays_day';
const PLAYS_TODAY_KEY = 'lane_dash_plays_today';

function todayKey() {
  const d = new Date();
  return `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}${String(d.getDate()).padStart(2, '0')}`;
}

// Today's goal and the play streak (rules in daily.js, same as DailyGoals.kt).
const DAILY_KEY = 'lane_dash_daily';

function loadDailyState() {
  try {
    return { ...EMPTY_DAILY, ...JSON.parse(localStorage.getItem(DAILY_KEY) || '{}') };
  } catch (e) {
    return { ...EMPTY_DAILY };
  }
}
let dailyState = loadDailyState();

// ---------- STREAK PAINTS (CAR_PAINTS in daily.js, StreakRewards.kt) ----------
const PAINT_KEY = 'lane_dash_paint';
let selectedPaint = usablePaint(localStorage.getItem(PAINT_KEY), bestStreakOf(dailyState));

// Recolored car sprites, made once per sprite and paint: the pixels go through the paint's color
// matrix, then back into an <img> so every drawing path (road, car cards, share card) takes it as is.
const paintedImages = {};
function paintedSprite(path, paint) {
  if (paint.id === 'stock') return path;
  const key = `${path}#${paint.id}`;
  if (paintedImages[key]) return key;
  const base = preloadImage(path);
  const out = new Image();
  paintedImages[key] = out;
  images[key] = out;
  const make = () => {
    try {
      const c = document.createElement('canvas');
      c.width = base.naturalWidth;
      c.height = base.naturalHeight;
      const g = c.getContext('2d');
      g.drawImage(base, 0, 0);
      const data = g.getImageData(0, 0, c.width, c.height);
      const px = data.data;
      const m = paintMatrix(paint);
      for (let i = 0; i < px.length; i += 4) {
        const r = px[i], gg = px[i + 1], b = px[i + 2];
        px[i] = m[0] * r + m[1] * gg + m[2] * b;
        px[i + 1] = m[5] * r + m[6] * gg + m[7] * b;
        px[i + 2] = m[10] * r + m[11] * gg + m[12] * b;
      }
      g.putImageData(data, 0, 0);
      out.src = c.toDataURL('image/png');
    } catch (e) {
      console.warn('paint failed', e);
      out.src = base.src;
    }
  };
  if (base.complete && base.naturalWidth) make(); else base.addEventListener('load', make, { once: true });
  return key;
}

/** A car as drawn: its rear sprite swapped for the painted one. */
function paintedCar(car) {
  return { ...car, rearSprite: paintedSprite(car.rearSprite, selectedPaint) };
}

/** Fills a goal line: "Today's goal: score 600 in one run  320/600", or "Today's goal complete!". */
function renderGoalLine(el, view, justDone) {
  const icon = document.createElement('span');
  icon.dataset.icon = view.done ? 'checkCircle' : 'flag';
  const text = document.createElement('span');
  text.textContent = view.done
    ? t('goal_done')
    : `${t('daily_goal', t('goal_' + view.goal.kind.toLowerCase(), view.goal.target))}  ${Math.min(view.progress, view.goal.target)}/${view.goal.target}`;
  el.replaceChildren(icon, text);
  hydrateIcons(el);
  el.classList.toggle('just-done', !!justDone);
}

function refreshHomeDaily() {
  const view = dailyView(dailyState, localEpochDay());
  renderGoalLine(document.getElementById('home-goal'), view, false);
  const streakEl = document.getElementById('home-streak');
  if (view.streak >= 2) {
    streakEl.innerHTML = '<span data-icon="flame"></span>';
    streakEl.append(t('streak_days', view.streak));
    hydrateIcons(streakEl);
  } else {
    streakEl.replaceChildren();
  }
  // The next streak reward (a car paint), counted on today's streak.
  const nextEl = document.getElementById('home-next-paint');
  const next = nextPaint(bestStreakOf(dailyState));
  const left = next ? next.days - view.streak : 0;
  if (left > 0) {
    nextEl.innerHTML = '<span data-icon="palette"></span>';
    nextEl.append(t('streak_next_paint', left));
    hydrateIcons(nextEl);
  } else {
    nextEl.replaceChildren();
  }
}

/** Call at every game over, after the run is counted for today. */
function recordDailyGoal(playsToday) {
  const today = localEpochDay();
  const streakBefore = bestStreakOf(dailyState);
  const r = recordDailyRun(dailyState, today, {
    score: engine.score,
    seconds: Math.floor(engine.elapsedSeconds),
    nearMisses: engine.nearMissCount,
    fuel: engine.fuelCollected,
    playsToday,
  });
  dailyState = r.state;
  localStorage.setItem(DAILY_KEY, JSON.stringify(dailyState));
  renderGoalLine(document.getElementById('gameover-goal'), dailyView(dailyState, today), r.justDone);
  const unlocked = paintJustUnlocked(streakBefore, bestStreakOf(dailyState));
  const paintLine = document.getElementById('gameover-paint');
  if (unlocked) {
    paintLine.innerHTML = '<span data-icon="palette"></span>';
    paintLine.append(t('paint_unlocked', t('paint_' + unlocked.id)));
    hydrateIcons(paintLine);
  } else {
    paintLine.replaceChildren();
  }
}

function recordPlayAndGetToday() {
  const today = todayKey();
  const count = (localStorage.getItem(PLAYS_DAY_KEY) === today ? Number(localStorage.getItem(PLAYS_TODAY_KEY) || 0) : 0) + 1;
  localStorage.setItem(PLAYS_DAY_KEY, today);
  localStorage.setItem(PLAYS_TODAY_KEY, String(count));
  return count;
}

function showScreen(id) {
  document.querySelectorAll('.screen').forEach(el => el.classList.remove('active'));
  document.getElementById(id).classList.add('active');
}

// ---------- DAILY CHALLENGE AND PER-BOARD BESTS ----------
// The daily challenge being played (challengeForDay in daily.js), or null for a normal run. A challenge
// run uses its own city, car and road seed, and its score goes only to the challenge board (not BEST).
let activeChallenge = null;

// The player's best on each board this week / today / in today's challenge ({ "WEEKLY:20261214": 1234 }),
// kept to show "my rank" on the leaderboard (GameSessionViewModel.myBest). All time = BEST.
const BOARD_BEST_KEY = 'lane_dash_board_best';

function loadBoardBests() {
  try {
    return JSON.parse(localStorage.getItem(BOARD_BEST_KEY) || '{}') || {};
  } catch (e) {
    return {};
  }
}

function myBest(board) {
  return board.kind === 'ALL_TIME' ? state.highScore : Number(loadBoardBests()[boardId(board)] || 0);
}

function runCity() { return cityById(activeChallenge ? activeChallenge.cityId : state.selectedCityId); }
function runCar() { return paintedCar(carById(activeChallenge ? activeChallenge.carId : state.selectedCarId)); }
/** BEST in the HUD: today's challenge best during a challenge, else the all-time best. */
function runBest() { return activeChallenge ? myBest(boardChallenge(activeChallenge.dayKey)) : state.highScore; }

/** The boards the run that just ended counts on (set at game over). */
let lastRunBoards = [];

function reportScore(score) {
  lastRunBoards = boardsForRun(activeChallenge);
  if (!activeChallenge && score > state.highScore) {
    state.highScore = score;
    localStorage.setItem(HIGH_SCORE_KEY, String(score));
  }
  const bests = loadBoardBests();
  for (const board of lastRunBoards) {
    if (board.kind === 'ALL_TIME') continue;
    const id = boardId(board);
    if (score > Number(bests[id] || 0)) {
      // Only the current week / day / challenge matters: drop the old ones of the same kind.
      for (const k of Object.keys(bests)) if (k.startsWith(board.kind + ':') && k !== id) delete bests[k];
      bests[id] = score;
    }
  }
  localStorage.setItem(BOARD_BEST_KEY, JSON.stringify(bests));
}

// ---------- SOUND SETTINGS ----------
const settingsPanel = document.getElementById('settings-panel');
const bgmVolumeInput = document.getElementById('bgm-volume');
const sfxVolumeInput = document.getElementById('sfx-volume');
const bgmVolumeValue = document.getElementById('bgm-volume-value');
const sfxVolumeValue = document.getElementById('sfx-volume-value');

const vibrationToggle = document.getElementById('vibration-toggle');

function syncSettingsUI() {
  bgmVolumeInput.value = Math.round(audio.bgmVolume * 100);
  sfxVolumeInput.value = Math.round(audio.sfxVolume * 100);
  bgmVolumeValue.textContent = bgmVolumeInput.value;
  sfxVolumeValue.textContent = sfxVolumeInput.value;
  vibrationToggle.checked = vibrationEnabled;
}

vibrationToggle.addEventListener('change', () => {
  vibrationEnabled = vibrationToggle.checked;
  localStorage.setItem(VIBRATION_KEY, vibrationEnabled ? 'on' : 'off');
  if (vibrationEnabled && navigator.vibrate) navigator.vibrate(30);
});

document.getElementById('btn-settings').addEventListener('click', () => {
  audio.unlock();
  syncSettingsUI();
  settingsPanel.classList.remove('hidden');
});
document.getElementById('btn-settings-close').addEventListener('click', () => {
  settingsPanel.classList.add('hidden');
});

bgmVolumeInput.addEventListener('input', () => {
  audio.setBgmVolume(Number(bgmVolumeInput.value) / 100);
  bgmVolumeValue.textContent = bgmVolumeInput.value;
});
sfxVolumeInput.addEventListener('input', () => {
  audio.setSfxVolume(Number(sfxVolumeInput.value) / 100);
  sfxVolumeValue.textContent = sfxVolumeInput.value;
  audio.play('LANE_CHANGE'); // immediate preview so the change is audible
});

// ---------- HOME ----------
function refreshHomeBest() {
  document.getElementById('home-best').textContent = state.highScore > 0 ? `BEST  ${state.highScore}` : '';
  document.getElementById('btn-change-ride').classList.toggle('hidden', !state.hasSavedRide);
  refreshHomeDaily();
  refreshHomeChallenge();
}

/** The daily-challenge button: today's city and car, and the best so far today. */
function refreshHomeChallenge() {
  const challenge = challengeForDay(utcDayKey());
  document.getElementById('home-challenge-text').textContent =
    t('challenge_button', t('city_' + challenge.cityId), t('car_' + challenge.carId));
  const best = myBest(boardChallenge(challenge.dayKey));
  document.getElementById('home-challenge-sub').textContent = best > 0 ? t('challenge_best', best) : t('challenge_hint');
}

// First time: pick a city and car. After that PLAY drives off with the saved ones.
document.getElementById('btn-play').addEventListener('click', () => {
  audio.unlock();
  activeChallenge = null;
  if (state.hasSavedRide) startGame(); else showScreen('screen-city');
});
document.getElementById('btn-challenge').addEventListener('click', () => {
  audio.unlock();
  startGame(challengeForDay(utcDayKey()));
});
document.getElementById('btn-change-ride').addEventListener('click', () => {
  audio.unlock();
  buildCityGrid();
  buildCarGrid();
  showScreen('screen-city');
});

// ---------- CITY / CAR SELECT ----------
// The pick cards are a radio group for keyboards and screen readers: Tab reaches the chosen card,
// arrows move the choice, Enter / Space picks the focused card.
function makeRadio(card, checked) {
  card.setAttribute('role', 'radio');
  card.setAttribute('aria-checked', String(checked));
  card.tabIndex = checked ? 0 : -1;
  card.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault();
      card.click();
      return;
    }
    const step = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[e.key];
    if (!step) return;
    e.preventDefault();
    const cards = [...card.parentElement.children];
    const next = cards[(cards.indexOf(card) + step + cards.length) % cards.length];
    next.click();
  });
}

function focusSelected(gridId) {
  const el = document.querySelector('#' + gridId + ' [aria-checked="true"]');
  if (el) el.focus();
}

function buildCityGrid() {
  const grid = document.getElementById('city-grid');
  grid.innerHTML = '';
  for (const city of CITIES) {
    const card = document.createElement('div');
    card.className = 'pick-card' + (city.id === state.selectedCityId ? ' selected' : '');
    makeRadio(card, city.id === state.selectedCityId);
    card.innerHTML = `
      <div class="thumb"><canvas width="300" height="231"></canvas></div>
      <p class="name">${t('city_' + city.id)}</p>
      ${LANG === 'ko' ? `<p class="name-en">${city.nameEn}</p>` : ''}
    `;
    card.addEventListener('click', () => {
      state.selectedCityId = city.id;
      buildCityGrid();
      focusSelected('city-grid');
    });
    grid.appendChild(card);

    const canvas = card.querySelector('canvas');
    const draw = () => {
      const ctx = canvas.getContext('2d');
      const w = canvas.width, h = canvas.height;
      const horizonY = h * 0.82;
      ctx.clearRect(0, 0, w, h);
      const drew = drawCitySkylineSprite(ctx, images[city.sprite], w, horizonY, 0, 1);
      if (!drew) {
        const grad = ctx.createLinearGradient(0, 0, 0, horizonY);
        grad.addColorStop(0, city.skyTop);
        grad.addColorStop(1, city.skyBottom);
        ctx.fillStyle = grad;
        ctx.fillRect(0, 0, w, horizonY);
      }
      ctx.fillStyle = city.roadColor;
      ctx.fillRect(0, horizonY, w, h - horizonY);
    };
    draw();
    images[city.sprite].addEventListener('load', draw, { once: true });
  }
}

document.getElementById('btn-city-next').addEventListener('click', () => {
  showScreen('screen-car');
});

// ---------- CAR SELECT ----------
function buildCarGrid() {
  const grid = document.getElementById('car-grid');
  grid.innerHTML = '';
  for (const car of CARS) {
    const card = document.createElement('div');
    card.className = 'pick-card' + (car.id === state.selectedCarId ? ' selected' : '');
    makeRadio(card, car.id === state.selectedCarId);
    card.innerHTML = `
      <div class="thumb"><canvas width="300" height="231"></canvas></div>
      <p class="name">${t('car_' + car.id)}</p>
      ${LANG === 'ko' ? `<p class="name-en">${car.nameEn}</p>` : ''}
    `;
    card.addEventListener('click', () => {
      state.selectedCarId = car.id;
      buildCarGrid();
      focusSelected('car-grid');
    });
    grid.appendChild(card);

    const canvas = card.querySelector('canvas');
    const sprite = paintedCar(car).rearSprite;
    const draw = () => {
      const ctx = canvas.getContext('2d');
      const w = canvas.width, h = canvas.height;
      ctx.clearRect(0, 0, w, h);
      // The rear view, bottom-anchored, scaled to fit the card.
      drawFittedSprite(ctx, images[sprite], w / 2, h * 0.46, w * 0.8, h * 0.92);
    };
    draw();
    images[sprite].addEventListener('load', draw, { once: true });
  }
  buildPaintRow();
}

/** Paint chips under the cars: earned ones can be picked, locked ones say how many days they need. */
function buildPaintRow() {
  const row = document.getElementById('paint-row');
  row.replaceChildren();
  const best = bestStreakOf(dailyState);
  for (const paint of CAR_PAINTS) {
    const unlocked = paintUnlocked(paint, best);
    const chip = document.createElement('button');
    chip.type = 'button';
    chip.className = 'paint-chip';
    chip.setAttribute('role', 'radio');
    chip.setAttribute('aria-checked', String(paint.id === selectedPaint.id));
    chip.disabled = !unlocked;
    const name = document.createElement('span');
    if (!unlocked) name.innerHTML = '<span data-icon="lock"></span> ';
    name.append(t('paint_' + paint.id));
    chip.appendChild(name);
    if (!unlocked) {
      const days = document.createElement('span');
      days.className = 'paint-days';
      days.textContent = t('paint_locked', paint.days);
      chip.appendChild(days);
    }
    chip.addEventListener('click', () => {
      selectedPaint = paint;
      localStorage.setItem(PAINT_KEY, paint.id);
      buildCarGrid();
    });
    row.appendChild(chip);
  }
  hydrateIcons(row);
}

document.getElementById('btn-car-start').addEventListener('click', () => {
  localStorage.setItem(CITY_KEY, state.selectedCityId);
  localStorage.setItem(CAR_KEY, state.selectedCarId);
  state.hasSavedRide = true;
  activeChallenge = null;
  startGame();
});

// ---------- GAME ----------
const canvas = document.getElementById('game-canvas');
const ctx = canvas.getContext('2d');
let engine = null;
let lastFrameTime = 0;
let rafId = null;
let lastNearMissCount = 0;
let shownLevel = 1;

/** Starts a run: a normal one with the saved city and car, or the given daily challenge. */
function startGame(challenge = null) {
  activeChallenge = challenge;
  document.querySelector('.controls-hint').style.opacity = '';
  showScreen('screen-game');
  document.getElementById('gameover-overlay').classList.add('hidden');
  document.getElementById('pause-overlay').classList.add('hidden');

  engine = new HighwayEngine((event) => {
    audio.play(event);
    vibrateFor(event);
  });
  engine.start(activeChallenge ? activeChallenge.seed : null);
  lastNearMissCount = 0;
  shownLevel = 1;
  audio.startBgm();

  lastFrameTime = performance.now();
  if (rafId) cancelAnimationFrame(rafId);
  rafId = requestAnimationFrame(loop);
}

function loop(now) {
  const dt = Math.min(0.05, (now - lastFrameTime) / 1000);
  lastFrameTime = now;

  if (engine.status === 'RUNNING') {
    engine.tick(dt);
    if (!engine.paused) updateFxQuality(dt, engine.elapsedSeconds);
  }

  drawHighwayFrame(ctx, canvas.width, canvas.height, engine, runCity(), runCar(), images);
  updateHud();

  if (engine.status === 'GAME_OVER') {
    showGameOver();
    return; // stop the loop; overlay buttons restart it
  }
  rafId = requestAnimationFrame(loop);
}

function setPowerupChip(id, timeLeft, label) {
  const el = document.getElementById(id);
  el.classList.toggle('hidden', timeLeft <= 0);
  if (timeLeft > 0) el.querySelector('.hud-powerup-text').textContent = label(Math.ceil(timeLeft));
}

function showToast(text) {
  const el = document.getElementById('hud-toast');
  el.textContent = text;
  el.classList.remove('show');
  void el.offsetWidth; // restart the CSS animation if it's already mid-flight
  el.classList.add('show');
}

function updateHud() {
  document.getElementById('hud-speed-text').textContent = `${Math.round(engine.speed * 7)} KM/H`;
  document.querySelector('.controls-hint').style.opacity = engine.elapsedSeconds < 4 ? '1' : '0';
  setPowerupChip('hud-shield', engine.shieldTimeLeft, (s) => t('hud_shield', s));
  setPowerupChip('hud-magnet', engine.magnetTimeLeft, (s) => t('hud_magnet', s));
  const fuelPct = Math.max(0, Math.min(100, engine.fuel));
  const fuelBar = document.getElementById('fuel-bar');
  fuelBar.style.width = fuelPct + '%';
  fuelBar.style.background = fuelPct > 50 ? '#4CAF50' : fuelPct > 20 ? '#FFC93C' : '#E63946';
  if (engine.nearMissCount > lastNearMissCount) showToast(`NEAR MISS!  +${HW.NEAR_MISS_SCORE}`);
  lastNearMissCount = engine.nearMissCount;
  if (engine.level > shownLevel) {
    shownLevel = engine.level;
    if (shownLevel > 1) showToast(t('hud_level_up', shownLevel));
  }
  document.getElementById('btn-pause').classList.toggle('hidden', engine.status !== 'RUNNING' || engine.paused);
  document.getElementById('pause-overlay').classList.toggle('hidden', !(engine.status === 'RUNNING' && engine.paused));
  document.getElementById('hud-score').textContent = `SCORE ${engine.score}`;
  document.getElementById('hud-best').textContent = `BEST ${runBest()}`;
}

// Score from the run that just ended, plus what (if anything) got submitted for it — lets
// the leaderboard screen highlight the player's own new row. Mirrors lastRunScore /
// justSubmittedName in GameSessionViewModel.kt.
let lastRunScore = 0;
let justSubmittedName = null;

function showGameOver() {
  lastRunScore = engine.score;
  justSubmittedName = null;
  const bestBefore = runBest();
  reportScore(engine.score);
  document.getElementById('gameover-mode').classList.toggle('hidden', !activeChallenge);
  document.getElementById('gameover-reason').textContent =
    t(engine.gameOverReason === 'FUEL_EMPTY' ? 'gameover_fuel_empty' : 'gameover_crash');
  document.getElementById('gameover-score').textContent = `SCORE ${engine.score}`;
  document.getElementById('gameover-best').textContent =
    engine.score >= bestBefore ? 'NEW BEST!' : `BEST ${bestBefore}`;
  document.getElementById('gameover-stats').textContent =
    t('gameover_stats', Math.floor(engine.elapsedSeconds), engine.nearMissCount, engine.fuelCollected);
  const playsToday = recordPlayAndGetToday();
  document.getElementById('gameover-plays').textContent = t('gameover_plays_today', playsToday);
  recordDailyGoal(playsToday);
  document.getElementById('gameover-top').textContent = '';
  document.getElementById('submit-error').textContent = '';

  const qualifyBlock = document.getElementById('gameover-qualify');
  qualifyBlock.classList.add('hidden');
  document.getElementById('score-name-input').value = '';
  const submitBtn = document.getElementById('btn-submit-score');
  submitBtn.disabled = false;
  submitBtn.textContent = t('rank_submit');

  document.getElementById('gameover-overlay').classList.remove('hidden');
  document.getElementById('btn-retry').focus();
  loadRelatedApps().then((apps) => renderRelatedLine(document.getElementById('gameover-related'), apps));

  checkTopTen(engine.score);
}

// Same rule as qualifiesForTop in leaderboard.js, but keeping the list lets us also say
// how far a non-qualifying run was from the TOP 10 cutoff. Offline, says so with a retry
// instead of quietly hiding the name field (HighwayRankSection in HighwayScreen.kt).
// Every board the run counts on (all time, this week, today — or the challenge): the name field shows
// when it makes the TOP 10 of any of them, and the score goes to those.
let qualifyingBoards = [];

function boardLabel(board) {
  return t('board_' + board.kind.toLowerCase());
}

function checkTopTen(score) {
  const qualifyBlock = document.getElementById('gameover-qualify');
  const topLine = document.getElementById('gameover-top');
  topLine.textContent = '';
  qualifyingBoards = [];
  const boards = lastRunBoards;
  // A board that can't be read is left out; only when none can be read does it say "not connected".
  Promise.allSettled(boards.map((board) => fetchTopScores(board).then((top) => ({ board, top }))))
    .then(results => {
      const tops = results.filter((r) => r.status === 'fulfilled').map((r) => r.value);
      results.filter((r) => r.status === 'rejected').forEach((r) => console.warn('a board could not be read', r.reason));
      if (!tops.length) throw results[0].reason;
      return tops;
    })
    .then(tops => {
      if (score !== lastRunScore) return; // a retry/new run started while this was in flight
      qualifyingBoards = tops.filter(({ top }) => qualifiesForTop(top, score)).map(({ board }) => board);
      if (qualifyingBoards.length) {
        document.getElementById('qualify-boards').textContent = qualifyingBoards.map(boardLabel).join(' · ');
        qualifyBlock.classList.remove('hidden');
        audio.play('NEW_BEST');
      } else {
        const missing = tops.map(({ top }) => pointsToTop(top, score)).filter((n) => n != null);
        if (missing.length) topLine.textContent = t('rank_points_to_top10', Math.min(...missing));
      }
    })
    .catch(e => {
      console.error('fetchTopScores failed', e);
      if (score !== lastRunScore || score <= 0) return;
      const retry = document.createElement('button');
      retry.type = 'button';
      retry.className = 'link-btn';
      retry.textContent = t('rank_offline_retry');
      retry.addEventListener('click', () => checkTopTen(score));
      topLine.appendChild(retry);
    });
}

/** Plain reason for a failed network call; the raw error only goes to the console. */
function networkErrorText(e) {
  const code = e && e.code;
  if (code === 'timeout' || code === 'deadline-exceeded') return t('error_timeout');
  if (!navigator.onLine || code === 'unavailable') return t('error_offline');
  return t('error_server');
}

function withTimeout(promise, ms) {
  return new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(Object.assign(new Error('timeout'), { code: 'timeout' })), ms);
    promise.then(v => { clearTimeout(timer); resolve(v); }, e => { clearTimeout(timer); reject(e); });
  });
}

// Offline, Firestore queues the write and sends it later: a retry of the same name and score
// waits for that send instead of adding a second row (pendingSubmit in GameSessionViewModel.kt).
let pendingSubmit = null;

// Shares a score card image (share-card.js) with the text where the browser can share files.
document.getElementById('btn-share').addEventListener('click', async () => {
  const best = Math.max(runBest(), lastRunScore);
  const city = runCity();
  const car = runCar();
  const cityName = t('city_' + city.id);
  const text = activeChallenge
    ? t('share_text_challenge', lastRunScore, cityName, WEB_PLAY_URL, STORE_URL)
    : t('share_text', cityName, lastRunScore, best, WEB_PLAY_URL, STORE_URL);
  const btn = document.getElementById('btn-share');
  const label = btn.querySelector('.btn-label');
  btn.disabled = true;
  try {
    const result = await shareScoreCard({
      score: lastRunScore,
      cityName,
      carName: t('car_' + car.id),
      challenge: !!activeChallenge,
      carSrc: images[car.rearSprite] ? images[car.rearSprite].src : car.rearSprite,
      sceneSrc: 'assets/ui/home_portrait.webp?v=3',
    }, text);
    if (result === 'copied') {
      label.textContent = t('share_copied');
      setTimeout(() => { label.textContent = t('share'); }, 1500);
    }
  } catch (e) {
    console.error('share failed', e);
  } finally {
    btn.disabled = false;
  }
});

document.getElementById('btn-submit-score').addEventListener('click', () => {
  const submitBtn = document.getElementById('btn-submit-score');
  const name = document.getElementById('score-name-input').value;
  const score = lastRunScore;
  const errorLine = document.getElementById('submit-error');
  submitBtn.disabled = true;
  submitBtn.textContent = t('rank_submitting');
  errorLine.textContent = '';
  if (!pendingSubmit || pendingSubmit.name !== name || pendingSubmit.score !== score) {
    const entry = { name, score, done: false };
    entry.promise = submitScore(name, score, qualifyingBoards).finally(() => { entry.done = true; });
    entry.promise.catch(() => {});
    pendingSubmit = entry;
  }
  const attempt = pendingSubmit;
  withTimeout(attempt.promise, 10000)
    .then(cleanName => {
      pendingSubmit = null;
      justSubmittedName = cleanName;
      document.getElementById('gameover-overlay').classList.add('hidden');
      showLeaderboardScreen(justSubmittedName, score, (qualifyingBoards[0] || lastRunBoards[0] || BOARD_ALL_TIME).kind);
    })
    .catch(e => {
      console.error('submitScore failed', e);
      if (attempt.done && pendingSubmit === attempt) pendingSubmit = null; // really failed: send anew next time
      if (score !== lastRunScore) return;
      submitBtn.disabled = false;
      submitBtn.textContent = t('retry');
      errorLine.textContent = t('rank_submit_failed', networkErrorText(e));
    });
});

document.getElementById('btn-view-leaderboard').addEventListener('click', () => {
  justSubmittedName = null;
  document.getElementById('gameover-overlay').classList.add('hidden');
  showLeaderboardScreen(null, lastRunScore, (lastRunBoards[0] || BOARD_ALL_TIME).kind);
});

document.getElementById('btn-retry').addEventListener('click', () => {
  document.getElementById('gameover-overlay').classList.add('hidden');
  restartRun();
});

function restartRun() {
  engine.start(activeChallenge ? activeChallenge.seed : null);
  lastNearMissCount = 0;
  shownLevel = 1;
  lastFrameTime = performance.now();
  if (rafId) cancelAnimationFrame(rafId);
  rafId = requestAnimationFrame(loop);
}

// ---------- PAUSE ----------
function pauseGame() {
  if (!engine || engine.status !== 'RUNNING' || engine.paused) return;
  engine.pause();
  audio.pauseBgm();
  // The overlay itself is shown by updateHud on the next frame; focus its first button then.
  requestAnimationFrame(() => document.getElementById('btn-resume').focus());
}

function resumeGame() {
  if (!engine || !engine.paused) return;
  engine.resume();
  audio.resumeBgm();
  lastFrameTime = performance.now();
}

document.getElementById('btn-pause').addEventListener('click', pauseGame);
document.getElementById('btn-resume').addEventListener('click', resumeGame);
document.getElementById('btn-pause-restart').addEventListener('click', () => {
  document.getElementById('pause-overlay').classList.add('hidden');
  audio.resumeBgm();
  restartRun();
});
document.getElementById('btn-pause-home').addEventListener('click', goHome);

// A hidden tab throttles requestAnimationFrame, so pause instead of letting the run drift.
document.addEventListener('visibilitychange', () => {
  if (document.hidden) pauseGame();
});

document.getElementById('btn-gameover-home').addEventListener('click', goHome);

function goHome() {
  audio.stopBgm();
  if (rafId) cancelAnimationFrame(rafId);
  document.getElementById('gameover-overlay').classList.add('hidden');
  document.getElementById('pause-overlay').classList.add('hidden');
  refreshHomeBest();
  showScreen('screen-home');
}

// ---------- LEADERBOARD ----------
function setLeaderboardStatus(list, text) {
  list.innerHTML = '';
  const div = document.createElement('div');
  div.className = 'leaderboard-status';
  div.textContent = text;
  list.appendChild(div);
}

// The tabs: all time, this week, today, today's challenge (BoardKind in Leaderboard.kt).
function renderLeaderboardTabs(board, highlightName, highlightScore) {
  const row = document.getElementById('leaderboard-tabs');
  row.replaceChildren();
  for (const tab of boardTabs()) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'leaderboard-tab';
    btn.setAttribute('role', 'tab');
    btn.setAttribute('aria-selected', String(tab.kind === board.kind));
    btn.textContent = boardLabel(tab);
    btn.addEventListener('click', () => showLeaderboardScreen(highlightName, highlightScore, tab.kind));
    row.appendChild(btn);
  }
}

let leaderboardRequest = 0;

function showLeaderboardScreen(highlightName, highlightScore, kind = 'ALL_TIME') {
  showScreen('screen-leaderboard');
  const board = boardTabs().find((b) => b.kind === kind) || BOARD_ALL_TIME;
  const request = ++leaderboardRequest;
  renderLeaderboardTabs(board, highlightName, highlightScore);
  loadRelatedApps().then((apps) => renderRelatedCard(document.getElementById('leaderboard-related'), apps));
  const list = document.getElementById('leaderboard-list');
  const myRankLine = document.getElementById('leaderboard-myrank');
  myRankLine.classList.add('hidden');
  setLeaderboardStatus(list, t('leaderboard_loading'));

  fetchTopScores(board)
    .then(entries => {
      if (request !== leaderboardRequest) return; // another tab was picked meanwhile
      // Outside the TOP 10: where the player's best on this board stands ("#57 · top 12%").
      const best = myBest(board);
      if (showsMyRank(entries, best)) {
        rankOnBoard(board, best)
          .then((r) => {
            if (request !== leaderboardRequest) return;
            const percent = topPercent(r);
            myRankLine.textContent = r.capped ? t('my_rank_capped', best, RANK_COUNT_CAP.toLocaleString('en-US'))
              : percent == null ? t('my_rank_no_percent', best, r.rank) : t('my_rank', best, r.rank, percent);
            myRankLine.classList.remove('hidden');
          })
          .catch((e) => console.warn('rank count failed', e));
      }
      if (entries.length === 0) {
        setLeaderboardStatus(list, t('leaderboard_empty'));
        return;
      }
      list.innerHTML = '';
      entries.forEach((entry, index) => {
        const rank = index + 1;
        const row = document.createElement('div');
        const highlighted = highlightName != null && entry.name === highlightName && entry.score === highlightScore;
        row.className = 'leaderboard-row' + (highlighted ? ' highlighted' : '');
        row.innerHTML = `
          <span class="leaderboard-rank${rank <= 3 ? ' rank-' + rank : ''}">#${rank}</span>
          <span class="leaderboard-name"></span>
          <span class="leaderboard-score"></span>
        `;
        row.querySelector('.leaderboard-name').textContent = entry.name;
        row.querySelector('.leaderboard-score').textContent = entry.score;
        list.appendChild(row);
      });
    })
    .catch(e => {
      console.error('fetchTopScores failed', e);
      if (request !== leaderboardRequest) return;
      setLeaderboardStatus(list, t('leaderboard_failed_title') + '\n' + networkErrorText(e));
      const retry = document.createElement('button');
      retry.type = 'button';
      retry.className = 'btn btn-secondary leaderboard-retry';
      retry.textContent = t('retry');
      retry.addEventListener('click', () => showLeaderboardScreen(highlightName, highlightScore, kind));
      list.firstChild.appendChild(retry);
    });
}

document.getElementById('btn-leaderboard-home').addEventListener('click', () => {
  refreshHomeBest();
  showScreen('screen-home');
});

// ---------- Controls: keyboard + on-screen buttons ----------
// The on-screen buttons and the arrow / A-D keys each move one lane per press.
document.getElementById('btn-lane-left').addEventListener('click', () => engine && engine.moveLane(-1));
document.getElementById('btn-lane-right').addEventListener('click', () => engine && engine.moveLane(1));

window.addEventListener('keydown', (e) => {
  if (!engine || document.getElementById('screen-game').classList.contains('active') === false) return;
  if (e.key === 'ArrowLeft' || e.key === 'a' || e.key === 'A') {
    e.preventDefault();
    if (!e.repeat) engine.moveLane(-1);
    return;
  }
  if (e.key === 'ArrowRight' || e.key === 'd' || e.key === 'D') {
    e.preventDefault();
    if (!e.repeat) engine.moveLane(1);
    return;
  }
  // Game over: R runs again (not while typing a leaderboard name). Enter does too, unless another
  // button has the focus (then Enter presses that button, as usual).
  if (engine.status === 'GAME_OVER') {
    const focused = document.activeElement;
    const typing = focused === document.getElementById('score-name-input');
    const otherControl = focused && focused !== document.body && focused.id !== 'btn-retry';
    if (((e.key === 'r' || e.key === 'R') && !typing) || (e.key === 'Enter' && !otherControl)) {
      e.preventDefault();
      document.getElementById('btn-retry').click();
    }
    return;
  }
  if (e.key === 'p' || e.key === 'P' || e.key === 'Escape') {
    e.preventDefault();
    if (engine.paused) resumeGame(); else pauseGame();
  }
});

// ---------- Boot ----------
applyI18n();
hydrateIcons();
refreshHomeBest();
buildCityGrid();
buildCarGrid();
syncSettingsUI();
showScreen('screen-home');
// Sibling games ("함께 즐기면 좋은 게임"): a small link under the title screen.
loadRelatedApps().then((apps) => renderRelatedLine(document.getElementById('home-related'), apps));
