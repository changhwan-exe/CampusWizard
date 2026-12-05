// uou-campus.site 번들의 보행 그래프 -> arrays.xml buildings 줄 생성 (건물 사이 "미터/초" 표)
// 사용: node tools/gen_buildings.js app.js [tools/osm_campus.json campus_map.txt]
//   stdout -> arrays.xml buildings 줄, 3·4번째 인자를 주면 지도 그림용 res/raw/campus_map.txt 도 만듦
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

// uou-campus.site 의 '최소시간' 계산식 (사이트 코드와 같게)
//   구간 걷는 시간(초) = 거리(m) x 길 종류 가중치 / 1.3(m/초) + 추가 시간(초)
//   길을 고를 때는 거기에 거리 0.12초/m 를 더해서 비교하고, 화면에 보이는 시간은 더하기 전 값
const SPEED = 1.3;
const WEIGHT = { road: 1, path: 1, crosswalk: 1, slope: 1.35, stairs: 2.2, indoor: 1.15 };
const EXTRA = { crosswalk: 10, stairs: 4, indoor: 12 };
const DIST_COST = 0.12;

const adj = {};
for (const e of edges) {
  const pts = [byId[e.from], ...(e.via || []), byId[e.to]];
  let len = 0;
  for (let k = 1; k < pts.length; k++) len += hav(pts[k - 1], pts[k]);
  const sec = len * WEIGHT[e.surface] / SPEED + (EXTRA[e.surface] || 0);
  (adj[e.from] ||= []).push([e.to, len, sec]);
  (adj[e.to] ||= []).push([e.from, len, sec]);
}

// s 에서 모든 노드까지 {cost, m(미터), sec(초)}. 출발 말고 다른 건물·장소 안으로는 지나가지 않음(사이트와 같음)
function dijkstra(s) {
  const d = { [s]: { cost: 0, m: 0, sec: 0 } }, done = new Set();
  while (true) {
    let u = null;
    for (const k in d) if (!done.has(k) && (u === null || d[k].cost < d[u].cost)) u = k;
    if (u === null) return d;
    done.add(u);
    const kind = byId[u].kind;
    if (u !== s && (kind === 'building' || kind === 'place')) continue;
    for (const [v, m, sec] of adj[u] || []) {
      const cost = d[u].cost + sec + DIST_COST * m;
      if (!(v in d) || cost < d[v].cost) d[v] = { cost, m: d[u].m + m, sec: d[u].sec + sec };
    }
  }
}

// 강의 건물만 (호관 번호가 있는 building)
const bs = nodes.filter(n => n.kind === 'building' && n.no).sort((a, b) => a.no - b.no);
const ELEV = { 1: 1, 19: 1, 43: 1 }; // 엘리베이터가 있는 건물 (1·19·43호관). 나머지는 없음
const lat0 = Math.max(...bs.map(b => b.lat)), lng0 = Math.min(...bs.map(b => b.lng));
const mx = b => Math.round((b.lng - lng0) * 111320 * Math.cos(rad(lat0)));
const my = b => Math.round((lat0 - b.lat) * 110574);

const lines = [];
for (const a of bs) {
  const d = dijkstra(a.id);
  const row = bs.map(b => {
    if (!(b.id in d)) throw new Error(`길이 끊김: ${a.no}호관 -> ${b.no}호관`);
    return d[b.id];
  });
  // 자기 검증: 길 따라 거리는 직선거리보다 짧을 수 없음
  bs.forEach((b, k) => { if (row[k].m + 1 < hav(a, b)) throw new Error(`거리 오류 ${a.no}->${b.no}`); });
  // 한 칸 = "미터/초" (길을 따라 걷는 거리, 사이트 기준 걷는 시간)
  const cells = row.map(r => `${Math.round(r.m)}/${Math.round(r.sec)}`);
  lines.push(`        <item>${a.no},${mx(a)},${my(a)},${ELEV[a.no] || 0},${cells.join(',')}</item>  <!-- ${a.name} -->`);
}
console.log(lines.join('\n'));
console.error(`건물 ${bs.length}개, 노드 ${nodes.length}, 길 ${edges.length}`);

// 지도 그림용 파일 (res/raw/campus_map.txt)
//   N x y [호관]        길 교차점          E 노드i 노드j [x,y ...]  보행 그래프의 길 (가운데 꺾이는 점)
//   B x,y x,y ...       건물 외곽선        R x,y x,y ...            그래프에 없는 주변 길 (배경)
//   G 종류 x,y ...      p=운동장 g=녹지 k=주차장                   X minX minY maxX maxY  보여줄 범위
if (process.argv[4]) {
  const xy = p => `${mx(p)},${my(p)}`;
  const idx = {};
  const out = nodes.map((n, i) => { idx[n.id] = i; return `N ${mx(n)} ${my(n)}` + (n.kind === 'building' && n.no ? ` ${n.no}` : ''); });
  for (const e of edges) out.push(`E ${idx[e.from]} ${idx[e.to]}` + (e.via || []).map(v => ' ' + xy(v)).join(''));

  // osm_campus.json: 울산대 경계(OSM relation 9762419) 안의 건물·길·운동장·녹지(inside=true)와 길 40m 안의 주변 건물
  //   Overpass: rel(9762419);map_to_area->.a; way["building"|"highway"|"leisure"|"landuse"|"natural"|"amenity"="parking"](area.a); out geom;
  const osm = JSON.parse(fs.readFileSync(process.argv[3], 'utf8'));
  const cnt = { B: 0, R: 0, G: 0 };
  for (const w of osm.elements) {
    const t = w.tags || {}, g = w.geometry.map(p => ({ lat: p.lat, lng: p.lon }));
    const line = g.map(xy).join(' ');
    if (t.building) { out.push('B ' + line); cnt.B++; }
    else if (t.highway) { out.push('R ' + line); cnt.R++; }
    else if (t.leisure === 'pitch' || t.leisure === 'track' || t.leisure === 'stadium') { out.push('G p ' + line); cnt.G++; }
    else if (t.amenity === 'parking') { out.push('G k ' + line); cnt.G++; }
    else if (t.leisure || t.landuse || t.natural) { out.push('G g ' + line); cnt.G++; }
  }
  // 보여줄 범위: 학교 경계와 강의 건물 위치를 모두 담는 사각형
  const b = osm.bounds;
  const corners = [{ lat: b.minlat, lng: b.minlon }, { lat: b.maxlat, lng: b.maxlon }, ...bs];
  const X = corners.map(mx), Y = corners.map(my);
  out.push(`X ${Math.min(...X)} ${Math.min(...Y)} ${Math.max(...X)} ${Math.max(...Y)}`);
  fs.writeFileSync(process.argv[4], out.join('\n') + '\n');
  console.error(`지도 파일: 노드 ${nodes.length}, 길 ${edges.length}, 건물 ${cnt.B}, 주변 길 ${cnt.R}, 운동장·녹지 ${cnt.G}`);
}
