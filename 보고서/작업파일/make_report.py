# 프로젝트 보고서(.docx) 만들기 - 울산대학교 레포트 표지 템플릿을 바탕으로 본문을 이어 붙임
# 순서: 1) gradlew testDebugUnitTest      (app/build/report_numbers.txt 에 결과 수치 생성)
#       2) python 보고서/작업파일/make_diagrams.py   (구조도 그림)
#       3) python 보고서/작업파일/make_report.py     -> 보고서/CampusWizard_보고서.docx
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
        p.add_run().add_picture(os.path.join(IMG, name), width=Cm(width_cm))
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
    p.add_run().add_picture(os.path.join(IMG, name), width=Cm(width_cm))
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
    p.add_run().add_picture(os.path.join(IMG, name), width=Cm(width_cm))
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


# ---------------- 결과 수치 (ReportNumbersTest 가 만든 파일) ----------------
numbers = read(os.path.join(ROOT, 'app', 'build', 'report_numbers.txt'))


def result(free, prio):
    for ln in numbers[1:]:
        if ln.startswith(free + ' / ' + prio + ' ->'):
            return ln
    raise KeyError((free, prio))


def parse_result(ln):
    count = re.search(r'-> (\d+)개', ln).group(1)
    m = re.search(r'1위: (\d+)m, (\d+)분, 등교 (\d+)일, 계단 (\d+)층', ln)
    picks = re.search(r'점수 [\d.]+ \| (.*)$', ln)
    return dict(count=count, dist=m.group(1), minutes=m.group(2), days=m.group(3), stairs=m.group(4),
                picks=picks.group(1).strip() if picks else '')


m_sum = re.search(r'과목 (\d+)개, 분반 (\d+)개, 시간을 따지기 전 조합 (\d+)개', numbers[0])
N_COURSE, N_BUNDLE, N_COMBO = m_sum.group(1), m_sum.group(2), m_sum.group(3)
R_NONE = parse_result(result('공강 없음', '동선 우선'))
R_FREE = parse_result(result('공강 없음', '공강 우선'))
R_LATE = parse_result(result('공강 없음', '늦게 시작'))
R_TUE = parse_result(result('화 공강', '동선 우선'))
SAME_TOP = R_NONE['picks'] == R_FREE['picks'] == R_LATE['picks']   # 세 기준의 1위 시간표(수업 목록)가 같은지


def row(label, r):
    return [label, r['count'] + '개', r['dist'] + 'm / ' + r['minutes'] + '분', r['days'] + '일', r['stairs'] + '층']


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
     '그런데 이 방식은 **시간만** 봅니다. 울산대 캠퍼스는 건물이 40개가 넘고 가로로 약 1km라서, 먼 건물이나 엘리베이터 없는 건물의 높은 층으로 '
     '옮겨 다니는 시간표가 생깁니다. 시간만 보는 방식으로는 이런 조합을 미리 거르지 못해 시간표를 확정한 뒤에야 불편을 알게 됩니다. 그래서 **강의실이 있는 호관, 층, 엘리베이터까지 따져서 '
     '이동이 편한 시간표를 추천하는 앱**을 만들었습니다.')
h2('1.2 앱의 목적과 주요 사용자')
bullets(['**목적**: 듣고 싶은 과목의 분반 후보를 담으면, 시간이 겹치지 않는 조합을 모두 만들고 강의실 사이 이동 시간·공강·계단 부담으로 점수를 매겨 순위대로 보여 줍니다.',
         '**주요 사용자**: 울산대에서 수강신청을 준비하는 학생. 특히 학교 가는 날을 줄이고 싶거나, 연강 사이 이동이 부담되거나, 엘리베이터 없는 건물의 높은 층을 피하고 싶은 학생.'])
h2('1.3 해결하려는 문제와 기대 효과')
table(['기존 방식의 문제', '이 앱의 해결', '기대 효과'], [
    ['시간만 보고 조합을 만듦', '강의실 사이 걷는 시간 + 층 이동 시간을 점수에 넣음', '일주일 이동이 가장 적은 시간표가 1위'],
    ['건물 안 층 이동을 모름', '7-211 → 2층처럼 층을 계산, 엘리베이터 없는 건물은 계단 시간으로 계산', '계단을 많이 오르는 조합이 뒤로 밀림'],
    ['분반을 하나하나 입력해야 함', '개설강좌 표에서 과목만 고르면 분반이 모두 담김', '입력 시간 단축, 오타 방지'],
], [4.3, 7.0, 4.7])

# =====================================================================
# 2. 관련 앱 소개
# =====================================================================
h1('2. 관련 앱 소개와 차별성')
table(['관련 앱·서비스', '주요 기능과 특징', '한계 (이 앱과의 차이)'], [
    ['에브리타임 시간표', '개설 강의 검색, 시간표 작성, 시간표 마법사(조건에 맞는 조합 자동 생성), 공유 링크', '강의실 위치·이동 거리를 반영하지 않음. 시간이 같으면 먼 조합과 가까운 조합을 구분하지 못함'],
    ['UWIN (학교 수강신청)', '수강신청, 강의시간 조회, 신청한 시간표 확인', '신청 후 확인하는 용도. 여러 분반 조합을 비교·추천하지 않음'],
    ['지도 앱 (네이버 지도, 카카오맵)', '두 지점 사이 도보 경로와 시간', '시간표와 연결되지 않아 강의실 쌍마다 직접 검색. 건물 안 층 이동·엘리베이터를 모름'],
    ['울산대 캠퍼스 길찾기 (uou-campus.site)', '캠퍼스 두 건물 사이의 최소 시간·지름길 안내 (보행로·계단 반영)', '시간표와 연결되지 않음. **이 앱은 이 사이트의 길 데이터와 최소 시간 계산식을 사용**'],
], [3.6, 6.2, 6.2])
table(['기능', '에타 시간표', 'UWIN', '지도 앱', '이 앱'], [
    ['분반 조합 자동 생성', 'O', 'X', 'X', 'O (재귀 탐색 + 가지치기)'],
    ['공강 요일 조건', 'O', 'X', 'X', 'O (누를 때마다 조합 수가 바로 바뀜)'],
    ['강의실 사이 이동 시간', 'X', 'X', '하나씩 검색', 'O (일주일 이동 거리·시간)'],
    ['층·엘리베이터 반영', 'X', 'X', 'X', 'O (7-211 → 2층, 엘리베이터 여부)'],
    ['요일별 동선 지도', 'X', 'X', '하나씩 검색', 'O (건물·길을 직접 그린 지도)'],
], [4.3, 2.3, 1.9, 2.5, 5.0], align_center_cols=(1, 2, 3))
para('**차별점**: ① 시간뿐 아니라 **강의실 위치(호관·층·엘리베이터)** 로 시간표를 평가한다. ② 건물 안 **층 이동(계단·엘리베이터)** 까지 이동 시간에 넣는다. '
     '③ 결과를 순위·블록 시간표·**동선 지도**로 한 화면에서 비교한다.')

# =====================================================================
# 3. 개발 앱의 구조와 실행 과정
# =====================================================================
h1('3. 개발 앱의 구조와 실행 과정')
h2('3.1 개발 환경')
table(['항목', '내용'], [
    ['개발 도구·언어', 'Android Studio, Java(화면 로직·계산), XML(레이아웃·리소스)'],
    ['SDK', 'minSdk 35, targetSdk 36  /  실행 확인: Pixel 8 에뮬레이터(1080×2400)'],
    ['라이브러리', 'AppCompat, Material Components(버튼·탭·대화상자), ViewPager2'],
    ['외부 데이터', 'OpenStreetMap(건물·길·녹지 모양), 울산대 캠퍼스 길찾기(uou-campus.site)의 보행 길·최소 시간 계산식, UWINS 개설강좌 표'],
], [3.4, 12.6])
h2('3.2 화면 흐름과 사용 순서')
figure('flow.png', '그림 1. 화면 흐름도: 3단계 화면은 Intent(putExtra)로 담은 분반과 조건을 넘긴다')
bullets(['**① 과목 담기**: "개설강좌에서 고르기"로 과목을 고르거나 "수업 추가"로 직접 입력한다. 위쪽 카드에서 과목·분반·조합 후보 수를 확인한다.',
         '**② 조건 고르기**: 쉬고 싶은 요일과 가장 중요한 기준(동선·공강·늦게 시작)을 고른다. 만들 수 있는 시간표 수가 바로 보인다.',
         '**③ 추천 결과**: 순위 탭을 눌러 조합을 비교한다. 블록 시간표, 요일별 동선 지도, 이동 목록(거리·층 이동·소요 시간)을 본다.'])
h2('3.3 패키지·클래스 구조')
figure('classes.png', '그림 2. 구조도: 화면(ui)은 계산·데이터(model)를 불러 쓰고, model은 화면을 모른다')
para('계산과 데이터 처리(`model`)는 안드로이드 화면과 분리해서 JUnit 단위 테스트 16개로 확인했다. '
     '화면(`ui`)은 액티비티 3개, 대화상자 3개(`SectionDialog`, `CatalogDialog`, `ConfirmDialogs`), 어댑터와 지도 View로 나눴다.')
h2('3.4 데이터 형식과 개발 순서')
table(['데이터', '한 줄 형식', '예'], [
    ['수업 한 칸(Section)', '과목명,요일,시작,끝,호관-호수[,분반]', '모바일프로그래밍,수,3,3,19-509,1'],
    ['건물 표(arrays.xml)', '호관,x,y,엘리베이터,[미터/초 …]', '1,466,313,1,0/0,95/73,…'],
    ['개설강좌(courses.txt)', 'UWINS 표의 한 줄 = 분반 하나', '… 화7A,7B,8A 권영근 7-615 …'],
], [4.0, 6.0, 6.0])
table(['단계', '한 일'], [
    ['1. 기획', '주제 선정(장소 기반 시간표 마법사), 기존 앱 조사, 3단계 화면 설계'],
    ['2. 모델 구현', '`Section`(수업 한 칸·분반 묶기), `TimetableMaker`(조합 탐색·점수), `Campus`(이동 시간)'],
    ['3. 화면 구현', '과목 담기·조건 고르기·결과 화면, 대화상자, 어댑터, 순위 탭(ViewPager2)'],
    ['4. 데이터·지도', 'OpenStreetMap과 길찾기 사이트 데이터로 건물 표·지도 파일 생성(`tools/gen_buildings.js`), `RouteMapView`로 그리기'],
    ['5. 확인', '단위 테스트 16개, 에뮬레이터에서 전체 흐름 실행, 화면 캡처'],
], [2.6, 13.4])

# =====================================================================
# 4. 사용자 인터페이스 / 핵심 코드
# =====================================================================
h1('4. 주요 기능, 사용자 인터페이스와 핵심 코드')
h2('4.1 과목 담기 (MainActivity, CatalogDialog)')
images([('app_01_empty.png', '① 처음 화면'), ('app_02_catalog.png', '② 개설강좌에서 고르기'),
        ('app_03_list.png', '③ 담은 분반 목록')], width_cm=5.2)
bullets(['**개설강좌에서 고르기**: 다중 선택 대화상자(`setMultiChoiceItems`)에서 과목을 체크하면 그 과목의 분반이 모두 후보로 담긴다(②). '
         '`res/raw/courses.txt`(UWINS 강의시간 조회 표)를 `CourseListImporter`가 읽는다. 칸 순서가 아니라 **생김새**(과목번호 `EN0113` 꼴, 강의시간 `화7A,7B,8A`, 강의실 `7-615`)로 찾아서 빈 칸이 있어도 밀리지 않는다.',
         '**요약 카드와 목록**: 위쪽 카드가 과목·분반·조합 후보 수를 보여 주고(③), 같은 과목의 분반은 한 묶음으로 보인다. 분반을 누르면 수정, 길게 누르면 삭제하며, 월·수처럼 수업 칸이 여러 개면 "분반 전체 / 이 칸만"을 고른다.'])
code(lines_between('CourseListImporter.java', 'for (String line : text.split', 'rooms = c;') + ['    }', '    ...'],
     '개설강좌 한 줄 읽기: CourseListImporter.parse() 중 (칸 위치가 아닌 생김새로 과목번호·강의시간·강의실을 찾음)')

h2('4.2 수업 추가·수정 (SectionDialog)')
side_by_side('app_04_edit.png', '수업 수정 대화상자', [
    '강의실을 `19-502`처럼 적으면 `TextWatcher`가 **입력하는 동안** "19호관 5층 · 엘리베이터 있어요"를 바로 보여 준다.',
    '호관 칩을 누르면 `7-`이 채워지고, 시작 교시가 끝 교시보다 늦어지지 않게 자동으로 맞춘다.',
    '같은 시간 분반 중복을 막고, **입력이 틀리면 대화상자를 닫지 않고** 그 칸에 오류를 표시한다.',
    '과목명은 이미 담은 과목으로 자동완성(`AutoCompleteTextView`)한다.'], width_cm=5.2)
code(lines_between('SectionDialog.java', '// 입력이 틀리면 대화상자를 닫지 않음', 'Section added = new Section(', max_lines=19),
     'SectionDialog.show() 중: 확인 버튼에 직접 클릭 리스너를 붙여 검사하고, 틀리면 return 으로 대화상자를 닫지 않음')

h2('4.3 조건 고르기 (ConditionActivity)')
images([('app_05_condition.png', '① 조건 고르기'), ('app_06_zero.png', '② 금요일을 쉬면 0개 → 이유 안내')], width_cm=5.2)
bullets(['**쉬고 싶은 요일**(`CheckBox` 5개)과 **가장 중요한 것 하나**(`RadioGroup`: 동선·공강·늦게 시작)를 고른다. 계단으로 오르는 층 수는 선택 없이 **항상 점수에 들어간다**.',
         '요일을 누를 때마다 실제로 조합을 만들어 "지금 조건이면 시간표 96개를 만들 수 있어요"를 보여 준다. **0개면 이유를 알려 주고 버튼을 끈다**(②: 자료구조 분반이 모두 금요일에 있음).',
         '"시간표 N개 비교하기"를 누르면 담은 분반(`sections`), 공강 요일(`freeDays`), 기준(`priority`)을 `Intent.putExtra`로 결과 화면에 넘긴다.'])
code(lines_between('ConditionActivity.java', 'int count = maker.make(sections, free, 0).size();', 'btnMake.setText("시간표 " + count',
                   max_lines=10) + [''] +
     lines_between('ConditionActivity.java', 'intent.putExtra("sections", lines);', 'startActivity(intent);'),
     'ConditionActivity.updateLive() / 비교하기 버튼: 조합 수를 다시 계산하고, 조건을 Intent 로 넘김')

h2('4.4 추천 결과와 조합 계산 (ResultActivity, ResultFragment, TimetableMaker)')
images([('app_07_result.png', '① 1위 요약'), ('app_08_grid.png', '② 블록 시간표'), ('app_11_routes.png', '③ 이동 목록')], width_cm=5.0)
para('결과 화면은 `ViewPager2`의 한 페이지가 조합 하나이고, 위쪽 `TabLayout`의 탭 이름이 순위(1위, 2위…)다. 한 페이지에 요약 카드, 과목 색 블록 시간표(`GridView`), 요일별 동선 지도, 이동 목록이 있다. '
     '이동 목록은 "19-509 → 7-221 / 230m 걷기 · 2층까지 계단 · 약 5분"처럼 거리, 층 이동 방법, 소요 시간, 앞 수업과의 간격(쉬는 시간 또는 공강)을 보여 준다(③).')
table(['단계', '동작'], [
    ['1. 조합 생성', '과목(그룹)마다 분반 하나를 고르며 **재귀**로 내려간다 (`search`). 분반 하나 = 수업 칸 1개 이상'],
    ['2. 걸러내기·가지치기', '고르는 도중에 `fits()`로 공강 요일에 걸리거나 이미 고른 수업과 겹치면 그 아래는 더 탐색하지 않는다'],
    ['3. 점수 계산', '완성된 조합마다 하루 수업을 시작 교시 순서로 훑어 이동 시간·등교일·이른 시작·계단 오르는 층을 합산 (낮을수록 좋음)'],
    ['4. 정렬', '기준(동선·공강·늦게 시작)에 따라 가중치를 3배로 주고 점수 순으로 정렬 → 결과 화면의 1위, 2위…'],
], [3.4, 12.6])
code(method('TimetableMaker.java', 'void search(') + [''] + method('TimetableMaker.java', 'boolean fits('),
     'TimetableMaker.search() / fits(): 재귀 탐색(백트래킹)과 가지치기. 시간 복잡도는 최악 O(B^k) (k=과목 수, B=과목당 분반 수), 이 데이터는 96개')
code(method('Campus.java', 'double floorMinutes(') + [''] + method('Campus.java', 'double moveMinutes(') + [''] +
     lines_between('TimetableMaker.java', 'int[] w = WEIGHTS[priority];', '+ stairs * STAIRS_PENALTY'),
     'Campus.moveMinutes(): 이동 시간 = 층 내려가기 + 건물 사이 걷기 + 층 올라가기 / TimetableMaker.score() 중: 가중치 점수')
para('개설강좌 데이터(과목 %s개, 분반 %s개, 시간을 따지기 전 조합 %s개)에서 조건을 바꿔 1위를 구한 결과이다(`ReportNumbersTest`가 앱과 같은 코드로 계산).'
     % (N_COURSE, N_BUNDLE, N_COMBO), after=2)
table(['조건', '조합 수', '주간 이동', '등교일', '계단 오르기'],
      ([row('공강 없음 · 동선 / 공강 / 늦게 시작 우선 (모두 같음)', R_NONE)] if SAME_TOP else
       [row('공강 없음 · 동선 우선', R_NONE), row('공강 없음 · 공강 우선', R_FREE), row('공강 없음 · 늦게 시작', R_LATE)])
      + [row('화요일 공강 · 동선 우선', R_TUE)],
      [6.8, 1.8, 3.0, 1.9, 2.5], align_center_cols=(1, 2, 3, 4))
para('계단으로 오르는 층은 선택 없이 항상 층당 2점으로 점수에 들어간다. '
     + ('그 결과 이 개설강좌에서는 동선·공강·늦게 시작 세 기준 모두 **같은 시간표**가 1위가 된다(주간 이동 %sm, 등교 %s일, 계단 %s층).'
        % (R_NONE['dist'], R_NONE['days'], R_NONE['stairs'])
        if SAME_TOP else '기준에 따라 1위가 달라진다.'))

h2('4.5 동선 지도 (RouteMapView, CampusMap)')
images([('app_09_map_route.png', '① 그날 경로 확대 (19호관 → 7호관)'), ('app_10_map_whole.png', '② 전체 보기 (학교 전체)')], width_cm=7.2)
bullets(['**지도 데이터**: 학교 경계 안의 건물·길·운동장·녹지는 OpenStreetMap, 건물 사이 보행 길은 울산대 캠퍼스 길찾기의 길 데이터를 쓴다. `tools/gen_buildings.js`가 `res/raw/campus_map.txt`로 만든다.',
         '**그리는 순서**: 커스텀 `View`의 `Canvas`에 녹지 → 길(회색 테두리 + 흰 선) → 건물 → 호관 번호 → 이동 선 순서로 그려 **길이 건물 위로 지나가지 않게** 했다. 이동 선은 `CampusMap.route()`가 다익스트라로 찾은 실제 길을 따라간다.',
         '**조작**: 처음에는 그날 가는 건물이 크게 보이게 확대하고, 오른쪽 위 버튼으로 "전체 보기 / 경로 확대"를 오간다. 두 손가락 확대·축소, 한 손가락 이동, 두 번 탭한 채 위아래로 끌어 확대·축소(`ScaleGestureDetector`)가 된다.'])
code(lines_between('RouteMapView.java', '// 1) 바탕 지도', '// 호관 번호', max_lines=17) + [''] +
     lines_between('RouteMapView.java', 'scaler = new ScaleGestureDetector', 'scaler.setQuickScaleEnabled', max_lines=14),
     'RouteMapView.onDraw() 중: 그리는 순서 / 생성자 중: 확대·축소 제스처')

h2('4.6 배운 교과내용 활용')
table(['강의 내용', '사용한 기술', '적용 위치', '구현 방법'], [
    ['2장 기본 위젯·이벤트', 'EditText, TextWatcher, OnClickListener, Toast', '강의실 입력(SectionDialog), 모든 버튼', '`addTextChangedListener`의 `afterTextChanged()`에서 층·엘리베이터 문장을 바꾸고, 버튼마다 `OnClickListener` 연결'],
    ['3장 레이아웃', 'LinearLayout(weight), FrameLayout, ScrollView', '모든 화면 (`res/layout`)', '카드·버튼 줄은 `LinearLayout`(weight), 목록 위에 "수업 추가" 버튼이 떠 있는 부분은 `FrameLayout`, 조건 화면·대화상자는 `ScrollView`'],
    ['5장 컴파운드 버튼', 'CheckBox, RadioGroup', '조건 고르기, 요일 선택', '`OnCheckedChangeListener`로 요일을 누를 때마다 조합 수 재계산, `RadioGroup`으로 기준 하나 선택'],
    ['6장 액티비티와 인텐트', 'Intent, putExtra, getStringArrayExtra', '화면 3개 이동', '분반을 한 줄 문자열 배열로 바꿔 `putExtra`로 넘기고 결과 화면에서 다시 `Section`으로 복원, "과목 고치기"는 `FLAG_ACTIVITY_CLEAR_TOP`'],
    ['7장 메뉴', 'PopupMenu, res/menu', '과목 담기 화면의 ⋮ 버튼', '`menu_main.xml`을 `getMenuInflater().inflate()`로 채우고 `getItemId()`로 항목 구분'],
    ['8장 리소스', 'string-array, selector, drawable, raw', '`res/values`, `drawable`, `raw`', '건물 표·과목 색은 `arrays.xml`, 선택 상태 모양은 `selector`, 카드·입력칸 모양은 `drawable`, 지도·개설강좌는 `raw` 파일'],
    ['9장 대화상자', 'AlertDialog(Material), setView, 다중 선택', '수업 추가·수정, 개설강좌 고르기, 삭제 확인', '`View.inflate()`로 만든 레이아웃을 `setView()`에 넣고, 확인 버튼은 직접 리스너로 연결해 검사'],
    ['10장 어댑터 뷰', 'ListView·GridView + BaseAdapter, Spinner, AutoCompleteTextView', '분반 목록, 블록 시간표, 교시·과목명 입력', '`SectionAdapter`(과목별 묶음 표시), `CellAdapter`(5열×10행 격자), 교시 `Spinner`, 과목명 자동완성'],
    ['10장 프래그먼트·뷰페이저', 'Fragment, ViewPager2, TabLayout', '추천 결과 화면', '조합 하나 = `ResultFragment` 한 장(`FragmentStateAdapter`), `TabLayoutMediator`로 탭 이름을 순위로 연결'],
], [2.7, 3.6, 3.4, 6.3], size=8)
para('수업 밖에서 추가로 쓴 기술: **커스텀 View + Canvas**(지도 그리기), **ScaleGestureDetector**(확대·축소 제스처), **Material Components**(버튼·탭·대화상자), '
     '**다익스트라 최단 경로**(`CampusMap.route`).')

# =====================================================================
# 5. 프로젝트 진행 후기 (AI 활용)
# =====================================================================
h1('5. 프로젝트 진행 후기')
h2('5.1 사용한 AI 도구와 진행 방식')
para('AI 도구는 **Claude Code**(Anthropic의 Claude)를 사용했다. 진행 방식은 **계획 → 모르는 부분 질문 → AI의 설명 → 이해한 뒤 구현·수정**이다. '
     '먼저 앱의 목적과 3단계 화면을 직접 정하고, 구현하다 막히거나 몰랐던 부분(안드로이드 리소스, 화면 간 데이터 전달, 지도 데이터 등)을 질문해 설명을 받았다. '
     'AI가 제안한 방법이 수업 내용이나 앱의 목적에 맞지 않으면 다시 질문하거나 방향을 바꿨다.')
h2('5.2 AI 활용 사례')
table(['기능·문제', '나의 질문', 'AI의 답변·제안', '반영한 것'], [
    ['화면 간 분반 전달', '분반 목록(ArrayList)을 다음 화면으로 넘기려면?', '`Serializable`을 구현해 넘기는 방법 제안', '`putExtra(String[])`로 넘기는 방법을 다시 질문 → 분반을 한 줄 문자열로 바꿔 넘김(`Section.toLines`)'],
    ['시간표 칸 모양', '칸 높이를 45dp로 했더니 납작하고 교시 글자가 잘리는 이유는?', '고정 높이 때문이며 dp로 계산해 어댑터에서 지정하라고 설명', '칸 높이를 계산해서 지정, GridView는 `FullGridView`로 전체 높이를 펼침'],
    ['drawable XML이 많음', 'drawable 폴더에 XML이 왜 이렇게 많은가?', '안드로이드는 모양·선택 상태·아이콘을 리소스 파일로 정의해 재사용한다고 설명', '안 쓰는 아이콘 4개 삭제, 색만 다른 아이콘은 `tint`로 통합'],
    ['이동 시간 데이터', '울산대 캠퍼스 길찾기 사이트의 데이터와 최소 시간은 어떻게 쓰나?', '사이트에 API가 없고 데이터가 JS 파일에 들어 있음을 확인, 최소 시간 계산식(계단 가중치 등) 분석', '같은 계산식으로 건물 사이 시간 표를 만드는 `gen_buildings.js` 작성, 앱에는 계산된 값을 내장'],
    ['에타 링크 불러오기', '에브리타임 링크로 불러오기가 안 됨', '서버는 정상이고 공유 링크가 `/app/` 형태라 인식하지 못한 것이 원인이라고 설명', '고친 뒤, 마법사는 분반 **후보**가 필요한데 에타 시간표는 분반 하나라 후보가 안 되어 불러오기(엑셀·이미지·링크)를 빼고 개설강좌 고르기로 일원화'],
    ['지도가 작고 겹침', '지도가 작고 길이 건물과 겹쳐 보임', '길을 먼저, 건물을 나중에 그리고 OpenStreetMap 데이터와 확대 제스처를 추가하라고 제안', '그리는 순서 변경, 건물·녹지 추가, "전체 보기" 버튼'],
    ['MainActivity가 큼', 'MainActivity가 왜 이렇게 길어졌는가?', '기능을 붙이다 쌓였다고 설명, 패키지와 대화상자 분리 제안', '`model`/`ui` 패키지 분리, 대화상자 3개 클래스로 분리(611줄 → 201줄)'],
], [2.4, 4.0, 4.8, 4.8], size=8)
h2('5.3 AI와 나의 역할, 검증')
table(['구분', '내용'], [
    ['AI의 역할', '구현 방법 설명, 코드 초안 작성·수정, 데이터 변환 스크립트와 단위 테스트 작성, 코드 리뷰'],
    ['나의 역할', '주제·기능·화면 정하기, 모르는 부분 질문, 설명을 읽고 이해하기, 방향 결정(불러오기 기능 제거, 엘리베이터 건물 1·19·43호관 확인, 개설강좌 표 입력), 앱 실행 확인'],
    ['코드 검증', '① 단위 테스트 16개(조합·이동 시간·지도 경로·개설강좌 읽기) 통과 ② 에뮬레이터에서 개설강좌 → 조건 → 결과 → 지도 전체 흐름을 직접 실행 ③ 별도 AI 세션에 코드 리뷰를 받아 크래시 가능성·삭제 범위 문제를 고침 ④ 이동 시간을 길찾기 사이트의 계산식과 맞춰 확인'],
    ['AI 참여 단계', '기획: 내가 주도, AI는 기존 앱 조사 보조  /  설계·구현: AI와 함께  /  테스트: AI가 작성, 내가 실행  /  보고서: AI 초안, 내가 확인'],
], [3.0, 13.0])
h2('5.4 한계와 개선 방향')
bullets(['**저장 기능 없음**: 앱을 완전히 끄면 담은 분반이 사라진다(화면 회전 시에는 유지). `SharedPreferences`에 저장하면 개선할 수 있다.',
         '**개설강좌는 직접 갱신**: 후보 분반은 UWINS 표를 붙여넣은 `courses.txt`(2학년 컴퓨터공학트랙 전공 6과목, 13개 분반)에서 온다. 에브리타임 전체 강의 목록은 로그인이 필요한 비공개 화면이라 쓰지 않았다.',
         '**필수·선택 구분 없음**: 담은 과목은 모두 시간표에 넣는다. "선택 과목 중 몇 개만" 같은 조건은 지원하지 않는다.',
         '**이동 시간의 한계**: 오르막 경사와 건물 출입구 위치는 반영하지 못했다(길 데이터에 경사 정보가 없음). 엘리베이터는 1·19·43호관만 있음으로 처리한다.',
         '**계산량**: 조합을 모두 만들어 정렬하므로 과목·분반이 매우 많아지면 느려진다. 상위 K개만 유지하는 방식으로 개선할 수 있다.'])
h2('5.5 실행 방법')
bullets(['압축을 풀고 Android Studio에서 `CampusWizard` 폴더를 연다(Open). Gradle 동기화가 끝나면 Android 15(API 35) 이상 기기나 에뮬레이터에서 Run(▶)을 누른다.',
         '처음 화면에서 "개설강좌에서 고르기"로 과목을 모두 체크하거나 "샘플 시간표로 체험하기"를 누르면 바로 모든 기능을 볼 수 있다. 단위 테스트는 `gradlew testDebugUnitTest`.'])

doc.save(OUT)
print('saved', OUT)
