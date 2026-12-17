// Checks firestore.rules on the local Firestore emulator (nothing is deployed). From the repo root:
//   firebase emulators:exec --only firestore --project demo-lanedash "node tools/rules-test/test.mjs"
const base = 'http://127.0.0.1:8981/v1/projects/demo-lanedash/databases/(default)/documents';
const str = (v) => ({ stringValue: v });
const int = (v) => ({ integerValue: String(v) });
async function create(coll, fields) {
  const r = await fetch(`${base}/${coll}`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ fields }) });
  return r.status === 200;
}
const cases = [
  ['ok', { name: str('KIM'), score: int(6892) }, true],
  ['ok korean', { name: str('김광현'), score: int(0) }, true],
  ['ok spaces inside', { name: str('A B'), score: int(10) }, true],
  ['ok 12 chars', { name: str('ABCDEFGHIJKL'), score: int(10) }, true],
  ['too long', { name: str('ABCDEFGHIJKLM'), score: int(10) }, false],
  ['empty', { name: str(''), score: int(10) }, false],
  ['spaces only', { name: str('   '), score: int(10) }, false],
  ['newline', { name: str('A\nB'), score: int(10) }, false],
  ['tab', { name: str('A\tB'), score: int(10) }, false],
  ['score max', { name: str('A'), score: int(200000) }, true],
  ['score too big', { name: str('A'), score: int(200001) }, false],
  ['negative', { name: str('A'), score: int(-1) }, false],
  ['double score', { name: str('A'), score: { doubleValue: 5.5 } }, false],
  ['extra field', { name: str('A'), score: int(1), x: int(1) }, false],
  ['missing name', { score: int(1) }, false],
  ['missing score', { name: str('A') }, false],
];
let fail = 0;
for (const coll of ['scores_highway', 'scores']) for (const [label, f, want] of cases) {
  const got = await create(coll, f);
  if (got !== want) { fail++; console.log('FAIL', coll, label, 'got', got); }
}
// list with limit
const q = async (limit) => (await fetch(`${base}:runQuery`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ structuredQuery: { from: [{ collectionId: 'scores_highway' }], orderBy: [{ field: { fieldPath: 'score' }, direction: 'DESCENDING' }], ...(limit ? { limit } : {}) } }) })).status;
if (await q(10) !== 200) { fail++; console.log('FAIL list 10'); }
if (await q(100) === 200) { fail++; console.log('FAIL list 100 allowed'); }

// ---- weekly / today / daily-challenge boards: entries only while their day or week is open ----
const DAY = 864e5;
const keyOf = (ms) => new Date(ms).toISOString().slice(0, 10).replace(/-/g, '');
const now = Date.now();
const today = keyOf(now);
const monday = keyOf(now - ((new Date(now).getUTCDay() + 6) % 7) * DAY);
const ok = { name: str('KIM'), score: int(1234) };
const boardCases = [
  ['weekly this week', `weekly_highway/${monday}/scores`, ok, true],
  ['weekly not a Monday', `weekly_highway/${keyOf(now - ((new Date(now).getUTCDay() + 5) % 7) * DAY)}/scores`, ok, false],
  ['weekly two weeks ago', `weekly_highway/${keyOf(Date.parse(monday.replace(/(\d{4})(\d\d)(\d\d)/, '$1-$2-$3')) - 14 * DAY)}/scores`, ok, false],
  ['weekly bad key', 'weekly_highway/hello/scores', ok, false],
  ['weekly bad entry', `weekly_highway/${monday}/scores`, { name: str('A'), score: int(-5) }, false],
  ['today', `daily_highway/${today}/scores`, ok, true],
  ['today three days ago', `daily_highway/${keyOf(now - 3 * DAY)}/scores`, ok, false],
  ['today tomorrow', `daily_highway/${keyOf(now + DAY)}/scores`, ok, false],
  ['today extra field', `daily_highway/${today}/scores`, { ...ok, x: int(1) }, false],
  ['challenge today', `challenge_highway/${today}/scores`, ok, true],
  ['challenge tomorrow', `challenge_highway/${keyOf(now + DAY)}/scores`, ok, false],
  ['challenge three days ago', `challenge_highway/${keyOf(now - 3 * DAY)}/scores`, ok, false],
  ['unknown collection', `other_highway/${today}/scores`, ok, false],
];
for (const [label, coll, f, want] of boardCases) {
  const got = await create(coll, f);
  if (got !== want) { fail++; console.log('FAIL', label, 'got', got); }
}

// ---- reads on the boards: top-N lists and the capped rank count ----
const structured = (collectionId, limit) => ({
  from: [{ collectionId }],
  orderBy: [{ field: { fieldPath: 'score' }, direction: 'DESCENDING' }],
  ...(limit ? { limit } : {}),
});
const listStatus = async (parent, collectionId, limit) => (await fetch(`${base}${parent}:runQuery`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ structuredQuery: structured(collectionId, limit) }) })).status;
const countStatus = async (parent, collectionId, limit, above) => (await fetch(`${base}${parent}:runAggregationQuery`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ structuredAggregationQuery: {
    structuredQuery: {
      from: [{ collectionId }],
      ...(above != null ? { where: { fieldFilter: { field: { fieldPath: 'score' }, op: 'GREATER_THAN', value: int(above) } } } : {}),
      ...(limit ? { limit } : {}),
    },
    aggregations: [{ alias: 'n', count: {} }],
  } }),
})).status;
const reads = [
  ['weekly top 10', () => listStatus(`/weekly_highway/${monday}`, 'scores', 10), true],
  ['weekly 100', () => listStatus(`/weekly_highway/${monday}`, 'scores', 100), false],
  ['today top 10', () => listStatus(`/daily_highway/${today}`, 'scores', 10), true],
  ['challenge top 10', () => listStatus(`/challenge_highway/${today}`, 'scores', 10), true],
  ['all-time rank count', () => countStatus('', 'scores_highway', 1000, 500), true],
  ['all-time total count', () => countStatus('', 'scores_highway', 1000), true],
  ['weekly rank count', () => countStatus(`/weekly_highway/${monday}`, 'scores', 1000, 500), true],
  ['challenge rank count', () => countStatus(`/challenge_highway/${today}`, 'scores', 1000, 500), true],
  ['count without a cap', () => countStatus('', 'scores_highway', 0, 500), false],
  ['count over the cap', () => countStatus('', 'scores_highway', 2000, 500), false],
  ['count at the old 10,000 cap', () => countStatus('', 'scores_highway', 10000, 500), false],
  ['list at the cap size is the count cap too', () => listStatus('', 'scores_highway', 500), false],
];
for (const [label, run, want] of reads) {
  const got = (await run()) === 200;
  if (got !== want) { fail++; console.log('FAIL read', label, 'got', got); }
}
console.log(fail ? `${fail} failures` : 'all rules cases pass');
process.exit(fail ? 1 : 0);
