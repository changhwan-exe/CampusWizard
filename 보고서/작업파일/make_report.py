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


KEYWORDS = set('public private protected static final class interface new return if else for while break continue try catch '
               'throw throws void int double long boolean null true false this extends implements case switch default var'.split())
C_KEY, C_STR, C_COM, C_TYPE = RGBColor(0x1F, 0x4F, 0xBF), RGBColor(0xB0, 0x35, 0x35), RGBColor(0x4E, 0x8A, 0x5A), RGBColor(0x00, 0x78, 0x8A)
TOKEN = re.compile(r'(//.*$)|("(?:\\.|[^"\\])*")|(\b[A-Za-z_]\w*\b)|(.)')


def wrap_code(line, width=80):
    """긴 줄은 공백에서 접고, 이어지는 줄은 들여쓰기를 더함"""
    out = []
    indent = len(line) - len(line.lstrip())
    pad = ' ' * (indent + 4)
    lead = '// ' if line.strip().startswith('//') else ''
    while len(line) > width:
        cut = line.rfind(' ', indent + 8, width)
        if cut < 0:
            break
        out.append(line[:cut])
        line = pad + lead + line[cut + 1:]
    return out + [line]


def code(lines, title=None, size=9):
    if title:
        p = doc.add_paragraph()
        set_font(p.add_run(title), size=9.5, bold=True, color=DARK)
        p.paragraph_format.space_after = Pt(2)
        p.paragraph_format.keep_with_next = True
    t = doc.add_table(rows=1, cols=1)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    c = t.rows[0].cells[0]
    shade(c, 'F6F8FA')
    cell_margins(c, 80, 80, 140, 140)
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
    wrapped = [w for ln in lines for w in wrap_code(ln.replace(chr(9), '    '))]
    for k, ln in enumerate(wrapped):
        p = c.paragraphs[0] if k == 0 else c.add_paragraph()
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = 1.1
        if not ln.strip():
            set_font(p.add_run(' '), name=CODE_FONT, size=size)
            continue
        for m in TOKEN.finditer(ln):
            text = m.group(0)
            color, bold = INK, False
            if m.group(1):
                color = C_COM
            elif m.group(2):
                color = C_STR
            elif m.group(3):
                if text in KEYWORDS:
                    color, bold = C_KEY, True
                elif text[0].isupper():
                    color = C_TYPE
            set_font(p.add_run(text), name=CODE_FONT, size=size, color=color, bold=bold)
    set_col_widths(t, [CONTENT_W])
    keep_row_together(t.rows[0])
    spacer(4)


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
MAKER = COVER.get('길찾기_제작자', '')
JUNIOR = '학부 후배(1학년 %s)' % MAKER if MAKER else '학부 후배'

h1('1. 프로젝트 필요성 및 개요', new_page=True)
h2('1.1 개발 이유')
bullets(['에브리타임에는 시간표 마법사가 있다. 시간이 겹치지 않는 조합을 자동으로 만들어 준다',
         '우리 학교 지도와 건물 사이 동선, 점심시간, 공강을 기준으로 시간표를 정해 주는 기능은 없다',
         '이 기능을 넣은 시간표 마법사를 직접 만들었다'])
h2('1.2 목적과 사용자')
bullets(['목적: 과목과 분반을 담고 우선순위를 고르면 추천 시간표 3개와 요일별 이동 경로를 보여 준다. 가능한 시간표 전체도 목록으로 볼 수 있다',
         '사용자는 울산대에서 수강신청을 준비하는 학생이다',
         '이런 학생에게 필요하다: 건물 이동을 줄이고 싶은 학생, 등교일을 줄이고 싶은 학생, 점심시간을 확보하고 싶은 학생'])
h2('1.3 필요한 기능과 이 앱의 해결')
table(['필요한 기능', '이 앱의 해결'], [
    ['우리 학교 건물 사이 이동 반영', '강의실 사이 걷는 시간과 층 이동 시간을 계산해 우선순위에 반영'],
    ['건물 안 층 이동 반영', '강의실 번호 7-615를 7호관 6층으로 읽는다. 엘리베이터가 없으면 계단 시간으로 계산'],
    ['점심시간, 공강 기준', '추천 2는 점심 확보, 추천 3은 우주공강 줄이기를 먼저 적용'],
    ['사람마다 다른 기준', '조건 카드를 누른 순서가 우선순위가 된다'],
    ['내가 들을 수 있는 과목만 찾기', '필터 시트로 이수구분, 학년, 트랙, 교양 영역, 요일, 학점을 골라 목록을 좁힌다'],
    ['이동 경로 확인', '요일별 이동 경로를 캠퍼스 지도 위에 그린다'],
    ['추천 밖 시간표도 보기', '겹치지 않는 모든 조합을 미니 시간표 목록으로 보고, 정렬해서 고른다'],
], [5.5, 10.5], size=9.5)

# =====================================================================
# 2. 관련 앱 소개
# =====================================================================
h1('2. 관련 앱 소개와 차별성')
table(['앱·서비스', '기능', '한계'], [
    ['에브리타임 시간표', '강의 검색, 시간표 작성, 시간표 마법사(조합 자동 생성)', '우리 학교 지도, 동선, 점심시간, 공강 기준 기능이 없다'],
    ['UWIN', '수강신청, 신청한 시간표 확인', '분반 조합을 비교하거나 추천하지 않는다'],
    ['네이버 지도, 카카오맵', '두 지점 사이 도보 경로와 시간', '시간표와 연결되지 않는다. 건물 안 층 이동을 모른다'],
    ['울산대 캠퍼스 길찾기 (uou-campus.site)', JUNIOR + '가 만든 웹사이트. 건물 사이 최소 시간 안내', '시간표와 연결되지 않는다. 이 앱은 제작자의 허락을 받아 보행 길 데이터와 최소 시간 계산식을 쓴다'],
], [4.2, 5.8, 6.0], size=9.5)
table(['기능', '에타', 'UWIN', '지도 앱', '이 앱'], [
    ['분반 조합 자동 생성', 'O', 'X', 'X', 'O'],
    ['강의실 사이 이동 시간 계산', 'X', 'X', '직접 검색', 'O'],
    ['점심·공강 기준 추천', 'X', 'X', 'X', 'O'],
    ['요일별 이동 경로 지도', 'X', 'X', '직접 검색', 'O'],
], [5.6, 2.0, 2.0, 2.6, 3.8], size=9.5, align_center_cols=(1, 2, 3, 4))
para('차별점')
bullets(['강의실의 호관, 층, 걷는 거리로 시간표를 평가한다',
         '점수를 섞지 않고 내가 고른 순서대로 앞 기준부터 거른다. 결과가 왜 그렇게 나왔는지 설명할 수 있다',
         '추천 3개, 큰 시간표, 요일별 이동 경로 지도를 한 화면에서 비교한다',
         '추천 3개에 없는 조합도 전체 목록에서 골라 같은 화면에서 확인한다'])

# =====================================================================
# 3. 개발 앱의 구조와 실행 과정
# =====================================================================
h1('3. 앱 구조와 실행 과정')
h2('3.1 실행 과정')
figure('flow.png', '그림 1. 메인에서 마법사 3단계를 거쳐 결과를 메인으로 돌려준다', width_cm=12.5)
bullets(['메인: 저장된 시간표, 오늘 카드, 이동 경로 지도를 보여 준다. 시간표가 없으면 시작 버튼만 보인다',
         '1단계 과목 담기: 개설강좌를 한 목록에서 필터로 좁혀 보고 과목을 담는다. 분반을 펼쳐 일부만 남길 수 있다',
         '2단계 조건 고르기: 조건 카드를 누른 순서가 우선순위가 된다',
         '3단계 결과: 추천 1·2·3 탭으로 큰 시간표와 이동 경로 지도를 비교한다. "전체 보기"로 가능한 조합 전체에서 고를 수도 있다',
         '"이 시간표로 정하기"를 누르면 고른 시간표가 메인에 저장된다'])
h2('3.2 패키지와 클래스')
figure('classes.png', '그림 2. 화면(ui)은 계산·데이터(model)를 쓰고, model은 화면을 모른다', width_cm=15.5)
bullets(['model: 화면과 분리한 계산·데이터 클래스. JUnit 단위 테스트 57개로 확인한다',
         'ui: 액티비티 2개(MainActivity, WizardActivity), 단계별 Fragment 3개, 어댑터 2개(SubjectAdapter, CandidateAdapter), 지도 View, 미니 시간표 View',
         '단계 사이에서 공유하는 값(담은 과목, 우선순위, 추천 결과, 전체 조합, 고른 시간표)은 WizardViewModel에 둔다'])
h2('3.3 데이터')
table(['파일', '내용'], [
    ['res/raw/courses.txt', '개설강좌. 한 줄이 분반 하나. 월3, 수1·2 같은 교시를 시각으로 바꿔 읽는다'],
    ['res/raw/buildings.txt', '건물 40개의 좌표, 엘리베이터 여부, 건물 사이 걷는 시간(초)'],
    ['res/raw/campus_map.txt', '지도에 그리는 건물·길·녹지. OpenStreetMap 데이터'],
    ['timetable.txt (앱 내부 파일)', '정한 시간표. 한 줄이 수업 하나'],
], [4.6, 11.4], size=9.5)
para('개설강좌 데이터를 얻은 과정과 한계는 5.4에 정리한다')
code(method('CourseCatalog.java', 'private static List<Course> meetings('),
     '코드 1. CourseCatalog.meetings: "월7,8,수6" 같은 교시를 요일별 시각 블록으로 바꿈')

# =====================================================================
# 4. 주요 기능 및 UI
# =====================================================================
h1('4. 주요 기능 및 UI')
h2('4.1 메인 화면')
images([('01_empty.png', '시간표가 없을 때'), ('10_main_today.png', '오늘 카드와 시간표'), ('11_main_map.png', '아래로 스크롤: 이동 경로')], width_cm=4.9)
bullets(['시간표가 없으면 안내 문구와 "시간표 마법사" 버튼만 보인다',
         '시간표가 있으면 오늘 카드, 시간표, 이동 경로 지도 순서로 보인다',
         '오늘 카드: 오늘 수업을 시각순으로 적는다. 수업이 없거나 주말이면 "오늘은 수업이 없어요"',
         '지도: 요일 칩을 누르면 그날의 경로와 구간별 이동 목록이 바뀐다'])
code(method('TimetableStore.java', 'public static void save(') + method('TimetableStore.java', 'public static List<Course> load('),
     '코드 2. TimetableStore: 시간표를 앱 내부 파일에 저장하고 읽는다')
h2('4.2 1단계 과목 담기')
side_by_side('03_picked.png', '과목 담기', [
    '위쪽에 학기와 총 학점(전공·교양)을 보여 준다',
    '검색창으로 과목명, 과목번호, 교수 이름을 찾는다',
    '[필터] 버튼 옆에 켜진 조건이 칩으로 보인다. 칩의 ×를 누르면 그 조건이 빠진다',
    '전공필수, 전공선택, 교양필수, 교양선택 순으로 헤더를 나눠 한 목록에 보인다',
    '과목 카드를 누르면 지금 필터에 보이는 분반이 담긴다. 다시 누르면 빠진다',
    '기본 필터는 전공, 2학년, 컴공 트랙이다'], width_cm=5.4)
images([('04_sections.png', '분반 펼치기'), ('05_filter_major.png', '필터 시트: 전공'), ('05_filter_liberal.png', '교양을 켜면 영역이 나타난다')], width_cm=4.9)
bullets(['오른쪽 화살표로 분반을 펼쳐 필요 없는 분반만 뺀다. 분반을 모두 빼면 과목도 빠진다',
         '필터 시트에서 전공을 켜면 트랙, 교양을 켜면 교양 영역이 나타난다',
         '전공과 교양을 모두 끄면 두 그룹이 숨고 안내 문구가 보인다',
         '그룹이 숨겨질 때 그 그룹에서 고른 값도 지운다. 안 보이는 조건이 목록에 적용되지 않게 한다',
         '칩을 누를 때마다 목록과 "결과 N개 보기" 숫자가 바뀐다'])
para('필터 규칙')
bullets(['같은 조건 안에서는 하나만 맞아도 통과하고, 조건끼리는 모두 맞아야 통과한다'])
table(['조건', '판정 단위', '규칙'], [
    ['이수구분', '분반', '전공 또는 교양. 둘 다 고르면 전체'],
    ['학년', '과목', '고른 학년의 분반이 하나라도 있으면 그 과목을 보여 준다. 다른 학년 분반도 같이 보인다'],
    ['트랙', '과목', '고른 트랙의 분반이 하나라도 있으면 그 과목을 보여 준다. 다른 트랙 분반도 같이 보인다'],
    ['교양 영역', '분반', '고른 영역의 교양만 보인다'],
    ['요일', '분반', '그 요일에 수업이 있는 분반만 보인다'],
    ['학점', '분반', '고른 학점의 분반만 보인다'],
], [2.6, 2.4, 11.0], size=9.5)
bullets(['수강신청은 트랙과 상관없이 분반을 고를 수 있어서 트랙을 과목 단위로 판정한다',
         '예: 컴공 2학년 필터에서 모바일프로그래밍은 02분반(컴공), 03분반(AI), 01분반(3학년)이 모두 보인다'])
code(method('SectionFilter.java', 'public boolean matches(Section s, List<Section> courseSections)'),
     '코드 3. SectionFilter: 조건마다 과목 단위인지 분반 단위인지 나눠 판정')
code(method('WizardViewModel.java', 'public void togglePicked('), '코드 4. WizardViewModel: 과목 담기. picked는 과목번호에서 남긴 분반 번호들로 가는 목록')
bullets(['과목 목록은 SubjectAdapter(BaseAdapter)가 그린다. 행이 헤더·과목·분반 3종류라 getViewTypeCount가 3을 돌려준다',
         'notifyDataSetChanged에서 보여 줄 행 목록(rows)을 다시 만들고, getView는 행 종류에 맞는 레이아웃을 inflate한다'])
code(method('SubjectAdapter.java', 'public void notifyDataSetChanged()') + [''] + method('SubjectAdapter.java', 'public int getViewTypeCount()')
     + [''] + method('SubjectAdapter.java', 'public int getItemViewType(')
     + [''] + lines_between('SubjectAdapter.java', 'Row row = rows.get(position);', 'inflate(layout, parent, false);'),
     '코드 5. SubjectAdapter: 행 3종류를 한 ListView에 그린다 (10장)')
_xml = read(os.path.join(RES, 'layout', 'item_subject.xml'))
_b = next(i for i, l in enumerate(_xml) if 'tvName' in l)
code([l for l in dedent(_xml[1:_b + 6]) if l.strip()] + ['...'], '코드 6. item_subject.xml: 과목 카드 한 줄의 틀 (왼쪽 체크 아이콘, 가운데 과목명·정보)')
h2('4.3 2단계 조건 고르기')
side_by_side('06_condition.png', '조건 고르기', [
    '원하는 조건 카드를 누른 순서대로 1, 2, 3 번호가 붙는다',
    '고른 카드를 다시 누르면 빠지고 뒤 순위가 당겨진다',
    '"내 우선순위" 카드에 지금 순위가 보인다',
    '동선과 공강처럼 부딪히는 조건을 고르면 안내 문구가 나온다'], width_cm=5.4)
code(lines_between('StepConditionFragment.java', 'card.setOnClickListener', '});'), '코드 7. StepConditionFragment: 카드를 누른 순서가 우선순위')
h2('4.4 3단계 결과')
images([('07_result.png', '추천 1'), ('08_result_lunch.png', '추천 2'), ('09_map.png', '요일별 이동 경로')], width_cm=4.9)
bullets(['추천 1은 내 우선순위대로, 추천 2는 점심 확보, 추천 3은 우주공강 줄이기를 먼저 본다. 서로 다른 시간표 3개가 나온다 (기준은 4.5)',
         '위쪽에 등교 일수, 건물 이동 분, 오전 수업 시간을 한 줄로 보여 준다',
         '아래로 스크롤하면 요일 칩, 지도, 구간별 이동 목록이 나온다. 지도는 확대와 이동이 된다'])
para('전체 시간표 보기').paragraph_format.keep_with_next = True
bullets(['추천 탭 아래 "가능한 시간표 전체 N개 보기"를 누르면 겹치지 않는 모든 조합이 목록으로 나온다 (예: 과목 5개 담았을 때 72개)',
         '정렬 칩: 내 순위대로, 이동 적은 순, 등교일 적은 순, 오전 적은 순, 점심 확보, 공강 적은 순',
         '행을 누르면 위의 큰 시간표, 요약, 이동 경로 지도가 그 조합으로 바뀐다. 요약에 "목록에서 고른 조합"이 붙는다'])
images([('12_all_list.png', '"전체 보기" 목록 (등교일 적은 순)'), ('13_all_chosen.png', '목록에서 고른 시간표')], width_cm=4.9)

h2('4.5 추천 로직: 조건과 거르는 순서')
para('추천은 세 단계로 만든다')
bullets(['1) 조합 만들기: 과목마다 분반 하나씩 고른다. 시간이 겹치면 그 분반을 건너뛴다. 맞닿는 것(10:00 끝, 10:00 시작)은 겹침이 아니다. 최대 20000개',
         '2) 값 계산: 조합마다 아래 조건별 값을 한 번 계산한다. 모두 작을수록 좋다',
         '3) 거르기: 우선순위 기준을 앞에서부터 하나씩 적용해 후보를 줄이고 하나를 뽑는다'])
para('조건 3개 (2단계에서 고름)')
table(['조건', '줄이려는 것', '값', '같은 편으로 보는 범위'], [
    ['동선 우선', '수업 사이 이동 시간', '같은 날 이웃한 수업 사이 이동 시간(분)의 일주일 합', '최적보다 1.5분 이내'],
    ['공강 우선', '등교하는 요일 수', '수업이 하나라도 있는 요일 수', '같은 일수만'],
    ['오후 수업 우선\n(화면: 아침 수업은 피하고 싶어요)', '12시 전에 하는 수업', '12:00 이전에 걸친 수업 시간(분)의 합. 11:00~13:00 수업은 60분', '같은 시간만'],
], [3.8, 3.2, 6.0, 3.0], size=9)
para('추천 2·3 전용 기준 (2단계에서 고르지 않음)')
table(['기준', '줄이려는 것', '값', '같은 편으로 보는 범위'], [
    ['점심 확보 (추천 2)', '점심을 못 먹는 날', '수업 있는 날 중 11:00~14:00 안에 연속 60분 이상 빈 시간이 없는 날 수', '같은 날 수만'],
    ['우주공강 줄이기 (추천 3)', '하루 안 수업 사이 빈 시간', '같은 날 이웃한 수업 사이 공강(분)의 일주일 합', '같은 분만'],
], [3.8, 3.2, 6.0, 3.0], size=9)
para('거르는 방법')
bullets(['가중치를 섞은 점수가 아니다. 앞 기준이 항상 뒤 기준보다 먼저이다',
         '첫 기준에서 가장 좋은 값(동선은 +1.5분 이내)을 가진 조합만 남긴다',
         '남은 조합을 다음 기준으로 같은 방식으로 다시 거른다. 끝까지 반복한다',
         '순위에 고르지 않은 조건은 거르는 데 쓰지 않고, 남은 후보 사이 동점을 가를 때만 마지막에 쓴다'])
table(['추천', '기준 순서'], [
    ['추천 1', '내 1순위, 2순위, 3순위'],
    ['추천 2', '점심 확보, 내 1순위, 2순위, 3순위'],
    ['추천 3', '우주공강 줄이기, 내 1순위, 2순위, 3순위'],
], [3.0, 13.0], size=9.5)
code(lines_between('TimetableMaker.java', 'List<Candidate> keep = pool;', 'keep = next;') + ['}'], '코드 8. TimetableMaker.pick: 기준을 앞에서부터 적용해 후보를 줄인다')

h2('4.6 동선 우선의 구현: 이동 시간 계산')
bullets(['Candidate가 하루 수업을 시작 시각순으로 놓고, 이웃한 두 수업마다 이동 시간을 구해 일주일 합을 낸다',
         '같은 건물: 층 이동 시간만 더한다',
         '다른 건물: 내 층에서 1층까지 + 건물 사이 걷기 + 1층에서 다음 층까지',
         '층은 강의실 번호에서 읽는다. 7-615는 7호관 6층',
         '층 이동: 계단은 1층당 0.5분, 엘리베이터 건물은 1.5분. 둘 중 빠른 쪽을 쓴다',
         '건물 사이 걷는 시간: 캠퍼스 보행 길 데이터로 건물 쌍마다 최단 시간을 미리 계산해 buildings.txt에 넣어 둔다',
         '걷기 약 100m(1.5분) 차이는 같은 편으로 보고, 다음 기준이 정한다'])
code(method('Campus.java', 'public double minutes(') + [''] + method('Campus.java', 'private double floorMinutes('), '코드 9. Campus: 두 수업 사이 이동 시간(분)')

h2('4.7 수업 내용 활용')
table(['강의', '사용한 기술', '적용한 곳과 구현 방법'], [
    ['2장 위젯과 이벤트', 'EditText, TextWatcher, OnClickListener, Toast', '과목 검색창. 글자가 바뀔 때마다 afterTextChanged에서 목록을 다시 거른다. 카드·버튼은 OnClickListener, 안내 문구는 Toast'],
    ['3장 레이아웃', 'LinearLayout(weight), FrameLayout, ScrollView', '시간표. 요일 열의 weightSum을 보이는 시간(분)으로, 수업 블록의 layout_weight를 수업 길이(분)로 줘서 위치와 길이를 정한다(코드 10). 시간 숫자 위에 요일 열을 겹치는 데 FrameLayout(코드 11), 긴 화면은 ScrollView'],
    ['6장 액티비티와 인텐트', 'Intent, putExtra, 결과 받기', '메인에서 마법사를 열고, 마법사가 정한 수업 목록을 setResult로 돌려준다(코드 12)'],
    ['8장 리소스', 'string, selector, color state list, style', '문구는 strings.xml, 카드·탭 모양은 selector(bg_tab.xml), 탭 글자색은 color state list(tab_text.xml), 공통 모양은 themes.xml의 style'],
    ['10장 어댑터 뷰, 프래그먼트', 'ListView + BaseAdapter, Fragment', '과목 목록은 SubjectAdapter가 행 3종류(헤더, 과목, 분반)를 그린다(코드 5). 마법사 3단계는 WizardActivity가 Fragment를 교체한다'],
    ['11장 파일', 'openFileOutput, openFileInput', '정한 시간표를 앱 내부 파일 timetable.txt에 한 줄에 수업 하나씩 저장하고 읽는다(코드 2)'],
], [3.0, 4.0, 9.0], size=9)
code(method('TimetableController.java', 'private View gap(') + [''] + method('TimetableController.java', 'private View block('),
     '코드 10. TimetableController: 빈칸과 수업 블록의 layout_weight를 분 수로 준다 (3장)')
_xml = read(os.path.join(RES, 'layout', 'view_timetable.xml'))
_a = next(i for i, l in enumerate(_xml) if '<FrameLayout' in l)
_b = next(i for i, l in enumerate(_xml) if '</FrameLayout>' in l)
code(dedent(_xml[_a:_b + 1]), '코드 11. view_timetable.xml: 시간 숫자 위에 요일 열을 겹쳐 놓음 (3장 FrameLayout)')
code(lines_between('WizardActivity.java', 'setResult(RESULT_OK', 'finish();'), '코드 12. WizardActivity: 정한 수업 목록을 메인에 돌려준다 (6장)')
h2('4.8 이동 경로 지도 그리기')
bullets(['RouteMapView는 View를 상속해 onDraw에서 Canvas로 직접 그린다',
         '건물 외곽선, 길, 녹지는 campus_map.txt에서 읽은 좌표를 화면 비율로 바꿔 Path로 그린다',
         '그리는 순서는 녹지, 길, 건물, 호관 번호, 그날의 이동 선이다. 뒤에 그린 것이 위에 덮인다',
         '두 손가락 확대는 ScaleGestureDetector, 한 손가락 이동은 GestureDetector의 onScroll로 받는다'])
code(lines_between('RouteMapView.java', 'scaler = new ScaleGestureDetector', 'scaler.setQuickScaleEnabled(true);'),
     '코드 13. RouteMapView: 두 손가락 위치를 중심으로 확대')
h2('4.9 사용하기 편하도록 한 설계')
table(['상황', '설계'], [
    ['과목을 찾을 때', '전공, 2학년, 컴공 트랙을 기본 필터로 열어 처음부터 내 과목만 보인다. 필터 조건은 칩으로 보이고 ×로 바로 빼며, 바꿀 때마다 "결과 N개 보기" 숫자가 바뀐다'],
    ['우선순위를 정할 때', '순서를 따로 입력하지 않고 조건 카드를 누른 순서가 우선순위가 된다. 부딪히는 조건은 안내 문구로 알려 준다'],
    ['시간표를 고를 때', '추천 3개와 전체 목록을 한 화면에서 비교하고, 목록에서 고르면 시간표와 이동 경로가 바로 바뀐다'],
    ['이동 경로를 볼 때', '요일 칩으로 날짜를 바꾸고 지도는 확대와 이동이 된다. 같은 색이 시간표와 지도에서 같은 과목을 가리킨다'],
], [3.4, 12.6], size=9.5)
para('수업 밖에서 쓴 것: BottomSheetDialog와 Chip(필터 시트, 전체 시간표 목록), RecyclerView(전체 시간표 목록), ViewModel(단계 사이 상태 공유), Canvas 커스텀 View(RouteMapView, MiniTimetableView), 두 손가락 확대(ScaleGestureDetector), 다익스트라 최단 경로(CampusMap.route)')

# =====================================================================
# 5. 프로젝트 진행 후기 (AI 활용)
# =====================================================================
_seen = {}
with open(os.path.join(RES, 'raw', 'courses.txt'), encoding='utf-8') as _f:
    for _line in _f:
        _c = _line.strip().split(chr(9))
        if len(_c) >= 8 and _c[7].strip():   # 앱(CourseCatalog)이 건너뛰는 시간 없는 줄은 세지 않음
            _seen[_c[1]] = _c[0].startswith('전')   # 과목번호 하나를 한 번만 셈. 분반마다 이수구분이 달라도 같은 과목
COURSE_COUNT = (sum(1 for v in _seen.values() if v), sum(1 for v in _seen.values() if not v))

h1('5. 프로젝트 진행 후기')
h2('5.1 사용한 AI')
bullets(['Claude Code(Anthropic Claude)를 쓴다',
         '앱 목적, 3단계 화면 흐름, 추천 기준은 내가 정한다',
         '필요한 기능이나 막힌 부분을 말하면 AI가 선택지를 제안하거나 코드를 작성한다',
         '결과를 에뮬레이터에서 직접 확인하고, 마음에 들지 않는 부분은 다시 요청해서 고친다',
         '파트너로서 대체로 만족한다. 정한 방향을 구현해 주고, 점심·공강 순서처럼 내가 놓친 선택지를 되물어 줘서 도움이 됐다',
         '아쉬운 점은 에브리타임 불러오기처럼 만든 뒤에야 쓸 수 없다고 판단한 기능이 있었다는 것이다. 이후에는 구현 전에 쓸 수 있는지부터 확인한다'])
h2('5.2 AI 활용 사례')
para('추천 2·3').paragraph_format.keep_with_next = True
bullets(['나: 점심 확보와 우주공강 줄이기를 추천 2, 3의 기준으로 넣기로 했다. 구현해 줘.', 'AI: 순서(앞/뒤), 2단계 카드 노출 여부, 수업 있는 날 기준인지 되물었다.', '반영: 점심/공강을 먼저 보고 내 순위는 그다음으로 했다. 2단계 카드에는 넣지 않았다.'])
para('학점·교양').paragraph_format.keep_with_next = True
bullets(['나: 수업 데이터에 학점을 넣고 총 학점을 보여 주기로 했다. 구현해 줘.', 'AI: Section에 학점을 추가하고 전공/교양 탭으로 나누자고 제안했다.', '반영: 과목 카드에 학점, 위쪽에 총·전공·교양 학점을 표시했다.'])
para('에타 불러오기').paragraph_format.keep_with_next = True
bullets(['나: 에브리타임 링크 불러오기가 안 된다. 원인이 뭐야?', 'AI: 서버는 정상이고 링크 형식을 인식하지 못한 것이 원인이라고 설명했다.', '반영: 인식을 고쳤다. 분반 후보로 쓸 수 없어 불러오기 기능을 뺐다(5.4).'])
para('결과 화면').paragraph_format.keep_with_next = True
bullets(['나: 추천 밑 설명은 빼고 추천 1~3 버튼을 카드 모양으로 바꾸기로 했다. 수정해 줘.', 'AI: 설명 줄을 지우고 탭을 "추천 N + 이름" 카드로 바꿨다.', '반영: 작은 설명 없이 큰 탭과 한 줄 요약만 남겼다.'])
para('코드 리뷰').paragraph_format.keep_with_next = True
bullets(['나: 과제 조건에 맞는지, 하드코딩이나 중복이 있는지 리뷰해 줘.', 'AI: 화면 회전 시 시간표 소실, 저장 안 됨, 순서에 기대는 코드를 지적했다.', '반영: 세로 고정, 파일 저장을 추가했다.'])
para('메인 화면').paragraph_format.keep_with_next = True
bullets(['나: 메인 화면이 휑하다. 어떻게 바꾸면 좋을까?', 'AI: 오늘 카드, 주간 요약, 메뉴 등 후보를 제시했다.', '반영: 오늘 카드, 앱 제목, 이동 경로 지도를 직접 골랐다. 지도 코드는 RouteSection으로 모아 3단계와 같이 쓴다.'])
h2('5.3 역할과 검증')
table(['구분', '내용'], [
    ['AI', '구현 방법 제안, 코드 작성·수정, 단위 테스트 작성, 코드 리뷰, 문서 초안'],
    ['나', '주제·기능·화면 흐름·추천 기준 정하기, 선택지 고르기, 결과 확인과 수정 요청, 에뮬레이터 실행 확인'],
    ['검증', '단위 테스트 57개 통과(필터 규칙, 추천 로직, 데이터 읽기 포함). 에뮬레이터에서 과목 담기, 필터, 조건, 결과, 메인, 앱 재실행까지 확인. Lint 검사 통과'],
], [2.6, 13.4], size=9.5)
h2('5.4 수강 정보를 가져오는 방법 (고찰)')
para('목표')
bullets(['에브리타임과 UWINS의 수강 정보를 앱이 직접 가져와 과목 후보를 채우려 했다'])
para('에브리타임에서 막힌 점')
bullets(['전체 강의 목록은 로그인이 필요한 화면이라 앱에서 읽을 수 없었다',
         '대안으로 시간표 공유 링크 불러오기를 만들어 봤다. 링크 형식을 인식하지 못하는 문제를 고쳐 불러오기는 됐다',
         '그러나 공유된 시간표는 분반이 하나로 정해져 있다. 마법사에는 과목마다 고를 수 있는 분반 후보가 필요하다',
         '후보로 쓸 수 없어서 불러오기 기능을 뺐다'])
para('UWINS에서 막힌 점')
bullets(['강의시간 조회 표를 앱이 바로 가져올 방법을 찾지 못했다'])
para('우회 방법')
bullets(['UWINS 표를 복사해 res/raw/courses.txt에 붙여넣고, 앱이 이 파일을 읽게 했다',
         '학기가 바뀌면 이 파일만 새 표로 바꾸면 된다. 코드는 고치지 않는다'])
h2('5.5 한계와 개선')
bullets(['개설강좌는 직접 갱신한다. courses.txt(전공 %d과목, 교양 %d과목)를 새 학기 표로 다시 붙여넣어야 하고, 학교 강의 정보가 바뀌어도 앱이 알지 못한다' % COURSE_COUNT,
         '개선: 학교가 공개 연동 방법을 제공하면 읽는 부분(CourseCatalog)만 바꿔서 연결할 수 있다',
         '교양은 영역마다 일부 분반만 넣는다. UWINS에는 분반이 더 있는 교양 과목이 있다',
         '학년이 다른 분반도 신청할 수 있다고 보고 학년을 과목 단위로 판정한다. 학교 규정으로 확인하지 못한 가정이다',
         '조합은 20000개까지만 만든다. 과목과 분반이 아주 많으면 뒤쪽 조합은 보지 못한다. 전체 목록에는 이 경우 안내가 뜬다'])

doc.save(OUT)
print('saved', OUT)
