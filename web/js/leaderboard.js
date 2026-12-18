// Global Firestore leaderboards — mirrors app/src/main/java/.../game/FirestoreLeaderboardRepository.kt
// and Leaderboard.kt (same collections, same {name, score} entries, same qualifying rule), so a score
// set from the web build lands on the same shared boards as the Android app: all time (scores_highway),
// this week (weekly_highway/{monday}/scores), today (daily_highway/{day}/scores) and the daily challenge
// (challenge_highway/{day}/scores). Weeks and days are UTC (utcDayKey / utcWeekKey in daily.js).
//
// This needs a Web app registered in the same Firebase project (lanedash-2cc5d) — the
// Android app's own config (google-services.json) is Android-only and can't be reused
// here. Get one at https://console.firebase.google.com -> Project settings -> your apps ->
// Add app -> Web, then fill in the values below from the snippet it gives you.
const FIREBASE_CONFIG = {
  apiKey: 'AIzaSyABr_FP-vfvlW2NvBKHkuzd1Z4JhyYG7wE',
  authDomain: 'lanedash-2cc5d.firebaseapp.com',
  projectId: 'lanedash-2cc5d',
  storageBucket: 'lanedash-2cc5d.firebasestorage.app',
  messagingSenderId: '67067239684',
  appId: '1:67067239684:web:f66325087311d7dcc44451',
};

firebase.initializeApp(FIREBASE_CONFIG);
const leaderboardDb = firebase.firestore();
const SCORES_COLLECTION = 'scores_highway';
const LEADERBOARD_TOP = 10;
/** Rank counts stop here (firestore.rules rankCap(), LeaderboardRules.RANK_COUNT_CAP). */
const RANK_COUNT_CAP = 1000;

/** A board: { kind: 'ALL_TIME' | 'WEEKLY' | 'TODAY' | 'CHALLENGE', key: '' | 'YYYYMMDD' }. */
const BOARD_ALL_TIME = { kind: 'ALL_TIME', key: '' };
function boardWeekly(ms = Date.now()) { return { kind: 'WEEKLY', key: utcWeekKey(ms) }; }
function boardToday(ms = Date.now()) { return { kind: 'TODAY', key: utcDayKey(ms) }; }
function boardChallenge(dayKey) { return { kind: 'CHALLENGE', key: dayKey }; }
function boardId(board) { return board.key ? `${board.kind}:${board.key}` : board.kind; }
/** The boards a run counts on: the challenge's own board, or all time + this week + today. */
function boardsForRun(challenge, ms = Date.now()) {
  return challenge ? [boardChallenge(challenge.dayKey)] : [BOARD_ALL_TIME, boardWeekly(ms), boardToday(ms)];
}
/** The four leaderboard tabs, in order. */
function boardTabs(ms = Date.now()) { return [...boardsForRun(null, ms), boardChallenge(utcDayKey(ms))]; }

/** Firestore path of the board's collection, relative to the database's documents. */
function boardPath(board) {
  switch (board.kind) {
    case 'WEEKLY': return `weekly_highway/${board.key}/scores`;
    case 'TODAY': return `daily_highway/${board.key}/scores`;
    case 'CHALLENGE': return `challenge_highway/${board.key}/scores`;
    default: return SCORES_COLLECTION;
  }
}

async function fetchTopScores(board = BOARD_ALL_TIME, limit = LEADERBOARD_TOP) {
  const snapshot = await leaderboardDb.collection(boardPath(board))
    .orderBy('score', 'desc')
    .limit(limit)
    .get();
  const entries = [];
  snapshot.forEach(doc => {
    const data = doc.data();
    if (typeof data.name === 'string' && typeof data.score === 'number') {
      entries.push({ name: data.name, score: data.score });
    }
  });
  return entries;
}

function cleanLeaderboardName(name) {
  return name.trim().slice(0, 12) || 'PLAYER';
}

/** Adds the score to each board; rejects only when it landed on none of them. Resolves to the stored name. */
async function submitScore(name, score, boards = [BOARD_ALL_TIME]) {
  const cleanName = cleanLeaderboardName(name);
  const results = await Promise.allSettled(boards.map((b) => leaderboardDb.collection(boardPath(b)).add({ name: cleanName, score })));
  results.filter((r) => r.status === 'rejected').forEach((r) => console.error('submitScore to a board failed', r.reason));
  if (results.length && results.every((r) => r.status === 'rejected')) throw results[0].reason;
  return cleanName;
}

/** True if `score` would land inside a board whose top entries are `top` (LeaderboardRules.qualifies). */
function qualifiesForTop(top, score, limit = LEADERBOARD_TOP) {
  return score > 0 && (top.length < limit || score > top[top.length - 1].score);
}

/** Points still missing to enter a full top list, or null (LeaderboardRules.pointsToTop). */
function pointsToTop(top, score, limit = LEADERBOARD_TOP) {
  return top.length >= limit && score <= top[top.length - 1].score ? top[top.length - 1].score - score + 1 : null;
}

/** Rank from the count of higher scores and the board size (LeaderboardRules.rankFrom). */
function rankFrom(above, total) {
  const rank = above + 1;
  return { rank, total: Math.max(total, rank), capped: above >= RANK_COUNT_CAP };
}

/**
 * "Top x%": rank as a share of the board, rounded up, 1..100 (LeaderboardRules.topPercent).
 * Null when the board size reached RANK_COUNT_CAP: the count stopped there, so the share would be inflated.
 */
function topPercent(r) {
  if (r.total >= RANK_COUNT_CAP) return null;
  return Math.min(100, Math.max(1, Math.ceil((r.rank * 100) / r.total)));
}

/** True when the "my rank" line should show: a best the top list doesn't show (LeaderboardRules.showsMyRank). */
function showsMyRank(top, myBest, limit = LEADERBOARD_TOP) {
  return myBest > 0 && top.length >= limit && myBest < top[top.length - 1].score;
}

// The compat SDK has no count(): the rank count goes through Firestore's REST API (same rules apply,
// with the RANK_COUNT_CAP limit they ask for).
async function countOnBoard(board, above) {
  const path = boardPath(board);
  const cut = path.lastIndexOf('/');
  const parent = cut < 0 ? '' : '/' + path.slice(0, cut);
  const collectionId = path.slice(cut + 1);
  const url = `https://firestore.googleapis.com/v1/projects/${FIREBASE_CONFIG.projectId}/databases/(default)/documents${parent}:runAggregationQuery?key=${FIREBASE_CONFIG.apiKey}`;
  const structuredQuery = { from: [{ collectionId }], limit: RANK_COUNT_CAP };
  if (above != null) {
    structuredQuery.where = { fieldFilter: { field: { fieldPath: 'score' }, op: 'GREATER_THAN', value: { integerValue: String(above) } } };
  }
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ structuredAggregationQuery: { structuredQuery, aggregations: [{ alias: 'n', count: {} }] } }),
  });
  if (!res.ok) throw Object.assign(new Error('count failed ' + res.status), { code: res.status >= 500 ? 'unavailable' : 'permission-denied' });
  const rows = await res.json();
  const row = rows.find((r) => r.result);
  return Number(row?.result?.aggregateFields?.n?.integerValue || 0);
}

/** Where `score` would rank on the board: { rank, total, capped }. */
async function rankOnBoard(board, score) {
  const [above, total] = await Promise.all([countOnBoard(board, score), countOnBoard(board, null)]);
  return rankFrom(above, total);
}
