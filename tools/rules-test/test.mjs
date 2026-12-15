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
console.log(fail ? `${fail} failures` : 'all rules cases pass');
process.exit(fail ? 1 : 0);
