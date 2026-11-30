// uou-campus.site 번들의 보행 그래프 -> arrays.xml buildings 줄 생성
// 사용: node gen.js app.js  (기존 엘리베이터 값은 ELEV 에 수동 유지)
const fs = require('fs');
const src = fs.readFileSync(process.argv[2], 'utf8');

// 배열 리터럴 끝 찾기 (백틱 문자열 안의 괄호는 건너뜀)
function arrayAt(key) {
  const i = src.indexOf(key) + key.indexOf('['); // '[' 위치
  let depth = 0, inStr = false;
  for (let j = i; j < src.length; j++) {
    const c = src[j];
    if (inStr) { if (c === '\\') j++; else if (c === '`') inStr = false; continue; }
    if (c === '`') inStr = true;
    else if (c === '[' || c === '{') depth++;
    else if (c === ']' || c === '}') { if (--depth === 0) return eval('(' + src.slice(i, j + 1) + ')'); }
  }
}
const nodes = arrayAt('nodes:[{id:`n1`');
const edges = arrayAt('edges:[{id:`e1`');

const R = 6371000, rad = d => d * Math.PI / 180;
const hav = (a, b) => {
  const dl = rad(b.lat - a.lat), dg = rad(b.lng - a.lng);
  const h = Math.sin(dl / 2) ** 2 + Math.cos(rad(a.lat)) * Math.cos(rad(b.lat)) * Math.sin(dg / 2) ** 2;
  return 2 * R * Math.asin(Math.sqrt(h));
};

const byId = Object.fromEntries(nodes.map(n => [n.id, n]));
const adj = {};
for (const e of edges) {
  const pts = [byId[e.from], ...(e.via || []), byId[e.to]];
  let len = 0;
  for (let k = 1; k < pts.length; k++) len += hav(pts[k - 1], pts[k]);
  (adj[e.from] ||= []).push([e.to, len]);
  (adj[e.to] ||= []).push([e.from, len]);
}

function dijkstra(s) {
  const d = { [s]: 0 }, done = new Set();
  while (true) {
    let u = null;
    for (const k in d) if (!done.has(k) && (u === null || d[k] < d[u])) u = k;
    if (u === null) return d;
    done.add(u);
    for (const [v, w] of adj[u] || []) if (!(v in d) || d[u] + w < d[v]) d[v] = d[u] + w;
  }
}

// 강의 건물만 (호관 번호가 있는 building)
const bs = nodes.filter(n => n.kind === 'building' && n.no).sort((a, b) => a.no - b.no);
const ELEV = { 1: 1, 19: 1 }; // 확인된 엘리베이터 건물. 나머지는 모름 -> 없음 처리
const lat0 = Math.max(...bs.map(b => b.lat)), lng0 = Math.min(...bs.map(b => b.lng));
const mx = b => Math.round((b.lng - lng0) * 111320 * Math.cos(rad(lat0)));
const my = b => Math.round((lat0 - b.lat) * 110574);

const lines = [];
for (const a of bs) {
  const d = dijkstra(a.id);
  const row = bs.map(b => {
    if (!(b.id in d)) throw new Error(`길이 끊김: ${a.no}호관 -> ${b.no}호관`);
    return Math.round(d[b.id]);
  });
  // 자기 검증: 길 따라 거리는 직선거리보다 짧을 수 없음
  bs.forEach((b, k) => { if (row[k] + 1 < hav(a, b)) throw new Error(`거리 오류 ${a.no}->${b.no}`); });
  lines.push(`        <item>${a.no},${mx(a)},${my(a)},${ELEV[a.no] || 0},${row.join(',')}</item>  <!-- ${a.name} -->`);
}
console.log(lines.join('\n'));
console.error(`건물 ${bs.length}개, 노드 ${nodes.length}, 길 ${edges.length}`);
