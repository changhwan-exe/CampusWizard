// 텀 제출 자료 양식(1~5장)을 따른 PPT 보고서 만들기
// 실행: node 보고서/작업파일/make_ppt.js  -> 보고서/CampusWizard_보고서_PPT.pptx
// 코드 발췌는 지금 소스(app/src/main)에서 그대로 읽어 옴. 표지의 학번·이름은 gitignore 된 cover.json 에서 읽음
const fs = require('fs');
const path = require('path');

// 전역 설치가 없으면 PPT_MODULES(기본: 작업용 node_modules)에서 찾음
const need = name => {
    try { return require(name); } catch (e) { return require(path.join(process.env.PPT_MODULES || 'C:/Users/im_ch/AppData/Local/Temp/claude/s/508515095536/scratchpad/deck/node_modules', name)); }
};
const pptxgen = need('pptxgenjs');
const JSZip = need('jszip');

const HERE = __dirname;
const ROOT = path.resolve(HERE, '..', '..');
const SRC = path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'changhwan', 'campuswizard');
const RES = path.join(ROOT, 'app', 'src', 'main', 'res');
const SHOTS = path.join(HERE, 'shots');
const IMG = path.join(HERE, 'img');
const OUT = path.join(ROOT, '보고서', 'CampusWizard_보고서_PPT.pptx');
const COVER = fs.existsSync(path.join(HERE, 'cover.json')) ? JSON.parse(fs.readFileSync(path.join(HERE, 'cover.json'), 'utf8')) : {};

// ---------------------------------------------------------------- 소스 발췌
function srcLines(file) {
    for (const sub of ['', 'model', 'ui']) {
        const p = path.join(SRC, sub, file);
        if (fs.existsSync(p)) return fs.readFileSync(p, 'utf8').replace(/\t/g, '    ').split(/\r?\n/);
    }
    const p = path.join(RES, file);
    if (fs.existsSync(p)) return fs.readFileSync(p, 'utf8').split(/\r?\n/);
    throw new Error('no source ' + file);
}

function dedent(lines) {
    const ind = Math.min(...lines.filter(l => l.trim()).map(l => l.match(/^ */)[0].length));
    return lines.map(l => l.slice(ind));
}

// signature 가 있는 줄부터 중괄호가 닫힐 때까지 (바로 위 주석 포함)
function method(file, signature) {
    const lines = srcLines(file);
    let start = lines.findIndex(l => l.includes(signature));
    if (start < 0) throw new Error(file + ': ' + signature);
    while (start > 0 && lines[start - 1].trim().startsWith('//')) start--;
    let depth = 0, opened = false, end = start;
    for (let i = start; i < lines.length; i++) {
        depth += (lines[i].match(/{/g) || []).length - (lines[i].match(/}/g) || []).length;
        opened = opened || lines[i].includes('{');
        if (opened && depth <= 0) { end = i; break; }
    }
    return dedent(lines.slice(start, end + 1));
}

function between(file, startMarker, endMarker) {
    const lines = srcLines(file);
    const s = lines.findIndex(l => l.includes(startMarker));
    let e = -1;
    for (let i = s + 1; i < lines.length; i++) if (lines[i].includes(endMarker)) { e = i; break; }
    if (s < 0 || e < 0) throw new Error(file + ': ' + startMarker);
    return dedent(lines.slice(s, e + 1));
}

// 화면 폭: 한글은 영문 2칸으로 셈
const cw = s => [...s].reduce((n, ch) => n + (ch.charCodeAt(0) > 0x2e80 ? 2 : 1), 0);

// 긴 줄을 공백(없으면 . ( , 뒤)에서 접음. 이어지는 줄은 4칸 더 들여씀
// 원래 줄의 [from, to) 조각과 앞에 붙일 들여쓰기를 돌려줌 (색칠할 때 원래 위치가 필요해서)
function wrapPieces(line, width) {
    const ind = line.match(/^ */)[0].length + 4;
    const pieces = [];
    let from = 0, prefix = 0;
    while (prefix + cw(line.slice(from)) > width) {
        const min = pieces.length ? from : ind;
        let cut = -1, soft = -1, w = prefix;
        for (let i = from; i < line.length; i++) {
            w += cw(line[i]);
            if (w > width) break;
            if (i > min && line[i] === ' ') cut = i;
            if (i > min && '.(,'.includes(line[i])) soft = i + 1;
        }
        if (cut < 0) cut = soft;
        if (cut < 0) break;
        pieces.push({ from, to: cut, indent: prefix });
        from = cut;
        while (line[from] === ' ') from++;
        prefix = ind;
    }
    pieces.push({ from, to: line.length, indent: prefix });
    return pieces;
}

// ---------------------------------------------------------------- 디자인
const W = 11.69, H = 8.27, M = 0.5;   // A4 가로
const COL = { ink: '191F28', ink2: '4E5968', sub: '8B95A1', line: 'E3E6EC', bg: 'F4F5F9', primary: '5B4CF0', soft: 'EFEDFF', warn: 'F04452', code: 'F6F7FB', white: 'FFFFFF' };
const FONT = '맑은 고딕', MONO = 'Consolas';
const SH = 5.45;                       // 휴대폰 캡처 높이
const SW = SH * 1080 / 2400;           // 비율 그대로
const PAD = 0.07;

const pres = new pptxgen();
pres.defineLayout({ name: 'A4L', width: W, height: H });
pres.layout = 'A4L';
pres.title = '시간표 마법사 텀 프로젝트 보고서';
for (const t of ['표지', '1. 프로젝트 필요성 및 개요', '2. 관련 앱 소개', '3. 개발 앱 구조', '4. 사용자 인터페이스 / java 코드', '5. 프로젝트 진행 후기']) pres.addSection({ title: t });
pres.theme = { headFontFace: FONT, bodyFontFace: FONT };

pres.defineSlideMaster({
    title: 'CONTENT',
    background: { color: COL.white },
    objects: [
        { text: { text: '시간표 마법사 · 모바일프로그래밍 텀 프로젝트', options: { x: M, y: H - 0.42, w: 6, h: 0.3, fontFace: FONT, fontSize: 10, color: COL.sub, margin: 0 } } },
    ],
    slideNumber: { x: W - M - 0.6, y: H - 0.42, w: 0.6, h: 0.3, fontFace: FONT, fontSize: 10, color: COL.sub, align: 'right' },
});

function header(slide, section, title) {
    slide.addText(section, { x: M, y: 0.32, w: W - 2 * M, h: 0.32, fontFace: FONT, fontSize: 13, bold: true, color: COL.primary, margin: 0, isTextBox: true });
    slide.addText(title, { x: M, y: 0.66, w: W - 2 * M, h: 0.55, fontFace: FONT, fontSize: 26, bold: true, color: COL.ink, margin: 0, isTextBox: true });
}

function phone(slide, file, x, y, caption, h = SH) {
    const w = h * 1080 / 2400;
    slide.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: x, y: y, w: w + 2 * PAD, h: h + 2 * PAD, fill: { color: COL.ink }, line: { color: COL.ink }, rectRadius: 0.12 });
    slide.addImage({ path: path.join(SHOTS, file), x: x + PAD, y: y + PAD, w: w, h: h, altText: caption });
    if (caption) slide.addText(caption, { x: x - 0.1, y: y + h + 2 * PAD + 0.06, w: w + 2 * PAD + 0.2, h: 0.28, fontFace: FONT, fontSize: 10.5, color: COL.ink2, align: 'center', margin: 0, isTextBox: true });
    return w + 2 * PAD;
}

function bullets(slide, items, x, y, w, h, size = 14) {
    slide.addText(items.map((t, i) => ({
        text: t, options: { bullet: { code: '25A0' }, breakLine: i < items.length - 1, paraSpaceAfter: 6 },
    })), { x, y, w, h, fontFace: FONT, fontSize: size, color: COL.ink, valign: 'top', margin: 0.02, isTextBox: true });
}

// 한 줄 높이 추정 (인치)
const lineH = pt => pt * 1.32 / 72;

function bulletsHeight(items, w, size = 14) {
    const perLine = Math.floor((w - 0.35) / (size * 0.55 / 72));   // 영문 1칸 폭
    let lines = 0;
    for (const t of items) lines += Math.max(1, Math.ceil(cw(t) / perLine));
    return lines * lineH(size) + items.length * 6 / 72 + 0.05;
}

// 코드 색: 안드로이드 스튜디오 기본 밝은 테마(IntelliJ Light)
const SYN = { text: '080808', kw: '0033B3', str: '067D17', num: '1750EB', com: '8C8C8C', ann: '9E880D', field: '871094', konst: '871094', decl: '00627A' };
const KW = new Set('abstract boolean break byte case catch char class continue default do double else enum extends final finally float for if implements import instanceof int interface long new null package private protected public return short static super switch this throw throws true false try var void while'.split(' '));

// 한 줄을 [from, to, 종류] 조각으로 나눔 (조각 밖은 기본 글자색)
function tokens(line) {
    const out = [];
    const re = /(\/\/.*$)|("(?:\\.|[^"\\])*")|('(?:\\.|[^'\\])')|(@\w+)|(\b\d+(?:\.\d+)?[fFdDL]?\b)|([A-Za-z_]\w*)/g;
    const isDecl = /^\s*(public|private|protected)\b/.test(line);
    let m;
    while ((m = re.exec(line))) {
        let st;
        if (m[1]) st = 'com';
        else if (m[2] || m[3]) st = 'str';
        else if (m[4]) st = 'ann';
        else if (m[5]) st = 'num';
        else {
            const id = m[6], call = /^\s*\(/.test(line.slice(re.lastIndex));
            if (KW.has(id)) st = 'kw';
            else if (/^[A-Z][A-Z0-9_]+$/.test(id)) st = 'konst';
            else if (line[m.index - 1] === '.' && !call) st = 'field';
            else if (isDecl && call) st = 'decl';
            else continue;
        }
        out.push({ from: m.index, to: re.lastIndex, st });
    }
    return out;
}

const CODE_W = pt => 0.08 * pt / 10;     // Consolas 글자 폭 (10pt 실측 0.078in)
const CODE_LH = pt => pt * 1.22 / 72;
const BOTTOM = H - 0.55;

function codeLayout(lines, w, pt) {
    const width = Math.floor((w - 0.3) / CODE_W(pt));
    return lines.map(l => ({ l, pieces: wrapPieces(l, width) }));
}
const lineCount = layout => layout.reduce((a, x) => a + x.pieces.length, 0);
const codeHeight = (lines, w, pt) => 0.33 + lineCount(codeLayout(lines, w, pt)) * CODE_LH(pt) + 0.22;

// 남은 높이에 다 들어가는 가장 큰 코드 글자 크기
function fitPt(codes, w, avail, gap = 0.2) {
    for (const pt of [13, 12.5, 12, 11.5, 11, 10.5, 10]) {
        if (codes.reduce((a, lines) => a + codeHeight(lines, w, pt) + gap, -gap) <= avail) return pt;
    }
    return 10;
}

// 파일명 꼬리표 + 색칠한 코드 상자. 높이를 돌려줌
function codeBox(slide, label, lines, x, y, w, pt) {
    const layout = codeLayout(lines, w, pt);
    slide.addText(label, { x, y, w: Math.min(w, 0.25 + cw(label) * 0.085), h: 0.28, fontFace: FONT, fontSize: 10.5, bold: true, color: COL.primary, fill: { color: COL.soft }, align: 'center', margin: 0, isTextBox: true, rectRadius: 0.05, shape: pres.shapes.ROUNDED_RECTANGLE });
    const runs = [];
    for (const { l, pieces } of layout) {
        const toks = tokens(l);
        for (const p of pieces) {
            const to = p.from + l.slice(p.from, p.to).trimEnd().length;
            const piece = [];
            if (p.indent) piece.push({ text: ' '.repeat(p.indent), options: {} });
            let at = p.from;
            for (const t of toks) {
                const a = Math.max(t.from, p.from), b = Math.min(t.to, to);
                if (a >= b) continue;
                if (a > at) piece.push({ text: l.slice(at, a), options: {} });
                piece.push({ text: l.slice(a, b), options: { color: SYN[t.st], italic: t.st === 'com' || t.st === 'konst' } });
                at = b;
            }
            if (to > at) piece.push({ text: l.slice(at, to), options: {} });
            if (!piece.length) piece.push({ text: ' ', options: {} });
            piece[piece.length - 1].options.breakLine = true;
            runs.push(...piece);
        }
    }
    delete runs[runs.length - 1].options.breakLine;
    const h = lineCount(layout) * CODE_LH(pt) + 0.22;
    slide.addText(runs, { x, y: y + 0.33, w, h, fontFace: MONO, fontSize: pt, color: SYN.text, fill: { color: COL.white }, line: { color: 'D0D4DB', width: 0.75 }, valign: 'top', margin: [5, 8, 5, 8], isTextBox: true });
    return 0.33 + h;
}

const warnings = [];

// #N 화면 슬라이드: 왼쪽 캡처, 오른쪽 설명과 코드
function screenSlide(spec) {
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '4. 사용자 인터페이스 / java 코드' });
    header(slide, '4. 사용자 인터페이스 / java 코드', spec.title);
    let x = M;
    const top = 1.5;
    for (const [file, cap] of spec.shots) {
        x += phone(slide, file, x, top, cap, spec.shots.length > 1 ? 4.9 : SH) + 0.25;   // 두 장이면 조금 작게: 코드 칸 확보
    }
    const rx = x + 0.15, rw = W - M - rx;
    let y = top;
    const bh = bulletsHeight(spec.bullets, rw);
    bullets(slide, spec.bullets, rx, y, rw, bh);
    y += bh + 0.2;
    const pt = fitPt(spec.codes.map(c => c.lines), rw, BOTTOM - y);
    for (const c of spec.codes) {
        y += codeBox(slide, c.label, c.lines, rx, y, rw, pt) + 0.2;
    }
    console.log(`${spec.title}: 코드 ${pt}pt`);
    if (y - 0.2 > BOTTOM) warnings.push(`${spec.title}: 내용이 ${(y - 0.2).toFixed(2)}in 까지 내려감`);
    if (spec.notes) slide.addNotes(spec.notes);
}

function table(slide, rows, opts) {
    slide.addTable(rows, Object.assign({ fontFace: FONT, fontSize: 12, color: COL.ink, border: { type: 'solid', pt: 0.75, color: COL.line }, valign: 'middle', margin: [4, 6, 4, 6] }, opts));
}

const headCell = t => ({ text: t, options: { bold: true, color: COL.white, fill: { color: COL.primary } } });

// ================================================================ 표지
{
    const slide = pres.addSlide({ sectionTitle: '표지' });
    slide.background = { color: COL.white };
    slide.addText('모바일프로그래밍 기말 텀 프로젝트 · 2026학년도 2학기', { x: M + 0.1, y: 1.0, w: 5.8, h: 0.4, fontFace: FONT, fontSize: 15, color: COL.primary, bold: true, margin: 0, isTextBox: true });
    slide.addText('시간표 마법사', { x: M + 0.1, y: 1.5, w: 5.8, h: 1.0, fontFace: FONT, fontSize: 44, bold: true, color: COL.ink, margin: 0, isTextBox: true });
    slide.addText('강의실 위치와 이동 시간까지 따져 시간표를 추천하는 앱 (CampusWizard)', { x: M + 0.1, y: 2.55, w: 5.6, h: 0.8, fontFace: FONT, fontSize: 17, color: COL.ink2, margin: 0, isTextBox: true });
    const info = [['과목', '모바일 프로그래밍'], ['담당 교수', COVER['담당 교수'] || ''], ['학과', COVER['학과'] || ''], ['학번', COVER['학번'] || ''], ['이름', COVER['이름'] || '']];
    table(slide, info.map(([k, v]) => [{ text: k, options: { bold: true, color: COL.ink2, fill: { color: COL.bg } } }, { text: v }]),
        { x: M + 0.1, y: 4.3, w: 5.6, colW: [1.5, 4.1], fontSize: 14, rowH: 0.44 });
    phone(slide, '00_video_start.png', 7.5, 1.1, '', 5.9);   // 시연 영상 첫 화면
}

// ================================================================ 1. 필요성 및 개요
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '1. 프로젝트 필요성 및 개요' });
    header(slide, '1. 프로젝트 필요성 및 개요', '필요성: 시간만 보는 시간표 마법사');
    bullets(slide, [
        '에브리타임 시간표 마법사는 시간이 겹치지 않는 조합만 만들어 준다',
        '강의실이 어느 건물 몇 층인지, 쉬는 시간 안에 걸어갈 수 있는지는 보지 않는다',
        '점심시간 확보, 등교일 줄이기 같은 기준은 학생이 조합을 하나씩 보며 직접 따져야 한다',
        '그래서 우리 학교 건물과 길, 점심·공강 기준을 넣은 시간표 마법사를 직접 만들었다',
    ], M, 1.5, 4.6, 4.2, 15);
    const cards = [
        ['건물 사이 이동', '강의실 사이 걷는 시간과 층 이동 시간을 계산해 우선순위에 반영한다'],
        ['사람마다 다른 기준', '조건 카드를 누른 순서가 그대로 우선순위가 된다'],
        ['점심과 공강', '추천 2는 점심 확보, 추천 3은 우주공강 줄이기를 먼저 본다'],
        ['들을 수 있는 과목 찾기', '이수구분, 학년, 트랙, 교양 영역, 요일, 학점 필터로 목록을 좁힌다'],
    ];
    slide.addText('해결하려는 문제와 이 앱의 해결', { x: 5.55, y: 1.45, w: 5.6, h: 0.35, fontFace: FONT, fontSize: 15, bold: true, color: COL.ink, margin: 0, isTextBox: true });
    cards.forEach(([t, d], i) => {
        const y = 1.95 + i * 1.38;
        slide.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 5.55, y, w: 5.64, h: 1.2, fill: { color: COL.bg }, line: { color: COL.bg }, rectRadius: 0.1 });
        slide.addShape(pres.shapes.OVAL, { x: 5.75, y: y + 0.36, w: 0.48, h: 0.48, fill: { color: COL.primary }, line: { color: COL.primary } });
        slide.addText(String(i + 1), { x: 5.75, y: y + 0.36, w: 0.48, h: 0.48, fontFace: FONT, fontSize: 16, bold: true, color: COL.white, align: 'center', valign: 'middle', margin: 0, isTextBox: true });
        slide.addText(t, { x: 6.4, y: y + 0.14, w: 4.65, h: 0.36, fontFace: FONT, fontSize: 15, bold: true, color: COL.ink, margin: 0, isTextBox: true });
        slide.addText(d, { x: 6.4, y: y + 0.5, w: 4.65, h: 0.6, fontFace: FONT, fontSize: 13, color: COL.ink2, margin: 0, valign: 'top', isTextBox: true });
    });
}
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '1. 프로젝트 필요성 및 개요' });
    header(slide, '1. 프로젝트 필요성 및 개요', '개요: 목적, 주요 사용자, 기대 효과');
    const blocks = [
        ['목적', ['과목과 분반을 담고 우선순위를 고르면 추천 시간표 3개와 요일별 이동 경로를 보여 준다', '추천 밖의 시간표도 가능한 조합 전체 목록에서 골라 볼 수 있다']],
        ['주요 사용자', ['울산대학교에서 수강신청을 준비하는 학생', '건물 이동을 줄이고 싶은 학생, 등교일을 줄이고 싶은 학생, 점심시간을 확보하고 싶은 학생']],
        ['기대 효과', ['수업 사이 이동 시간을 직접 재지 않고도 동선이 짧은 시간표를 고를 수 있다', '추천 3개와 전체 조합, 이동 경로 지도를 한 화면에서 비교하고 정한 시간표를 메인에서 매일 확인할 수 있다']],
    ];
    let y = 1.5;
    for (const [t, items] of blocks) {
        slide.addText(t, { x: M, y, w: 7.4, h: 0.36, fontFace: FONT, fontSize: 16, bold: true, color: COL.primary, margin: 0, isTextBox: true });
        const bh = bulletsHeight(items, 7.4, 14);
        bullets(slide, items, M, y + 0.42, 7.4, bh, 14);
        y += 0.42 + bh + 0.35;
    }
    let x = 8.35;
    phone(slide, '10_main_today.png', x, 1.5, '정한 시간표가 보이는 메인 화면');
}

// ================================================================ 2. 관련 앱
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '2. 관련 앱 소개' });
    header(slide, '2. 관련 앱 소개', '기존 앱의 기능과 한계');
    const apps = [
        ['에브리타임 시간표', '강의 검색, 시간표 작성, 시간이 겹치지 않는 조합을 자동으로 만드는 시간표 마법사', '우리 학교 지도와 건물 사이 동선, 점심시간, 공강 기준이 없다'],
        ['UWINS (학교 수강신청)', '개설강좌 조회, 수강신청, 신청한 시간표 확인', '분반 조합을 비교하거나 추천하지 않는다'],
        ['네이버 지도 · 카카오맵', '두 지점 사이 도보 경로와 걸리는 시간', '시간표와 연결되지 않고, 건물 안 층 이동을 모른다'],
        ['울산대 캠퍼스 길찾기 (uou-campus.site)', '학부 후배가 만든 웹사이트. 건물 사이 최소 이동 시간 안내', '시간표와 연결되지 않는다. 이 앱은 제작자의 허락을 받아 보행 길 데이터와 최소 시간 계산식을 썼다'],
    ];
    apps.forEach(([name, f, lim], i) => {
        const cx = M + (i % 2) * 5.47, cy = 1.5 + Math.floor(i / 2) * 3.05, cwid = 5.22;
        slide.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: cx, y: cy, w: cwid, h: 2.8, fill: { color: COL.bg }, line: { color: COL.bg }, rectRadius: 0.1 });
        slide.addText(name, { x: cx + 0.25, y: cy + 0.18, w: cwid - 0.5, h: 0.4, fontFace: FONT, fontSize: 16, bold: true, color: COL.ink, margin: 0, isTextBox: true });
        slide.addText([
            { text: '기능  ', options: { bold: true, color: COL.primary } }, { text: f, options: { color: COL.ink, breakLine: true } },
            { text: ' ', options: { fontSize: 6, breakLine: true } },
            { text: '한계  ', options: { bold: true, color: COL.warn } }, { text: lim, options: { color: COL.ink } },
        ], { x: cx + 0.25, y: cy + 0.7, w: cwid - 0.5, h: 1.95, fontFace: FONT, fontSize: 15, valign: 'top', margin: 0, isTextBox: true });
    });
}
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '2. 관련 앱 소개' });
    header(slide, '2. 관련 앱 소개', '차별성: 강의실 위치와 이동 시간으로 시간표를 고른다');
    const O = { text: 'O', options: { bold: true, color: COL.primary, align: 'center' } };
    const X = { text: 'X', options: { color: COL.sub, align: 'center' } };
    const S = t => ({ text: t, options: { color: COL.ink2, align: 'center' } });
    table(slide, [
        [headCell('기능'), headCell('에브리타임'), headCell('UWINS'), headCell('지도 앱'), headCell('이 앱')],
        ['분반 조합 자동 생성', O, X, X, O],
        ['강의실 사이 이동 시간 계산', X, X, S('직접 검색'), O],
        ['건물 안 층 이동 반영', X, X, X, O],
        ['점심·공강 기준 추천', X, X, X, O],
        ['요일별 이동 경로 지도', X, X, S('직접 검색'), O],
    ], { x: M, y: 1.5, w: 6.4, colW: [2.65, 1.15, 0.8, 1.0, 0.8], fontSize: 12.5, rowH: 0.5 });
    slide.addText('이 앱만의 점', { x: 7.2, y: 1.45, w: 4.2, h: 0.36, fontFace: FONT, fontSize: 16, bold: true, color: COL.primary, margin: 0, isTextBox: true });
    bullets(slide, [
        '강의실의 호관, 층, 걷는 거리로 시간표를 평가한다',
        '점수를 섞지 않고 내가 고른 순서대로 앞 기준부터 거른다. 결과가 왜 나왔는지 설명할 수 있다',
        '추천 3개, 큰 시간표, 요일별 이동 경로 지도를 한 화면에서 비교한다',
        '추천에 없는 조합도 전체 목록에서 골라 같은 화면에서 확인한다',
    ], 7.2, 1.95, 3.99, 4.6, 14);
    slide.addText('O 지원  X 지원 안 함  직접 검색: 사용자가 건물을 하나씩 찾아야 함', { x: M, y: 4.75, w: 6.1, h: 0.3, fontFace: FONT, fontSize: 10.5, color: COL.sub, margin: 0, isTextBox: true });
}

// ================================================================ 3. 개발 앱 구조
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '3. 개발 앱 구조' });
    header(slide, '3. 개발 앱 구조', '화면 구조와 실행 과정');
    slide.addImage({ path: path.join(IMG, 'flow.png'), x: M, y: 1.45, w: 10.69, h: 10.69 * 780 / 1560 * 0.98, altText: '메인에서 마법사 3단계를 거쳐 결과를 메인으로 돌려주는 흐름도' });
    const steps = [
        ['메인', '저장된 시간표, 오늘 카드, 이동 경로 지도. 없으면 시작 버튼'],
        ['1단계 과목 담기', '필터로 좁혀 과목을 담고, 분반을 펼쳐 일부만 남김'],
        ['2단계 조건 고르기', '조건 카드를 누른 순서가 우선순위'],
        ['3단계 결과', '추천 1·2·3과 전체 목록에서 비교 후 "이 시간표로 정하기"'],
    ];
    steps.forEach(([t, d], i) => {
        const x = M + i * 2.7;
        slide.addText([{ text: t, options: { bold: true, color: COL.ink, breakLine: true } }, { text: d, options: { color: COL.ink2, fontSize: 11.5 } }],
            { x, y: 6.85, w: 2.55, h: 0.9, fontFace: FONT, fontSize: 13, valign: 'top', margin: 0, isTextBox: true });
    });
}
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '3. 개발 앱 구조' });
    header(slide, '3. 개발 앱 구조', '프로그램 구조 맵: 화면 → java → layout');
    const rows = [
        ['메인 화면', 'MainActivity\nTimetableController\nRouteSection · RouteMapView', 'activity_main.xml\nview_timetable · item_course.xml\nview_route · item_route.xml'],
        ['마법사 공통', 'WizardActivity\nWizardViewModel (단계 사이 상태)', 'activity_wizard.xml'],
        ['1단계 과목 담기', 'StepCoursesFragment\nSubjectAdapter (행 3종류)', 'fragment_step_courses.xml\nsheet_filter.xml\nitem_header · item_subject · item_section'],
        ['2단계 조건 고르기', 'StepConditionFragment', 'fragment_step_condition.xml\nitem_criterion · item_rank_line.xml'],
        ['3단계 결과', 'StepResultFragment\nCandidateAdapter · MiniTimetableView', 'fragment_step_result.xml\nitem_result_tab.xml\nsheet_all_timetables.xml\nitem_candidate.xml'],
    ];
    const x0 = M, colW = [1.75, 2.85, 3.35], gap = 0.3, rowH = 0.98;
    const heads = ['화면', 'java (ui 패키지)', 'layout (res/layout)'];
    let cx = x0;
    heads.forEach((h, i) => {
        slide.addText(h, { x: cx, y: 1.42, w: colW[i], h: 0.34, fontFace: FONT, fontSize: 13, bold: true, color: COL.primary, margin: 0, isTextBox: true });
        cx += colW[i] + gap;
    });
    rows.forEach((r, j) => {
        const y = 1.82 + j * (rowH + 0.12);
        let x = x0;
        r.forEach((t, i) => {
            const isScreen = i === 0;
            slide.addText(t, { x, y, w: colW[i], h: rowH, fontFace: isScreen ? FONT : MONO, fontSize: isScreen ? 13 : 10, bold: isScreen, color: isScreen ? COL.white : COL.ink, fill: { color: isScreen ? COL.primary : COL.bg }, valign: 'middle', margin: [3, 8, 3, 8], isTextBox: true, rectRadius: 0.06, shape: pres.shapes.ROUNDED_RECTANGLE });
            if (i < 2) slide.addShape(pres.shapes.LINE, { x: x + colW[i] + 0.04, y: y + rowH / 2, w: gap - 0.08, h: 0, line: { color: COL.sub, width: 1.25, endArrowType: 'triangle' } });
            x += colW[i] + gap;
        });
    });
    // model · 데이터
    const mx = x0 + colW[0] + colW[1] + colW[2] + 2 * gap + 0.3, mw = W - M - mx;
    slide.addText('model (계산·데이터)', { x: mx, y: 1.42, w: mw, h: 0.34, fontFace: FONT, fontSize: 13, bold: true, color: COL.primary, margin: 0, isTextBox: true });
    slide.addText('Day\nCourse\nSection\nCourseCatalog\nSectionFilter\nCriterion\nTradeoff\nCandidate\nTimetableMaker\nCampus\nCampusMap\nTimetableStore', { x: mx, y: 1.82, w: mw, h: 2.6, fontFace: MONO, fontSize: 10, color: COL.ink, fill: { color: COL.soft }, valign: 'top', margin: [6, 8, 6, 8], isTextBox: true, rectRadius: 0.06, shape: pres.shapes.ROUNDED_RECTANGLE });
    slide.addText('데이터 파일', { x: mx, y: 4.6, w: mw, h: 0.34, fontFace: FONT, fontSize: 13, bold: true, color: COL.primary, margin: 0, isTextBox: true });
    slide.addText('raw/\n courses.txt\n buildings.txt\n campus_map.txt\n앱 내부 파일\n timetable.txt', { x: mx, y: 4.98, w: mw, h: 1.3, fontFace: MONO, fontSize: 10, color: COL.ink, fill: { color: COL.bg }, valign: 'top', margin: [6, 8, 6, 8], isTextBox: true, rectRadius: 0.06, shape: pres.shapes.ROUNDED_RECTANGLE });
    slide.addText('화면(ui)은 계산·데이터(model)를 쓰고, model은 화면을 모른다. 그래서 추천 계산은 화면 없이 JUnit으로 시험할 수 있다', { x: M, y: 7.35, w: 9.0, h: 0.4, fontFace: FONT, fontSize: 12, color: COL.ink2, margin: 0, isTextBox: true });
}

// ================================================================ 4. 사용자 인터페이스 / java 코드
screenSlide({
    title: '#1 시작 화면과 마법사 열기',
    shots: [['01_empty.png', '시간표가 없을 때']],
    bullets: ['시간표가 없으면 안내 문구와 "시간표 마법사" 버튼만 보인다', '버튼을 누르면 Intent로 WizardActivity를 열고, 끝나면 정한 수업 목록을 결과로 돌려받는다'],
    codes: [
        { label: 'MainActivity.java', lines: between('MainActivity.java', 'private final ActivityResultLauncher<Intent> wizard', '});') },
        { label: 'WizardActivity.java', lines: between('WizardActivity.java', 'setResult(RESULT_OK', 'finish();') },
    ],
});
screenSlide({
    title: '#2 과목 담기',
    shots: [['03_picked.png', '과목 담기'], ['04_sections.png', '분반 펼치기']],
    bullets: ['전공필수, 전공선택, 교양필수, 교양선택 헤더 아래 과목 카드가 보인다', '카드를 누르면 지금 필터에 맞는 분반이 담기고, 화살표로 펼쳐 일부만 남긴다'],
    codes: [
        { label: 'SubjectAdapter.java (BaseAdapter)', lines: [...between('SubjectAdapter.java', 'public View getView(', 'View view = convertView'), '    ...', '}'].filter(l => !l.includes('@Override')) },
        { label: 'WizardViewModel.java', lines: method('WizardViewModel.java', 'public void togglePicked(') },
    ],
});
screenSlide({
    title: '#3 필터 시트',
    shots: [['05_filter_major.png', '전공 필터'], ['05_filter_liberal.png', '교양을 켜면 영역이 나타남']],
    bullets: ['같은 조건 안에서는 하나만 맞아도, 조건끼리는 모두 맞아야 통과한다', '트랙·학년은 과목 단위로 본다. 고른 트랙의 분반이 하나라도 있으면 그 과목을 보여 준다'],
    codes: [{ label: 'SectionFilter.java', lines: method('SectionFilter.java', 'public boolean matches(Section s, List<Section> courseSections)') }],
});
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '4. 사용자 인터페이스 / java 코드' });
    header(slide, '4. 사용자 인터페이스 / java 코드', '#4 조건 고르기');
    const pw = phone(slide, '06_condition.png', M, 1.5, '조건 고르기');
    const rx = M + pw + 0.45, rw = W - M - rx;
    bullets(slide, ['조건 카드를 누른 순서대로 1, 2, 3 번호가 붙고, 다시 누르면 빠지며 뒤 순위가 당겨진다', '동선과 공강처럼 부딪히는 조건을 고르면 안내 문구가 나온다'], rx, 1.5, rw, 0.95);
    let y = 2.6;
    const cond = between('StepConditionFragment.java', 'card.setOnClickListener', '});');
    y += codeBox(slide, 'StepConditionFragment.java', cond, rx, y, rw, fitPt([cond], rw, BOTTOM - y - 0.3 - 4 * 0.42)) + 0.3;
    const O = t => ({ text: t, options: { color: COL.ink } });
    table(slide, [
        [headCell('조건'), headCell('줄이려는 것'), headCell('값 (작을수록 좋음)')],
        [{ text: '동선 우선', options: { bold: true } }, O('수업 사이 이동'), O('같은 날 이웃한 수업 사이 이동 시간(분)의 일주일 합')],
        [{ text: '공강 우선', options: { bold: true } }, O('등교 요일 수'), O('수업이 하나라도 있는 요일 수')],
        [{ text: '오후 수업 우선', options: { bold: true } }, O('12시 전 수업'), O('12:00 이전에 걸친 수업 시간(분)의 합')],
    ], { x: rx, y, w: rw, colW: [1.55, 1.75, rw - 3.3], fontSize: 12, rowH: 0.42 });
}
screenSlide({
    title: '#5 추천 결과',
    shots: [['07_result.png', '추천 1 (내 순위)'], ['08_result_lunch.png', '추천 2 (점심 확보)']],
    bullets: ['추천 1은 내 순위대로, 추천 2는 점심 확보, 추천 3은 우주공강 줄이기를 먼저 본다', '점수를 섞지 않고 앞 기준부터 가장 좋은 조합만 남긴다. 동선은 최적보다 1.5분 이내면 같은 편으로 본다'],
    codes: [{ label: 'TimetableMaker.java', lines: [...between('TimetableMaker.java', 'private static Candidate pick(', 'keep = next;'), '    }', '    ...'] }],
});
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '4. 사용자 인터페이스 / java 코드' });
    header(slide, '4. 사용자 인터페이스 / java 코드', '#6 요일별 이동 경로와 이동 시간 계산');
    const pw = phone(slide, '09_map.png', M, 1.5, '요일별 이동 경로');
    const rx = M + pw + 0.45, rw = W - M - rx;
    bullets(slide, [
        '같은 건물이면 층 이동만, 다른 건물이면 1층까지 내려가 걷고 다음 건물에서 올라간다',
        '계단은 1층에 0.5분, 엘리베이터는 1.5분으로 보고 빠른 쪽을 쓴다. 건물 사이 걷는 시간은 보행 길 데이터로 미리 계산했다',
        '지도는 Canvas로 그리고, 두 손가락으로 확대·이동한다',
    ], rx, 1.5, rw, 1.55);
    let y = 3.15;
    const campus = [...method('Campus.java', 'public double minutes(').filter(l => !l.startsWith('// shortcut') && !l.includes('@Override')), ...method('Campus.java', 'private double floorMinutes(')];
    const pt6 = fitPt([campus], rw, BOTTOM - y);
    y += codeBox(slide, 'Campus.java', campus, rx, y, rw, pt6) + 0.2;
}
screenSlide({
    title: '#7 가능한 시간표 전체 보기',
    shots: [['12_all_list.png', '전체 목록 (등교일 적은 순)'], ['13_all_chosen.png', '목록에서 고른 시간표']],
    bullets: ['추천 탭 아래 "가능한 시간표 전체 N개 보기" 버튼을 누르면 겹치지 않는 모든 조합이 미니 시간표 목록(RecyclerView)으로 나온다', '정렬 칩으로 순서를 바꾸고, 행을 누르면 위의 큰 시간표와 이동 경로가 그 조합으로 바뀐다'],
    codes: [
        { label: 'TimetableMaker.java (정렬 칩)', lines: method('TimetableMaker.java', 'public static void sort(') },
        // 행 하나: 미니 시간표 그리기, 고른 행 표시, 누르면 위 시간표를 바꿈 (글자 채우는 줄은 뺌)
        { label: 'CandidateAdapter.java (RecyclerView)', lines: (m => [m[0], ...m.slice(1, -1).filter(l => /items\.get|mini\.show|setActivated|setOnClickListener/.test(l)), m[m.length - 1]])(method('CandidateAdapter.java', 'public void onBindViewHolder(')) },
    ],
});
screenSlide({
    title: '#8 정한 시간표 (메인 화면)',
    shots: [['10_main_today.png', '오늘 카드와 시간표 (아래에 이동 경로)']],
    bullets: ['정한 시간표는 앱 내부 파일에 저장되어 다시 열어도 남는다', '요일 열 높이를 보이는 시간(분)으로 나누고, 수업 블록의 layout_weight를 수업 길이(분)로 줘서 시간표를 그린다'],
    codes: [
        { label: 'TimetableStore.java', lines: method('TimetableStore.java', 'public static void save(') },
        { label: 'TimetableController.java', lines: method('TimetableController.java', 'private View block(') },
    ],
});
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '4. 사용자 인터페이스 / java 코드' });
    header(slide, '4. 사용자 인터페이스 / java 코드', '수업에서 배운 내용 활용 (6가지)');
    const r = (a, b, c) => [{ text: a, options: { bold: true } }, b, c];
    table(slide, [
        [headCell('강의'), headCell('사용한 기술'), headCell('적용 위치와 구현 방법')],
        r('2장 위젯과 이벤트', 'EditText, TextWatcher, OnClickListener, Toast', '과목 검색창(StepCoursesFragment). 글자가 바뀔 때마다 afterTextChanged에서 목록을 다시 거른다. 카드·버튼은 OnClickListener, 안내는 Toast'),
        r('3장 레이아웃', 'LinearLayout(weight), FrameLayout, ScrollView', '시간표(view_timetable.xml, TimetableController). 요일 열 weightSum을 보이는 시간(분), 블록 layout_weight를 수업 길이(분)로 줌. 시간 숫자 위에 요일 열을 FrameLayout으로 겹침'),
        r('6장 액티비티와 인텐트', 'Intent, putExtra, 결과 받기', 'MainActivity가 WizardActivity를 열고, 마법사가 정한 수업 목록을 putExtra + setResult로 돌려줌 (#1)'),
        r('8장 리소스', 'string, selector, color state list, style', '문구는 strings.xml, 카드·탭 모양은 selector(bg_tab.xml), 탭 글자색은 color state list(tab_text.xml), 공통 모양은 themes.xml의 style'),
        r('10장 어댑터 뷰, 프래그먼트', 'ListView + BaseAdapter, Fragment', '과목 목록은 SubjectAdapter가 행 3종류(헤더·과목·분반)를 그림 (#2). 마법사 3단계는 WizardActivity가 Fragment를 바꿔 끼움'),
        r('11장 파일', 'openFileOutput, openFileInput', '정한 시간표를 앱 내부 파일 timetable.txt에 한 줄에 수업 하나씩 저장하고 읽음 (TimetableStore, #8)'),
    ], { x: M, y: 1.45, w: W - 2 * M, colW: [2.2, 3.0, W - 2 * M - 5.2], fontSize: 12.5, rowH: [0.42, 0.78, 0.92, 0.66, 0.78, 0.78, 0.66] });
    slide.addText('수업 밖에서 쓴 것: BottomSheetDialog·Chip(필터 시트, 전체 목록), RecyclerView(전체 목록), ViewModel(단계 사이 상태), Canvas 커스텀 View(지도, 미니 시간표), ScaleGestureDetector(확대), 다익스트라 최단 경로(CampusMap)', { x: M, y: 7.05, w: W - 2 * M, h: 0.6, fontFace: FONT, fontSize: 11.5, color: COL.ink2, margin: 0, valign: 'top', isTextBox: true });
}

// ================================================================ 5. 진행 후기
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '5. 프로젝트 진행 후기' });
    header(slide, '5. 프로젝트 진행 후기', 'AI 도구, 만족도, 역할 구분, 코드 검증');
    const qs = [
        ['사용한 AI 도구는 무엇인가?', ['Claude Code (Anthropic Claude)', '필요한 기능이나 막힌 부분을 말하면 AI가 선택지를 제안하거나 코드를 작성했다']],
        ['팀 파트너로 만족했는가?', ['대체로 만족한다. 정한 방향을 구현해 주고, 점심·공강 순서처럼 내가 놓친 선택지를 되물어 줘서 도움이 됐다', '에브리타임 불러오기처럼 만든 뒤에야 쓸 수 없다고 판단한 기능이 있었다. 이후에는 구현 전에 쓸 수 있는지부터 확인한다']],
        ['AI 역할과 나의 역할은 어떻게 나눴는가?', ['나: 주제·기능·화면 흐름·추천 기준 정하기, 선택지 고르기, 결과 확인과 수정 요청, 에뮬레이터 실행 확인', 'AI: 구현 방법 제안, 코드 작성·수정, 단위 테스트 작성, 코드 리뷰, 문서 초안']],
        ['AI가 만든 코드는 제대로 검증했는가?', ['JUnit 단위 테스트 57개 통과 (필터 규칙, 추천 로직, 데이터 읽기 포함)', '에뮬레이터에서 과목 담기, 필터, 조건, 결과, 메인, 앱 재실행까지 확인. Lint 검사 통과']],
    ];
    qs.forEach(([q, a], i) => {
        const x = M + (i % 2) * 5.47, y = 1.45 + Math.floor(i / 2) * 3.12, w = 5.22;
        slide.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y, w, h: 2.92, fill: { color: COL.bg }, line: { color: COL.bg }, rectRadius: 0.1 });
        slide.addText('Q. ' + q, { x: x + 0.22, y: y + 0.16, w: w - 0.44, h: 0.4, fontFace: FONT, fontSize: 14.5, bold: true, color: COL.primary, margin: 0, isTextBox: true });
        bullets(slide, a, x + 0.22, y + 0.66, w - 0.44, 2.15, 14.5);
    });
}
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '5. 프로젝트 진행 후기' });
    header(slide, '5. 프로젝트 진행 후기', '진행 과정별 AI 참여 여부');
    const mark = (m) => ({ text: m, options: { bold: true, align: 'center', fontSize: 16, color: m === 'X' ? COL.sub : COL.primary } });
    table(slide, [
        [headCell('진행 단계'), headCell('나'), headCell('AI'), headCell('AI 참여')],
        [{ text: '주제 선정, 기능 기획', options: { bold: true } }, '주제, 필요한 기능, 추천 기준을 정함', '-', mark('X')],
        [{ text: '화면 흐름 설계', options: { bold: true } }, '3단계 흐름과 화면 구성을 정하고 후보 중에서 고름', '화면 구성 후보와 선택지를 제안함', mark('△')],
        [{ text: '구현', options: { bold: true } }, '결과를 실행해 보고 수정을 요청함', '구현 방법 제안, 코드 작성·수정', mark('O')],
        [{ text: '테스트, 검증', options: { bold: true } }, '에뮬레이터에서 기능을 하나씩 확인함', '단위 테스트 작성, 코드 리뷰', mark('O')],
        [{ text: '보고서', options: { bold: true } }, '내용을 확인하고 고칠 곳을 요청함', '문서 초안 작성', mark('O')],
    ], { x: M, y: 1.5, w: W - 2 * M, colW: [2.4, 3.9, 3.39, 1.0], fontSize: 13, rowH: 0.62 });
    slide.addText('O 참여  △ 일부 참여(제안만)  X 참여하지 않음', { x: M, y: 5.45, w: 7, h: 0.3, fontFace: FONT, fontSize: 11, color: COL.sub, margin: 0, isTextBox: true });
}
{
    const slide = pres.addSlide({ masterName: 'CONTENT', sectionTitle: '5. 프로젝트 진행 후기' });
    header(slide, '5. 프로젝트 진행 후기', 'AI 활용 사례');
    const cases = [
        ['추천 2·3', '점심 확보와 우주공강 줄이기를 추천 2, 3의 기준으로 넣기로 했다. 구현해 줘.', '순서(앞/뒤), 2단계 카드 노출 여부, 수업 있는 날 기준인지 되물었다.', '점심/공강을 먼저 보고 내 순위는 그다음. 2단계 카드에는 넣지 않았다.'],
        ['학점·교양', '수업 데이터에 학점을 넣고 총 학점을 보여 주기로 했다. 구현해 줘.', 'Section에 학점을 추가하고 전공/교양 탭으로 나누자고 제안했다.', '과목 카드에 학점, 위쪽에 총·전공·교양 학점을 표시했다.'],
        ['에타 불러오기', '에브리타임 링크 불러오기가 안 된다. 원인이 뭐야?', '서버는 정상이고 링크 형식을 인식하지 못한 것이 원인이라고 설명했다.', '인식을 고쳤다. 분반 후보로 쓸 수 없어 기능은 뺐다.'],
        ['결과 화면', '추천 밑 설명은 빼고 추천 1~3 버튼을 카드 모양으로 바꾸기로 했다. 수정해 줘.', '설명 줄을 지우고 탭을 "추천 N + 이름" 카드로 바꿨다.', '작은 설명 없이 큰 탭과 한 줄 요약만 남겼다.'],
        ['코드 리뷰', '과제 조건에 맞는지, 하드코딩이나 중복이 있는지 리뷰해 줘.', '화면 회전 시 시간표 소실, 저장 안 됨, 순서에 기대는 코드를 지적했다.', '세로 고정, 파일 저장을 추가했다.'],
        ['메인 화면', '메인 화면이 휑하다. 어떻게 바꾸면 좋을까?', '오늘 카드, 주간 요약, 메뉴 등 후보를 제시했다.', '오늘 카드, 앱 제목, 이동 경로 지도를 직접 골랐다.'],
    ];
    cases.forEach(([t, q, a, r], i) => {
        const w = 3.48, h = 2.95, x = M + (i % 3) * (w + 0.125), y = 1.45 + Math.floor(i / 3) * (h + 0.2);
        slide.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y, w, h, fill: { color: COL.bg }, line: { color: COL.bg }, rectRadius: 0.1 });
        slide.addText(t, { x: x + 0.18, y: y + 0.12, w: w - 0.36, h: 0.34, fontFace: FONT, fontSize: 14, bold: true, color: COL.ink, margin: 0, isTextBox: true });
        slide.addText([
            { text: '나  ', options: { bold: true, color: COL.primary } }, { text: q, options: { breakLine: true } },
            { text: 'AI  ', options: { bold: true, color: COL.ink2 } }, { text: a, options: { breakLine: true } },
            { text: '반영  ', options: { bold: true, color: COL.warn } }, { text: r },
        ], { x: x + 0.18, y: y + 0.52, w: w - 0.36, h: h - 0.62, fontFace: FONT, fontSize: 13, color: COL.ink, valign: 'top', margin: 0, paraSpaceAfter: 8, isTextBox: true });
    });
}

pres.writeFile({ fileName: OUT }).then(async f => {
    // pptxgenjs 는 한 문단 안 글자 조각마다 <a:pPr> 를 또 넣음 (문단에 하나만 있어야 함, PowerPoint 가 색을 빠뜨림): 조각 뒤의 것을 지움
    const zip = await JSZip.loadAsync(fs.readFileSync(OUT));
    for (const name of Object.keys(zip.files).filter(n => /^ppt\/slides\/slide\d+\.xml$/.test(n))) {
        const xml = await zip.file(name).async('string');
        zip.file(name, xml.replace(/(<\/a:r>)<a:pPr[^>]*?(?:\/>|>[\s\S]*?<\/a:pPr>)/g, '$1'));
    }
    for (const n of Object.keys(zip.files)) if (zip.files[n].dir) delete zip.files[n];   // 폴더 항목은 클라우드에서 열기 실패 원인 (파일은 그대로)
    fs.writeFileSync(OUT, await zip.generateAsync({ type: 'nodebuffer', compression: 'DEFLATE' }));
    console.log('saved', f, 'slides', pres.slides.length);
    for (const w of warnings) console.log('WARN', w);
});
