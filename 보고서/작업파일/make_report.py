# 프로젝트 보고서(.docx) 만들기 - 울산대학교 레포트 표지 템플릿을 바탕으로 본문을 이어 붙임
# 순서: 1) python 보고서/작업파일/make_diagrams.py   (구조도 그림)
#       2) python 보고서/작업파일/make_report.py     -> 보고서/CampusWizard_보고서.docx
# 화면 캡처는 보고서/작업파일/shots/ (새 앱, 에뮬레이터에서 찍음), 그림은 img/
# 코드 발췌는 실제 소스 파일에서 그때그때 읽어 오므로, 코드를 고친 뒤 다시 실행하면 보고서도 맞춰짐
# 표지에 들어갈 학과·학번·담당 교수는 아래 COVER 에 적으면 됨 (비워 두면 표지에 빈칸으로 남음)
import os
import re

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
SRC = os.path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'changhwan', 'campuswizard')
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res')
IMG = os.path.join(HERE, 'img')
SHOTS = os.path.join(HERE, 'shots')


def img_path(name):
    p = os.path.join(SHOTS, name)
    return p if os.path.exists(p) else os.path.join(IMG, name)

TEMPLATE = os.path.join(os.path.dirname(HERE), '울산대학교_레포트_표지_2026.docx')
OUT = os.path.join(os.path.dirname(HERE), 'CampusWizard_보고서.docx')

# ---------------- 표지 ----------------
COVER = {
    'title': '장소 기반 시간표 마법사',
    'subtitle': 'CampusWizard : 강의실 위치와 이동 시간을 반영해 시간표를 추천하는 안드로이드 앱',
    '과목명': '모바일 프로그래밍',
    '담당 교수': '',
    '학과': '',
    '학번': '',
    '이름': '전창환',
    '제출일': '2026.  12.     .',
}

# 학번·학과·담당 교수는 공개 저장소에 올리지 않으려고 gitignore 된 cover.json 에서 읽음 ({"학번": "...", "학과": "...", "담당 교수": "..."})
_cover_file = os.path.join(HERE, 'cover.json')
if os.path.exists(_cover_file):
    import json
    with open(_cover_file, encoding='utf-8') as f:
        COVER.update(json.load(f))

BODY_FONT = '맑은 고딕'
CODE_FONT = 'Consolas'
GREEN = RGBColor(0x00, 0xA6, 0x63)
DARK = RGBColor(0x00, 0x7A, 0x4A)
INK = RGBColor(0x1A, 0x1A, 0x1A)
SUB = RGBColor(0x5A, 0x68, 0x60)
CONTENT_W = 16.0  # cm (A4 21cm - 좌우 여백 2.5cm x 2)

doc = Document(TEMPLATE)


# ---------------- 서식 ----------------
def set_font(run, name=BODY_FONT, size=None, bold=None, color=None):
    run.font.name = name
    rpr = run._element.get_or_add_rPr()
    fonts = rpr.find(qn('w:rFonts'))
    if fonts is None:
        fonts = OxmlElement('w:rFonts')
        rpr.append(fonts)
    for attr in ('w:ascii', 'w:hAnsi', 'w:cs'):
        fonts.set(qn(attr), name)
    fonts.set(qn('w:eastAsia'), BODY_FONT)
    if size:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if color is not None:
        run.font.color.rgb = color


normal = doc.styles['Normal']
normal.font.name = BODY_FONT
normal.font.size = Pt(9.5)
normal.paragraph_format.space_after = Pt(3)
normal.paragraph_format.line_spacing = 1.25


def style_heading(level, size, color, before, after, border=False):
    st = doc.styles['Heading %d' % level]
    st.font.name = BODY_FONT
    st.font.size = Pt(size)
    st.font.bold = True
    st.font.color.rgb = color
    rpr = st.element.get_or_add_rPr()
    rf = rpr.find(qn('w:rFonts'))
    if rf is None:
        rf = OxmlElement('w:rFonts')
        rpr.append(rf)
    for attr in ('w:ascii', 'w:hAnsi', 'w:eastAsia', 'w:cs'):
        rf.set(qn(attr), BODY_FONT)
    st.paragraph_format.space_before = Pt(before)
    st.paragraph_format.space_after = Pt(after)
    st.paragraph_format.keep_with_next = True
    if border:
        ppr = st.element.get_or_add_pPr()
        bdr = OxmlElement('w:pBdr')
        b = OxmlElement('w:bottom')
        b.set(qn('w:val'), 'single')
        b.set(qn('w:sz'), '8')
        b.set(qn('w:space'), '2')
        b.set(qn('w:color'), '00A663')
        bdr.append(b)
        ppr.append(bdr)


style_heading(1, 15, DARK, 6, 6, border=True)
style_heading(2, 11, INK, 9, 3)
style_heading(3, 10, DARK, 6, 2)


def shade(cell, color):
    tcPr = cell._element.get_or_add_tcPr()
    shd = OxmlElement('w:shd')
    shd.set(qn('w:val'), 'clear')
    shd.set(qn('w:color'), 'auto')
    shd.set(qn('w:fill'), color)
    tcPr.append(shd)


def cell_margins(cell, top=50, bottom=50, left=90, right=90):
    tcPr = cell._element.get_or_add_tcPr()
    mar = OxmlElement('w:tcMar')
    for k, v in (('top', top), ('bottom', bottom), ('start', left), ('end', right)):
        el = OxmlElement('w:' + k)
        el.set(qn('w:w'), str(v))
        el.set(qn('w:type'), 'dxa')
        mar.append(el)
    tcPr.append(mar)


def borders(table, color='B8C4BD', sz='4', outer='00A663', outer_sz='8', inner=True, vertical=False):
    tblPr = table._element.tblPr
    b = OxmlElement('w:tblBorders')
    spec = [('top', outer, outer_sz), ('bottom', outer, outer_sz), ('left', 'nil', None), ('right', 'nil', None),
            ('insideH', color if inner else 'nil', sz), ('insideV', color if vertical else 'nil', sz)]
    for name, col, size in spec:
        el = OxmlElement('w:' + name)
        if col == 'nil':
            el.set(qn('w:val'), 'nil')
        else:
            el.set(qn('w:val'), 'single')
            el.set(qn('w:sz'), size)
            el.set(qn('w:color'), col)
        b.append(el)
    tblPr.append(b)


def keep_row_together(row):
    trPr = row._tr.get_or_add_trPr()
    trPr.append(OxmlElement('w:cantSplit'))


def keep_table_together(t):
    # 작은 표는 쪽 경계에서 갈라지지 않게 (마지막 줄만 빼고 다음 줄과 붙임)
    for row in t.rows[:-1]:
        for c in row.cells:
            for p in c.paragraphs:
                p.paragraph_format.keep_with_next = True


def set_col_widths(table, widths_cm):
    table.autofit = False
    for row in table.rows:
        for i, w in enumerate(widths_cm):
            row.cells[i].width = Cm(w)


def add_rich(p, text, size=None, color=None):
    # **굵게** 와 `코드` 표시를 지원
    for part in re.split(r'(\*\*[^*]+\*\*|`[^`]+`)', text):
        if not part:
            continue
        if part.startswith('**'):
            set_font(p.add_run(part[2:-2]), size=size, bold=True, color=color)
        elif part.startswith('`'):
            set_font(p.add_run(part[1:-1]), name=CODE_FONT, size=(size or 9.5) - 0.5, color=DARK)
        else:
            set_font(p.add_run(part), size=size, color=color)


def h1(text, new_page=False):
    p = doc.add_heading(text, level=1)
    p.paragraph_format.page_break_before = new_page


def h2(text):
    doc.add_heading(text, level=2)


def para(text, size=None, color=None, align=None, after=None):
    p = doc.add_paragraph()
    add_rich(p, text, size=size, color=color)
    if align == 'center':
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    if after is not None:
        p.paragraph_format.space_after = Pt(after)
    return p


def bullets(items, size=None):
    for it in items:
        p = doc.add_paragraph()
        p.paragraph_format.left_indent = Cm(0.55)
        p.paragraph_format.first_line_indent = Cm(-0.4)
        p.paragraph_format.space_after = Pt(1.5)
        set_font(p.add_run('•  '), color=GREEN, bold=True, size=size)
        add_rich(p, it, size=size)


def spacer(pt=2):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.0
    for r in p.runs:
        r.font.size = Pt(pt)
    p.paragraph_format.space_before = Pt(0)
    pPr = p._element.get_or_add_pPr()
    rpr = OxmlElement('w:rPr')
    sz = OxmlElement('w:sz')
    sz.set(qn('w:val'), str(int(pt * 2)))
    rpr.append(sz)
    pPr.append(rpr)


def table(header, rows, widths, size=8.5, align_center_cols=()):
    t = doc.add_table(rows=1 + len(rows), cols=len(header))
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    borders(t)
    for i, h in enumerate(header):
        c = t.rows[0].cells[i]
        c.text = ''
        p = c.paragraphs[0]
        p.paragraph_format.space_after = Pt(0)
        add_rich(p, '**' + h + '**' if h else '', size=size, color=DARK)
        shade(c, 'EAF6EF')
        cell_margins(c)
    for r, row in enumerate(rows):
        for i, val in enumerate(row):
            c = t.rows[r + 1].cells[i]
            c.text = ''
            for k, ln in enumerate(str(val).split('\n')):
                p = c.paragraphs[0] if k == 0 else c.add_paragraph()
                p.paragraph_format.space_after = Pt(0)
                p.paragraph_format.line_spacing = 1.12
                if i in align_center_cols:
                    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                add_rich(p, ln, size=size)
            cell_margins(c)
    set_col_widths(t, widths)
    for r in t.rows:
        keep_row_together(r)
    if len(rows) <= 7:
        keep_table_together(t)
    spacer(3)
    return t


def code(lines, title=None, size=7.5):
    if title:
        p = doc.add_paragraph()
        set_font(p.add_run(title), size=8, bold=True, color=SUB)
        p.paragraph_format.space_after = Pt(1)
        p.paragraph_format.keep_with_next = True
    t = doc.add_table(rows=1, cols=1)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    c = t.rows[0].cells[0]
    shade(c, 'F4F7F5')
    cell_margins(c, 60, 60, 120, 120)
    tblPr = t._element.tblPr
    b = OxmlElement('w:tblBorders')
    for name in ('top', 'left', 'bottom', 'right'):
        el = OxmlElement('w:' + name)
        el.set(qn('w:val'), 'single')
        el.set(qn('w:sz'), '4')
        el.set(qn('w:color'), 'B8C4BD')
        b.append(el)
    tblPr.append(b)
    c.text = ''
    for k, ln in enumerate(lines):
        p = c.paragraphs[0] if k == 0 else c.add_paragraph()
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = 1.0
        set_font(p.add_run(ln.replace('\t', '    ') if ln else ' '), name=CODE_FONT, size=size, color=INK)
    set_col_widths(t, [CONTENT_W])
    keep_row_together(t.rows[0])
    spacer(3)


def images(items, width_cm=5.0):
    """items: [(파일이름, 설명), ...] 를 한 줄에 나란히"""
    t = doc.add_table(rows=2, cols=len(items))
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, (name, cap) in enumerate(items):
        c = t.rows[0].cells[i]
        c.text = ''
        p = c.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_after = Pt(0)
        p.add_run().add_picture(img_path(name), width=Cm(width_cm))
        c2 = t.rows[1].cells[i]
        c2.text = ''
        p2 = c2.paragraphs[0]
        p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p2.paragraph_format.space_after = Pt(0)
        add_rich(p2, cap, size=8, color=SUB)
    set_col_widths(t, [CONTENT_W / len(items)] * len(items))
    spacer(3)


def side_by_side(name, caption, items, width_cm=5.0):
    """왼쪽에 캡처 한 장, 오른쪽에 설명 목록"""
    t = doc.add_table(rows=1, cols=2)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    left, right = t.rows[0].cells
    left.text = ''
    p = left.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(0)
    p.add_run().add_picture(img_path(name), width=Cm(width_cm))
    cp = left.add_paragraph()
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cp.paragraph_format.space_after = Pt(0)
    add_rich(cp, caption, size=8, color=SUB)
    right.text = ''
    for k, it in enumerate(items):
        q = right.paragraphs[0] if k == 0 else right.add_paragraph()
        q.paragraph_format.left_indent = Cm(0.5)
        q.paragraph_format.first_line_indent = Cm(-0.4)
        q.paragraph_format.space_after = Pt(3)
        set_font(q.add_run('•  '), color=GREEN, bold=True)
        add_rich(q, it)
        cell_margins(right, 0, 0, 160, 0)
    set_col_widths(t, [width_cm + 0.5, CONTENT_W - width_cm - 0.5])
    keep_row_together(t.rows[0])
    spacer(3)


def figure(name, caption, width_cm=CONTENT_W):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(0)
    p.add_run().add_picture(img_path(name), width=Cm(width_cm))
    c = doc.add_paragraph()
    c.alignment = WD_ALIGN_PARAGRAPH.CENTER
    add_rich(c, caption, size=8, color=SUB)


# ---------------- 소스 코드 발췌 ----------------
def read(path):
    with open(path, encoding='utf-8') as f:
        return f.read().split('\n')


def src_path(file):
    # 소스는 model(계산·데이터)과 ui(화면) 패키지 폴더에 나뉘어 있음
    for sub in ('', 'model', 'ui'):
        q = os.path.join(SRC, sub, file)
        if os.path.exists(q):
            return q
    return os.path.join(SRC, file)


def dedent(chunk):
    indent = min(len(l) - len(l.lstrip()) for l in chunk if l.strip())
    return [l[indent:] for l in chunk]


def method(file, signature, max_lines=None):
    """signature 가 있는 줄부터 중괄호가 닫힐 때까지 (바로 위 주석 포함)"""
    lines = read(src_path(file))
    start = next(i for i, l in enumerate(lines) if signature in l)
    while start > 0 and lines[start - 1].strip().startswith('//'):
        start -= 1
    depth, end, opened = 0, start, False
    for i in range(start, len(lines)):
        depth += lines[i].count('{') - lines[i].count('}')
        opened = opened or '{' in lines[i]
        if opened and depth <= 0:
            end = i
            break
    chunk = dedent(lines[start:end + 1])
    if max_lines and len(chunk) > max_lines:
        chunk = chunk[:max_lines - 1] + ['    ...']
    return chunk


def lines_between(file, start_marker, end_marker, max_lines=None):
    lines = read(src_path(file))
    s = next(i for i, l in enumerate(lines) if start_marker in l)
    e = next(i for i in range(s + 1, len(lines)) if end_marker in lines[i])
    chunk = dedent(lines[s:e + 1])
    if max_lines and len(chunk) > max_lines:
        chunk = chunk[:max_lines - 1] + ['...']
    return chunk



# =====================================================================
# 표지: 템플릿의 제목·표 칸을 그대로 채움
# =====================================================================
def fill_cover():
    ps = doc.paragraphs
    for idx, key in ((2, 'title'), (3, 'subtitle')):
        ps[idx].runs[0].text = COVER[key]
    ps[3].runs[0].font.size = Pt(10)
    for r in doc.tables[0].rows:
        key = r.cells[0].text.strip()
        val = COVER.get(key)
        if val is None:
            continue
        p = r.cells[1].paragraphs[0]
        if p.runs:
            p.runs[0].text = val
        elif val:
            run = p.add_run(val)
            run.font.size = Pt(10.5)
            run.font.color.rgb = RGBColor(0x33, 0x33, 0x33)


fill_cover()
# 표지 뒤의 빈 문단은 쓰지 않음 (빈 쪽이 생기지 않게)
for p in list(doc.paragraphs)[-1:]:
    if not p.text.strip():
        p._element.getparent().remove(p._element)

# =====================================================================
# 1. 프로젝트 필요성 및 개요
# =====================================================================
h1('1. 프로젝트 필요성 및 개요', new_page=True)
h2('1.1 개발 이유와 필요성')
para('수강신청 전에 많은 학생이 에브리타임의 시간표 마법사로 시간이 겹치지 않는 조합을 미리 만들어 봅니다. '
     '그런데 이 방식은 **시간만** 봅니다. 울산대 캠퍼스는 건물이 40개가 넘어서 연강인데 서로 먼 건물이거나, 엘리베이터가 없는 건물의 높은 층으로 '
     '올라가야 하는 시간표가 생깁니다. 시간만 보는 방식으로는 이런 조합을 미리 거르지 못해 시간표를 확정한 뒤에야 불편을 알게 됩니다. 그래서 **강의실이 있는 호관과 층, 걷는 거리까지 따져서 '
     '이동이 편한 시간표를 추천하는 앱**을 만들었습니다.')
h2('1.2 앱의 목적과 주요 사용자')
bullets(['**목적**: 듣고 싶은 과목과 분반 후보를 담고 우선순위를 고르면, 시간이 겹치지 않는 모든 조합 중에서 **추천 시간표 3개**를 만들어 큰 시간표와 이동 경로 지도로 보여 줍니다.',
         '**주요 사용자**: 울산대에서 수강신청을 준비하는 학생. 특히 건물 사이 이동을 줄이고 싶거나, 등교하는 날을 줄이고 싶거나, 점심시간을 확보하고 싶은 학생.'])
h2('1.3 해결하려는 문제와 기대 효과')
table(['기존 방식의 문제', '이 앱의 해결', '기대 효과'], [
    ['시간만 보고 조합을 만듦', '강의실 사이 걷는 시간 + 층 이동 시간을 계산해 우선순위에 반영', '이동이 적은 시간표를 1순위로 추천'],
    ['건물 안 층 이동을 모름', '강의실 번호 7-615 → 7호관 6층으로 읽고, 엘리베이터가 없으면 계단 시간으로 계산', '높은 층 연강이 뒤로 밀림'],
    ['내가 중요하게 보는 기준을 반영하기 어려움', '"덜 걷기 / 덜 등교 / 아침 피하기" 카드를 누른 순서가 우선순위', '사람마다 다른 기준에 맞는 추천'],
    ['점심·공강 같은 생활 요소를 못 봄', '추천 2는 점심 확보, 추천 3은 우주공강 줄이기를 먼저 적용', '한 번에 성격이 다른 시간표 3개 비교'],
], [4.3, 7.0, 4.7])

# =====================================================================
# 2. 관련 앱 소개
# =====================================================================
h1('2. 관련 앱 소개와 차별성')
table(['관련 앱·서비스', '주요 기능과 특징', '한계 (이 앱과의 차이)'], [
    ['에브리타임 시간표', '개설 강의 검색, 시간표 작성, 시간표 마법사(조건에 맞는 조합 자동 생성), 공유', '강의실 위치·이동 거리를 반영하지 않음. 시간이 같으면 먼 조합과 가까운 조합을 구분하지 못함'],
    ['UWIN (학교 수강신청)', '수강신청, 강의시간 조회, 신청한 시간표 확인', '신청 후 확인하는 용도. 여러 분반 조합을 비교·추천하지 않음'],
    ['지도 앱 (네이버 지도, 카카오맵)', '두 지점 사이 도보 경로와 시간', '시간표와 연결되지 않아 강의실 쌍마다 직접 검색. 건물 안 층 이동·엘리베이터를 모름'],
    ['울산대 캠퍼스 길찾기 (uou-campus.site)', '캠퍼스 두 건물 사이의 최소 시간·지름길 안내 (보행로·계단 반영)', '시간표와 연결되지 않음. **이 앱은 이 사이트의 보행 길 데이터와 최소 시간 계산식을 사용**'],
], [3.6, 6.2, 6.2])
table(['기능', '에타 시간표', 'UWIN', '지도 앱', '이 앱'], [
    ['분반 조합 자동 생성', 'O', 'X', 'X', 'O (겹침 제외 + 재귀 탐색)'],
    ['우선순위 직접 선택', '일부', 'X', 'X', 'O (누른 순서대로 거르기)'],
    ['강의실 사이 이동 시간', 'X', 'X', '하나씩 검색', 'O (걷기 + 층 이동)'],
    ['점심·우주공강 기준 추천', 'X', 'X', 'X', 'O (추천 2, 3)'],
    ['요일별 이동 경로 지도', 'X', 'X', '하나씩 검색', 'O (캠퍼스 지도 위에 경로)'],
], [4.3, 2.3, 1.9, 2.5, 5.0], align_center_cols=(1, 2, 3))
para('**차별점**: ① 시간뿐 아니라 **강의실 위치(호관·층)와 걷는 거리**로 시간표를 평가한다. ② 점수를 섞지 않고 **내가 고른 순서대로 앞 기준부터 거르는 방식**이라 결과가 왜 그렇게 나왔는지 설명할 수 있다. '
     '③ 결과를 추천 3개·큰 시간표·**요일별 동선 지도**로 한 화면에서 비교한다.')

# =====================================================================
# 3. 개발 앱의 구조와 실행 과정
# =====================================================================
h1('3. 개발 앱의 구조와 실행 과정')
h2('3.1 개발 환경')
table(['항목', '내용'], [
    ['개발 도구·언어', 'Android Studio, Java(화면 로직·계산), XML(레이아웃·리소스)'],
    ['SDK', 'minSdk 35, targetSdk 36  /  실행 확인: 에뮬레이터(1080×2400)'],
    ['실행 방법', '압축을 풀고 Android Studio에서 `CampusWizard` 폴더를 열어 Android 15(API 35) 이상 에뮬레이터에서 Run(▶). 단위 테스트는 `gradlew testDebugUnitTest`'],
    ['라이브러리', 'AppCompat, Material Components(버튼), AndroidX Fragment·Lifecycle(ViewModel)'],
    ['외부 데이터', 'OpenStreetMap(건물·길·녹지 모양), 울산대 캠퍼스 길찾기(uou-campus.site)의 보행 길·최소 시간 계산식, UWINS 개설강좌 표'],
], [3.4, 12.6])
h2('3.2 화면 흐름과 사용 순서')
figure('flow.png', '그림 1. 앱 실행 과정: 메인에서 마법사 3단계를 거쳐 결과를 메인으로 돌려준다', width_cm=14.5)
bullets(['**메인**: 저장된 시간표를 큰 시간표와 오늘 카드, 이동 경로 지도로 보여 준다. 시간표가 없으면 "시간표 마법사" 버튼만 보인다.',
         '**① 과목 담기**: 2026-2학기 개설강좌를 전공/교양 탭으로 보고 과목을 담는다. 담은 과목은 분반을 펼쳐 일부만 남길 수 있고, 위쪽에 총 학점이 표시된다.',
         '**② 조건 고르기**: 원하는 시간표 문장 카드를 **누른 순서가 우선순위**가 된다. 서로 부딪히는 조건을 고르면 안내가 나온다.',
         '**③ 결과**: 추천 1·2·3 탭을 눌러 큰 시간표와 요일별 이동 경로 지도를 비교하고, "이 시간표로 정하기"를 누르면 메인에 저장된다.'])
h2('3.3 패키지·클래스 구조')
figure('classes.png', '그림 2. 구조도: 화면(ui)은 계산·데이터(model)를 불러 쓰고, model은 화면을 모른다', width_cm=15.5)
para('계산과 데이터 처리(`model`)는 안드로이드 화면과 분리해서 JUnit 단위 테스트 31개로 확인했다. '
     '화면(`ui`)은 액티비티 2개(`MainActivity`, `WizardActivity`)와 단계별 Fragment 3개, 어댑터와 지도 View로 나눴다. '
     '단계 사이에서 공유하는 상태(담은 과목, 우선순위, 추천 결과)는 `WizardViewModel`에 둔다.')
h2('3.4 데이터 형식')
table(['데이터', '형식', '설명'], [
    ['개설강좌 `res/raw/courses.txt`', '탭으로 나눈 한 줄 = 분반 하나\n(이수구분, 과목번호, 과목명, 분반, 학년, 과정, 학점, 강의시간, 교수, 강의실)', 'UWINS 강의시간 조회 표를 붙여넣은 것. `월3,수1,2` 같은 교시 표기를 `CourseCatalog`가 시각으로 바꾼다 (1교시 = 09:00, 60분)'],
    ['건물 표 `buildings.txt`', '호관, x, y, 엘리베이터 여부, 다른 건물까지 걷는 시간(초)과 거리(m)', '40개 건물. 엘리베이터는 1·19호관만 확인되어 있고 나머지는 계단으로 계산'],
    ['지도 `campus_map.txt`', '건물·길·녹지의 점과 선', 'OpenStreetMap 데이터를 앱에 내장. 지도와 최단 경로(다익스트라)에 사용'],
    ['저장 `timetable.txt` (앱 내부 파일)', '탭으로 나눈 한 줄 = 수업 한 칸(과목명, 강의실, 요일, 시작, 끝)', '정한 시간표를 저장해 앱을 다시 켜도 유지'],
], [3.8, 6.2, 6.0])

# =====================================================================
# 4. 주요 기능 및 UI
# =====================================================================
h1('4. 주요 기능 및 UI')
h2('4.1 메인 화면: 저장된 시간표, 오늘 카드, 이동 경로')
images([('01_empty.png', '시간표가 없을 때'), ('10_main_today.png', '오늘 카드와 시간표'), ('11_main_map.png', '아래로 스크롤: 이동 경로')], width_cm=4.9)
bullets(['시간표가 없으면 앱 아이콘과 "시간표를 만들어 볼까요?"만 보여 주고, 시간표가 있으면 위에서부터 **오늘 카드 → 시간표 → 이동 경로 지도** 순서로 이어진다.',
         '오늘 요일 열을 연보라로 강조하고, 오늘 수업을 시각순으로 카드에 적는다. 주말이거나 수업이 없으면 "오늘은 수업이 없어요"가 나온다.',
         '지도는 3단계 결과 화면과 같은 `RouteSection`을 써서 요일 칩을 누르면 그 요일의 경로와 구간별 이동 목록이 바뀐다.'])
code(method('MainActivity.java', 'private void refresh()'), '핵심 코드 1. MainActivity.refresh: 오늘 카드·시간표·지도를 한 번에 갱신', size=7)
code(method('TimetableStore.java', 'public static void save(') + [''] + method('TimetableStore.java', 'public static List<Course> load('),
     '핵심 코드 2. TimetableStore: 정한 시간표를 앱 내부 파일에 저장·복원 (openFileOutput / openFileInput)', size=7)

h2('4.2 1단계 과목 담기')
side_by_side('03_picked.png', '과목 담기 (총 12학점)', [
    '**학기·학점 표시**: 위쪽에 2026-2학기와 "총 12학점 · 전공 12 · 교양 0 · 과목 4개"를 보여 준다. 학점은 개설강좌 표의 학점 열에서 읽는다.',
    '**과목 카드**: 누르면 모든 분반이 담기고(보라 테두리 + 체크), 다시 누르면 빠진다. 오른쪽 화살표로 분반을 펼쳐 필요 없는 분반만 뺄 수 있다.',
    '**검색·탭**: 과목명 검색(`TextWatcher`)과 전공/교양 탭으로 목록을 좁힌다.',
    '담은 분반이 하나도 안 남으면 과목도 자동으로 빠진다.'], width_cm=5.4)
images([('04_sections.png', '분반 펼치기'), ('05_liberal.png', '교양 탭')], width_cm=4.9)
code(method('WizardViewModel.java', 'public void togglePicked(') + [''] + method('WizardViewModel.java', 'public void toggleSection('),
     '핵심 코드 3. WizardViewModel: 과목과 분반 담기 (picked: 과목번호 → 남긴 분반 번호들)', size=7)

h2('4.3 2단계 조건 고르기')
side_by_side('06_condition.png', '조건 고르기', [
    '**누른 순서가 우선순위**: "건물 사이를 덜 걷고 싶어요 / 학교에 덜 오고 싶어요 / 아침 수업은 피하고 싶어요" 중 원하는 것부터 누르면 오른쪽 원에 1, 2, 3이 붙는다.',
    '고른 걸 다시 누르면 빠지고 뒤 순위가 당겨진다. 아래 "내 우선순위" 카드에 지금 순위가 보이고, "다시 고르기"로 처음부터 할 수 있다.',
    '**부딪히는 조건 안내**: 동선과 공강을 함께 고르면 "날을 줄이면 이동이 늘어요"처럼 한 줄로 알려 준다(`Tradeoff`).'], width_cm=5.4)
code(lines_between('StepConditionFragment.java', 'card.setOnClickListener', '});'),
     '핵심 코드 4. StepConditionFragment: 카드를 누른 순서가 우선순위 (ViewModel의 ranking 목록)', size=7)

h2('4.4 3단계 결과: 추천 3개와 이동 경로')
images([('07_result.png', '추천 1 (내 우선순위대로)'), ('08_result_lunch.png', '추천 2 (점심 확보)'), ('09_map.png', '요일별 이동 경로')], width_cm=4.9)
bullets(['**추천 1**은 내 우선순위 그대로, **추천 2**는 점심 확보(수업 있는 날 11~14시에 연속 60분 이상 빈 시간)를 먼저 보고 그다음 내 순위, **추천 3**은 우주공강(하루 안 수업 사이 빈 시간) 줄이기를 먼저 보고 그다음 내 순위로 거른다. 뽑힌 조합은 다음 추천에서 빠져 서로 다른 시간표 3개가 나온다.',
         '위쪽에 내 우선순위, 한 줄 요약(등교 일수 · 건물 이동 분 · 오전 수업 시간)을 보여 준다.',
         '아래로 스크롤하면 요일 칩, 캠퍼스 지도, 구간별 이동 목록이 나온다. 지도는 두 손가락 확대·이동이 되고 "경로 확대/전체 보기" 버튼이 있다.'])
code(method('TimetableMaker.java', 'private static Candidate pick(', max_lines=26),
     '핵심 코드 5. TimetableMaker.pick: 기준을 앞에서부터 적용해 거른 뒤, 남은 것 중 가장 좋은 하나', size=7)
code(method('TimetableMaker.java', 'private static void search(') + [''] + method('TimetableMaker.java', 'public static List<Candidate> recommend(', max_lines=16),
     '핵심 코드 6. 조합 만들기(겹치면 건너뜀)와 추천 1·2·3 뽑기', size=7)

h2('4.5 이동 시간 계산')
para('연강 사이 이동 시간은 **같은 건물이면 층 이동만**, **다른 건물이면 (내 층 → 1층) + 건물 사이 걷기 + (1층 → 다음 층)** 으로 계산한다. '
     '층은 강의실 번호에서 읽는다(7-615 → 7호관 6층). 층 이동은 계단 1층당 0.5분, 엘리베이터가 있는 건물은 1.5분으로 계단과 비교해 빠른 쪽을 쓴다. '
     '건물 사이 걷는 시간은 캠퍼스 보행로로 미리 계산해 둔 표를 쓴다.')
code(method('Campus.java', 'public double minutes(', max_lines=14) + [''] + method('Campus.java', 'private double floorMinutes('),
     '핵심 코드 7. Campus.minutes: 걷기 + 층 이동 시간', size=7)

h2('4.6 수업에서 배운 내용 활용')
table(['강의 내용', '사용한 기술', '적용한 곳', '구현 방법'], [
    ['2장 기본 위젯과 이벤트', 'EditText + TextWatcher, OnClickListener, Toast', '과목 검색, 모든 버튼·카드, 안내 문구', '`addTextChangedListener`로 입력할 때마다 목록을 걸러 보여 주고, 다음으로 못 가는 경우 `Toast`로 안내'],
    ['3장 레이아웃', 'LinearLayout(weight), FrameLayout, ScrollView', '모든 화면, 시간표 격자', '시간표 열은 `layout_weight`를 분 수로 주어 수업 길이와 위치를 정하고, 결과·메인은 `ScrollView`로 길게 이어 붙임'],
    ['6장 액티비티와 인텐트', 'Intent, putExtra, 결과 받기(Activity Result API)', '메인 ↔ 마법사', '`launch(Intent)`로 마법사를 열고, 끝날 때 `setResult` + `putExtra`로 정한 수업 목록을 메인에 돌려줌'],
    ['8장 리소스', 'string·string-array, selector, color state list, style', '`res/` 전체', '탭·카드 모양은 `activated` 상태 selector, 글자색은 color state list, 탭 모양은 `CategoryTab` style, 문구는 `strings.xml`'],
    ['10장 어댑터 뷰·프래그먼트', 'ListView + BaseAdapter(행 2종류), Fragment', '과목 목록, 마법사 3단계', '`SubjectAdapter`가 과목 행과 분반 행 두 종류를 한 `ListView`에 보여 주고, 3단계는 `Fragment`를 갈아 끼움'],
    ['11장 파일', '내부 저장소 파일(openFileInput / openFileOutput)', '정한 시간표 저장', '`TimetableStore`가 한 줄에 수업 하나씩 `timetable.txt`에 적고 앱을 켤 때 읽음'],
], [2.7, 3.6, 3.4, 6.3], size=8)
para('수업 밖에서 추가로 쓴 기술: **ViewModel**(단계 사이 상태 공유), **커스텀 View + Canvas**(지도 그리기, `RouteMapView`), **ScaleGestureDetector**(확대·축소 제스처), '
     '**다익스트라 최단 경로**(`CampusMap.route`).')

# =====================================================================
# 5. 프로젝트 진행 후기 (AI 활용)
# =====================================================================
h1('5. 프로젝트 진행 후기')
h2('5.1 사용한 AI 도구와 진행 방식')
para('AI 도구는 **Claude Code**(Anthropic의 Claude)를 사용했다. 앱의 목적과 3단계 화면 흐름은 내가 정하고, 구현하다 필요한 기능이나 막힌 부분을 말하면 AI가 선택지를 제안하거나 코드를 작성했다. '
     '마음에 들지 않는 부분은 다시 요청해서 고쳤다.')
h2('5.2 AI 활용 사례')
table(['기능·문제', '나의 요청', 'AI의 답변·제안', '반영한 것'], [
    ['추천 2·3 만들기', '점심 시간 확보와 우주공강 줄이기를 추천 2, 3번째에 넣고 싶다', '우선순위 앞/뒤, 2단계에 노출할지, "수업 있는 날 기준"인지 선택지를 물어봄', '점심/공강을 먼저 보고 내 순위는 그다음, 2단계 카드에는 넣지 않고 수업 있는 날 기준으로 구현 (`TimetableMaker`의 LUNCH, GAP)'],
    ['학점·교양 데이터', '수업 데이터에 학점을 넣고, 담은 과목에 표시하고, 총 학점도 보여 달라', '`Section.credits` 추가, 교양 데이터를 붙이고 전공/교양 탭으로 분리 제안', '과목 카드에 학점, 위쪽에 총·전공·교양 학점 표시'],
    ['결과 화면 정리', '추천 밑에 이상한 설명은 필요 없다, 작은 글씨 설명을 넣지 말라, 추천 1~3 버튼을 개선해 달라', '설명 줄을 지우고 탭을 "추천 N + 이름" 큰 카드로 바꿈', '작은 회색 설명 없이 큰 탭과 한 줄 요약만 남김'],
    ['코드 리뷰', '과제 조건에 맞는지, 하드코딩과 재사용 가능한 함수가 있는지 리뷰해 달라', '화면을 돌리면 시간표가 사라지는 문제, 저장이 안 되는 문제, 안 쓰는 리소스, 순서에 기대는 코드를 지적', '세로 고정 + 파일 저장(`TimetableStore`), 안 쓰는 drawable·색 리소스 25개와 안 쓰는 스타일 삭제, 요약과 목록의 반올림 통일'],
    ['메인 화면', '메인 액티비티가 휑하다', '오늘 카드, 주간 요약, 블록 상세, 메뉴 등 후보를 제시하고 선택하게 함', '오늘 카드·앱 제목·이동 경로 지도를 선택. 지도 코드는 `RouteSection`으로 모아 3단계와 공유'],
], [2.3, 4.0, 4.8, 4.9], size=8)
h2('5.3 AI와 나의 역할, 검증')
table(['구분', '내용'], [
    ['AI의 역할', '구현 방법 제안, 코드 작성·수정, 단위 테스트 작성, 코드 리뷰, 문서 초안'],
    ['나의 역할', '주제·기능·화면 흐름 정하기, 선택지 고르기, 마음에 들지 않는 UI 다시 요청하기, 앱을 직접 실행해 확인'],
    ['코드 검증', '① 단위 테스트 31개(조합·거르기·이동 시간·개설강좌 읽기·저장·ViewModel) 통과 ② 에뮬레이터에서 과목 담기 → 조건 → 결과 → 메인 → 앱 재실행 흐름을 실행 ③ Lint 검사 통과'],
], [3.0, 13.0])
h2('5.4 한계와 개선 방향')
bullets(['**개설강좌는 직접 갱신**: 후보 과목은 UWINS 표를 붙여넣은 `courses.txt`(전공 8과목, 교양 11과목, 분반 27개)에서 온다. 학기가 바뀌면 이 파일만 새 표로 바꾸면 된다.',
         '**이동 시간의 한계**: 오르막 경사와 건물 출입구 위치는 반영하지 못했다. 엘리베이터는 1·19호관만 확인되어 있고 나머지 건물은 계단으로 계산한다.',
         '**계산량**: 조합을 20000개까지만 만들어서, 과목과 분반이 아주 많아지면 뒤쪽 조합은 보지 못한다.'])


doc.save(OUT)
print('saved', OUT)
