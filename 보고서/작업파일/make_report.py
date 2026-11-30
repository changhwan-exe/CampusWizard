# 프로젝트 보고서(.docx) 만들기
# 순서: 1) gradlew testDebugUnitTest  (app/build/report_numbers.txt 에 결과 수치 생성)
#       2) python 보고서/작업파일/make_diagrams.py
#       3) python 보고서/작업파일/make_report.py  -> 보고서/CampusWizard_보고서.docx
# 코드 발췌는 실제 소스 파일에서 그때그때 읽어 오므로 코드를 고친 뒤 다시 실행하면 보고서도 맞춰짐
import os
import re

from docx import Document
from docx.enum.section import WD_ORIENT
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
SRC = os.path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'changhwan', 'campuswizard')
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res')
IMG = os.path.join(HERE, 'img')
OUT = os.path.join(os.path.dirname(HERE), 'CampusWizard_보고서.docx')

BODY_FONT = '맑은 고딕'
CODE_FONT = 'Consolas'
PRIMARY = RGBColor(0x5B, 0x4C, 0xF0)
INK = RGBColor(0x19, 0x1F, 0x28)
SUB = RGBColor(0x6E, 0x76, 0x82)

doc = Document()

# ---------------- 기본 서식 ----------------
sec = doc.sections[0]
sec.page_width, sec.page_height = Cm(21), Cm(29.7)
sec.left_margin = sec.right_margin = Cm(2.0)
sec.top_margin = sec.bottom_margin = Cm(2.0)
CONTENT_W = 17.0  # cm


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


style = doc.styles['Normal']
style.font.name = BODY_FONT
style.font.size = Pt(10)
style.element.rPr.rFonts.set(qn('w:eastAsia'), BODY_FONT)
style.paragraph_format.space_after = Pt(4)
style.paragraph_format.line_spacing = 1.3

for level, size, before, after in [(1, 16, 18, 8), (2, 13, 12, 6), (3, 11, 10, 4)]:
    st = doc.styles['Heading %d' % level]
    st.font.name = BODY_FONT
    st.font.size = Pt(size)
    st.font.bold = True
    st.font.color.rgb = INK if level > 1 else PRIMARY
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


def shade(cell, color):
    tcPr = cell._element.get_or_add_tcPr()
    shd = OxmlElement('w:shd')
    shd.set(qn('w:val'), 'clear')
    shd.set(qn('w:color'), 'auto')
    shd.set(qn('w:fill'), color)
    tcPr.append(shd)


def cell_margins(cell, top=60, bottom=60, left=100, right=100):
    tcPr = cell._element.get_or_add_tcPr()
    mar = OxmlElement('w:tcMar')
    for k, v in (('top', top), ('bottom', bottom), ('start', left), ('end', right)):
        el = OxmlElement('w:' + k)
        el.set(qn('w:w'), str(v))
        el.set(qn('w:type'), 'dxa')
        mar.append(el)
    tcPr.append(mar)


def no_borders(table):
    tblPr = table._element.tblPr
    borders = OxmlElement('w:tblBorders')
    for b in ('top', 'left', 'bottom', 'right', 'insideH', 'insideV'):
        el = OxmlElement('w:' + b)
        el.set(qn('w:val'), 'nil')
        borders.append(el)
    tblPr.append(borders)


def set_col_widths(table, widths_cm):
    table.autofit = False
    for row in table.rows:
        for i, w in enumerate(widths_cm):
            row.cells[i].width = Cm(w)


# ---------------- 쓰기 도우미 ----------------
def h1(text):
    doc.add_heading(text, level=1)


def h2(text):
    doc.add_heading(text, level=2)


def h3(text):
    doc.add_heading(text, level=3)


def para(text, bold_prefix=None, size=None, color=None, align=None, italic=False):
    p = doc.add_paragraph()
    if bold_prefix:
        r = p.add_run(bold_prefix)
        set_font(r, size=size, bold=True, color=color)
    add_rich(p, text, size=size, color=color)
    if italic:
        for r in p.runs:
            r.italic = True
    if align == 'center':
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    return p


def add_rich(p, text, size=None, color=None):
    # **굵게** 와 `코드` 표시를 지원
    for part in re.split(r'(\*\*[^*]+\*\*|`[^`]+`)', text):
        if not part:
            continue
        if part.startswith('**'):
            r = p.add_run(part[2:-2])
            set_font(r, size=size, bold=True, color=color)
        elif part.startswith('`'):
            r = p.add_run(part[1:-1])
            set_font(r, name=CODE_FONT, size=(size or 10) - 0.5, color=RGBColor(0x43, 0x37, 0xC9))
        else:
            r = p.add_run(part)
            set_font(r, size=size, color=color)


def bullets(items, numbered=False):
    for i, it in enumerate(items):
        if numbered:
            p = doc.add_paragraph()
            p.paragraph_format.left_indent = Cm(0.9)
            p.paragraph_format.first_line_indent = Cm(-0.6)
            add_rich(p, '**%d.** ' % (i + 1) + it)
        else:
            p = doc.add_paragraph(style='List Bullet')
            add_rich(p, it)
        p.paragraph_format.space_after = Pt(2)


def table(header, rows, widths, header_fill='EFEDFF', size=9):
    t = doc.add_table(rows=1 + len(rows), cols=len(header))
    t.style = 'Table Grid'
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, h in enumerate(header):
        c = t.rows[0].cells[i]
        c.text = ''
        p = c.paragraphs[0]
        add_rich(p, '**' + h + '**' if h else '', size=size)
        shade(c, header_fill)
        cell_margins(c)
    for r, row in enumerate(rows):
        for i, val in enumerate(row):
            c = t.rows[r + 1].cells[i]
            c.text = ''
            lines = str(val).split('\n')
            for k, ln in enumerate(lines):
                p = c.paragraphs[0] if k == 0 else c.add_paragraph()
                p.paragraph_format.space_after = Pt(0)
                p.paragraph_format.line_spacing = 1.15
                add_rich(p, ln, size=size)
            cell_margins(c)
    set_col_widths(t, widths)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)
    return t


def code(lines, title=None, size=8.5):
    if title:
        p = doc.add_paragraph()
        r = p.add_run(title)
        set_font(r, size=8.5, bold=True, color=SUB)
        p.paragraph_format.space_after = Pt(1)
        p.paragraph_format.keep_with_next = True
    t = doc.add_table(rows=1, cols=1)
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    c = t.rows[0].cells[0]
    shade(c, 'F5F6F8')
    cell_margins(c, 80, 80, 140, 140)
    tblPr = t._element.tblPr
    borders = OxmlElement('w:tblBorders')
    for b in ('top', 'left', 'bottom', 'right'):
        el = OxmlElement('w:' + b)
        el.set(qn('w:val'), 'single')
        el.set(qn('w:sz'), '4')
        el.set(qn('w:color'), 'D0D5DD')
        borders.append(el)
    tblPr.append(borders)
    c.text = ''
    for k, ln in enumerate(lines):
        p = c.paragraphs[0] if k == 0 else c.add_paragraph()
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = 1.0
        r = p.add_run(ln.replace('\t', '    ') if ln else ' ')
        set_font(r, name=CODE_FONT, size=size, color=INK)
    set_col_widths(t, [CONTENT_W])
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def images(items, width_cm=5.0, caption_size=8.5):
    """items: [(파일이름, 설명), ...] 를 한 줄에 나란히"""
    t = doc.add_table(rows=2, cols=len(items))
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    no_borders(t)
    for i, (name, cap) in enumerate(items):
        c = t.rows[0].cells[i]
        c.text = ''
        p = c.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.add_run().add_picture(os.path.join(IMG, name), width=Cm(width_cm))
        c2 = t.rows[1].cells[i]
        c2.text = ''
        p2 = c2.paragraphs[0]
        p2.alignment = WD_ALIGN_PARAGRAPH.CENTER
        add_rich(p2, cap, size=caption_size, color=SUB)
    set_col_widths(t, [CONTENT_W / len(items)] * len(items))
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def figure(name, caption, width_cm=CONTENT_W):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.add_run().add_picture(os.path.join(IMG, name), width=Cm(width_cm))
    c = doc.add_paragraph()
    c.alignment = WD_ALIGN_PARAGRAPH.CENTER
    add_rich(c, caption, size=8.5, color=SUB)


def page_break():
    doc.add_paragraph().add_run().add_break(WD_BREAK.PAGE)


# ---------------- 소스 코드 발췌 ----------------
def read(path):
    with open(path, encoding='utf-8') as f:
        return f.read().split('\n')


def method(file, signature, keep=None, drop_comments=False, max_lines=None):
    """signature 가 있는 줄부터 중괄호가 닫힐 때까지. 들여쓰기는 메서드 기준으로 맞춤"""
    lines = read(os.path.join(SRC, file))
    start = next(i for i, l in enumerate(lines) if signature in l)
    # 바로 위 주석 줄도 같이
    while start > 0 and lines[start - 1].strip().startswith('//'):
        start -= 1
    depth, end, opened = 0, start, False
    for i in range(start, len(lines)):
        depth += lines[i].count('{') - lines[i].count('}')
        if '{' in lines[i]:
            opened = True
        if opened and depth <= 0:
            end = i
            break
    chunk = lines[start:end + 1]
    indent = min(len(l) - len(l.lstrip()) for l in chunk if l.strip())
    chunk = [l[indent:] for l in chunk]
    if drop_comments:
        chunk = [l for l in chunk if not l.strip().startswith('//')]
    if max_lines and len(chunk) > max_lines:
        chunk = chunk[:max_lines - 1] + ['    ... (생략)']
    return chunk


def lines_between(file, start_marker, end_marker, base=SRC, include_end=True):
    lines = read(os.path.join(base, file))
    s = next(i for i, l in enumerate(lines) if start_marker in l)
    e = next(i for i in range(s + 1, len(lines)) if end_marker in lines[i])
    chunk = lines[s:e + 1 if include_end else e]
    indent = min(len(l) - len(l.lstrip()) for l in chunk if l.strip())
    return [l[indent:] for l in chunk]


# ---------------- 결과 수치 ----------------
NUM_FILE = os.path.join(ROOT, 'app', 'build', 'report_numbers.txt')
numbers = read(NUM_FILE)
summary_line = numbers[0]


def result(free, prio, stairs):
    for ln in numbers[1:]:
        if ln.startswith(free + ' / ' + prio + ' / 계단 피하기 ' + stairs):
            return ln
    raise KeyError((free, prio, stairs))


def parse_result(ln):
    count = re.search(r'-> (\d+)개', ln).group(1)
    m = re.search(r'1위: (\d+)m, (\d+)분, 등교 (\d+)일, 계단 (\d+)층, 최고 (\d+)층, 빠듯 (\d+), 첫 교시 (\d+)', ln)
    rush_rank = re.search(r'처음 나오는 순위: (-?\d+)', ln).group(1)
    picks = re.search(r'점수 [\d.]+ \| (.*?)\| 빠듯한', ln).group(1).strip().rstrip(';')
    return dict(count=count, dist=m.group(1), minutes=m.group(2), days=m.group(3), stairs=m.group(4),
                maxfloor=m.group(5), first=m.group(7), rush_rank=rush_rank, picks=picks)


m_sum = re.search(r'과목 (\d+)개, 분반 (\d+)개, 시간을 따지기 전 조합 (\d+)개', summary_line)
N_COURSE, N_BUNDLE, N_COMBO = m_sum.group(1), m_sum.group(2), m_sum.group(3)
R_NONE = parse_result(result('공강 없음', '동선 우선', 'OFF'))
R_FRI = parse_result(result('금 공강', '동선 우선', 'OFF'))
R_FRI_ST = parse_result(result('금 공강', '동선 우선', 'ON'))
R_FRI_FREE = parse_result(result('금 공강', '공강 우선', 'OFF'))
R_FRI_LATE = parse_result(result('금 공강', '늦게 시작', 'OFF'))

# =====================================================================
# 표지
# =====================================================================
for _ in range(4):
    doc.add_paragraph()
para('모바일 프로그래밍 기말 텀프로젝트 보고서', size=13, color=SUB, align='center')
p = para('장소 기반 시간표 마법사', size=30, color=PRIMARY, align='center')
p.runs[0].bold = True
para('CampusWizard', size=16, color=INK, align='center')
doc.add_paragraph()
para('강의실이 있는 호관과 층, 엘리베이터까지 따져서', size=12, color=INK, align='center')
para('강의실 사이를 덜 걷는 시간표를 추천하는 안드로이드 앱', size=12, color=INK, align='center')
for _ in range(4):
    doc.add_paragraph()
t = doc.add_table(rows=5, cols=2)
t.alignment = WD_TABLE_ALIGNMENT.CENTER
t.style = 'Table Grid'
for i, (k, v) in enumerate([('과목', '모바일 프로그래밍 (2026년 2학기)'), ('학과', '[학과 입력]'),
                            ('학번', '[학번 입력]'), ('이름', '[이름 입력]'), ('제출일', '2026년 12월 [  ]일')]):
    t.rows[i].cells[0].text = ''
    add_rich(t.rows[i].cells[0].paragraphs[0], '**' + k + '**', size=11)
    shade(t.rows[i].cells[0], 'EFEDFF')
    t.rows[i].cells[1].text = ''
    add_rich(t.rows[i].cells[1].paragraphs[0], v, size=11)
    for c in t.rows[i].cells:
        cell_margins(c, 100, 100, 160, 160)
set_col_widths(t, [3.5, 8.5])
page_break()

# =====================================================================
# 목차
# =====================================================================
h1('목차')
toc = [
    '1. 프로젝트 필요성 및 개요',
    '2. 관련 앱 소개와 차별성',
    '3. 앱의 구조와 실행 과정',
    '4. 주요 기능과 사용자 인터페이스(UI)',
    '5. 배운 교과내용 활용 (9가지)',
    '6. 실행 결과와 테스트',
    '7. 수업 밖에서 추가로 공부해서 쓴 기술',
    '8. 한계와 개선 방향',
    '9. 개발 과정에서 겪은 문제와 해결',
    '부록. 빌드·실행 방법과 파일 목록',
]
for item in toc:
    para(item, size=11)
page_break()

# =====================================================================
# 1. 필요성 및 개요
# =====================================================================
h1('1. 프로젝트 필요성 및 개요')
h2('1.1 개발 동기와 필요성')
para('수강신청을 준비할 때 많은 학생이 에브리타임의 **시간표 마법사**로 가능한 시간표 조합을 미리 만들어 봅니다. '
     '시간표 마법사는 과목을 담으면 **시간이 겹치지 않는 조합**을 만들어 주지만, 강의실이 **어느 건물 몇 층**에 있는지는 따지지 않습니다.')
para('울산대학교는 호관이 수십 개이고 캠퍼스가 넓으며 언덕이 많습니다. 수업 사이 쉬는 시간은 10분뿐이라, '
     '연강 사이에 캠퍼스 끝에서 끝으로 가야 하거나 엘리베이터가 없는 건물의 높은 층으로 올라가야 하면 지각하기 쉽습니다. '
     '시간만 보면 "좋은 시간표"인데, 실제로 다녀 보면 매일 뛰어다녀야 하는 시간표가 생깁니다.')
para('그래서 시간표 조합을 만들 때 **강의실 위치(호관), 층, 엘리베이터 유무**까지 계산에 넣어, 실제로 다니기 편한 시간표를 추천하는 앱이 필요하다고 생각했습니다.')

h2('1.2 앱의 목적과 주요 사용자')
table(['구분', '내용'], [
    ['목적', '듣고 싶은 과목의 분반을 담으면, 시간이 겹치지 않는 조합을 모두 만든 뒤\n**강의실 사이 이동 시간(걷기 + 층 이동)**, 공강 요일, 첫 수업 시간으로 점수를 매겨 순위대로 보여 줍니다.'],
    ['주요 사용자', '수강신청을 준비하는 울산대학교 학부생\n특히 여러 호관을 오가는 학생, 연강이 많은 학생, 계단 오르기가 힘든 학생(부상·장애)'],
], [3, 14])

h2('1.3 해결하려는 문제')
bullets([
    '**시간만 보는 조합**: 기존 도구는 시간 겹침만 확인해서, 강의실 사이가 먼 조합과 가까운 조합을 구분하지 못합니다.',
    '**쉬는 시간 10분 안에 갈 수 있는지 모름**: 연강인데 이동이 10분을 넘는 구간을 미리 알 수 없습니다.',
    '**층과 엘리베이터**: 같은 거리라도 엘리베이터가 없는 건물의 5층 강의실은 더 오래 걸리고 힘듭니다.',
    '**입력이 번거로움**: 분반마다 과목명, 요일, 교시, 강의실을 하나하나 입력하기 귀찮습니다.',
])

h2('1.4 기대 효과')
bullets([
    '일주일 동안 강의실 사이를 걷는 거리와 시간이 줄어듭니다(6장 실행 결과 참고).',
    '"빠듯해요" 경고로 쉬는 시간 안에 이동하기 어려운 연강을 수강신청 **전에** 피할 수 있습니다.',
    '"계단 오르기 피하기"를 켜면 엘리베이터가 있는 건물이나 낮은 층 강의실을 우선해서, 몸이 불편한 학생에게도 도움이 됩니다.',
    '공강 요일, 늦게 시작 같은 조건을 바꿔 가며 1위가 어떻게 바뀌는지 바로 비교할 수 있습니다.',
    'UWIN 엑셀이나 시간표 캡처 이미지를 불러오면 입력 시간이 크게 줄어듭니다.',
])

h2('1.5 주제를 정한 과정')
para('중간 기획에서는 로또 번호 시뮬레이터 앱을 정했지만, 중간 평가에서 "기능이 너무 쉽다"는 의견을 받았습니다. '
     '그래서 직접 겪은 불편함(연강 사이에 먼 호관으로 뛰어간 경험)에서 출발해, **조합 탐색 + 점수 계산**이라는 알고리즘이 들어가는 '
     '"장소 기반 시간표 마법사"로 다시 기획했습니다.')

h2('1.6 개발 과정')
para('주제를 정한 뒤 설계 → 구현 → 다듬기 → 확인 순서로 만들었습니다.')
table(['단계', '한 일'], [
    ['1. 주제 선정', '중간 기획(로또 시뮬레이터) → 피드백("기능이 너무 쉽다") → 장소 기반 시간표 마법사로 재기획'],
    ['2. 설계', '화면 3개(과목 담기 → 조건 → 결과)와 Intent로 넘길 데이터(한 줄 문자열) 정하기, 점수 공식과 가중치 정하기'],
    ['3. 기본 구현', 'ListView 분반 목록, 분반 추가 대화상자, 조합 재귀 탐색 + 가지치기, GridView 시간표, ViewPager2 결과'],
    ['4. UI 전면 개편', '교수님 예제 같은 기본 버튼·회색 격자 화면을 카드, 단계 표시, 블록 시간표, 순위 탭, 동선 지도로 바꿈 (4장 첫 그림)'],
    ['5. 강의실 표기와 층', '학교 표기(7-211)로 입력, 호수에서 층 계산, 건물별 엘리베이터와 층 이동 시간, 계단 피하기'],
    ['6. 불러오기', 'UWIN 엑셀, 캡처 이미지 글자 인식, 에브리타임 링크. 월·수 분반 묶음'],
    ['7. 확인과 수정', '단위 테스트 11개, 에뮬레이터 실행 확인, 코드 리뷰로 찾은 문제 수정(9장)'],
], [3.2, 13.8])

# =====================================================================
# 2. 관련 앱
# =====================================================================
h1('2. 관련 앱 소개와 차별성')
h2('2.1 에브리타임 시간표 마법사')
para('대학생들이 가장 많이 쓰는 시간표 앱입니다. 과목을 담으면 시간이 겹치지 않는 조합을 만들어 주고, 공강 요일 같은 시간 조건을 걸 수 있습니다. '
     '친구와 시간표를 공유하는 기능도 있습니다.')
para('**한계**: 강의실 위치는 조합을 고르는 기준에 들어가지 않습니다. 시간 조건이 같으면 강의실이 멀든 가깝든 똑같이 취급합니다.')
h2('2.2 UWIN 수강신청 시스템 (학교)')
para('수강신청과 내 시간표 조회를 하는 공식 시스템이며, 신청한 시간표를 **엑셀 파일로 내려받을 수** 있습니다. 강의실(예: 19-509)도 함께 나옵니다.')
para('**한계**: 신청을 마친 뒤 확인하는 용도라, 여러 분반 조합을 비교하거나 추천하는 기능은 없습니다.')
h2('2.3 지도 앱의 도보 길찾기 (네이버 지도, 카카오맵 등)')
para('두 지점 사이 도보 경로와 시간을 알려 줍니다.')
para('**한계**: 시간표와 연결되어 있지 않아, 강의실 쌍마다 직접 검색해야 합니다. 건물 안 층 이동과 엘리베이터는 알 수 없습니다.')

h2('2.4 비교표')
table(['기능', '에타 시간표 마법사', 'UWIN', '지도 앱', '이 앱'], [
    ['분반 조합 자동 생성', 'O', 'X', 'X', 'O (재귀 탐색 + 가지치기)'],
    ['공강 요일 조건', 'O', 'X', 'X', 'O (누를 때마다 조합 수가 바로 바뀜)'],
    ['강의실 사이 거리·시간', 'X', 'X', '△ (하나씩 검색)', 'O (일주일 이동 거리·시간)'],
    ['쉬는 시간 10분 안 이동 가능?', 'X', 'X', 'X', 'O ("빠듯해요" 빨간 경고)'],
    ['층·엘리베이터 반영', 'X', 'X', 'X', 'O (7-211 → 2층, 엘리베이터 여부)'],
    ['요일별 동선 지도', 'X', 'X', '△', 'O (Canvas로 그린 지도)'],
    ['내 시간표 가져오기', '자체 입력', '엑셀 내보내기', '-', 'O (엑셀·캡처 이미지·공유 링크)'],
], [4.2, 3.0, 2.2, 2.4, 5.2])

h2('2.5 이 앱만의 차별점')
bullets([
    '**동선 점수**: 같은 날 이어지는 두 수업 사이의 이동 시간을 "걷기 + 층 이동"으로 계산해서 점수에 넣습니다.',
    '**층과 엘리베이터**: 학교 강의실 표기(7-211)에서 층을 자동으로 계산하고, 엘리베이터 없는 건물은 계단 시간으로 계산합니다.',
    '**빠듯한 이동 경고**: 연강인데 이동이 10분을 넘으면 결과 화면에서 빨간색으로 알려 줍니다.',
    '**결과를 눈으로 비교**: 순위 탭, 블록 시간표, 요일별 동선 지도, 이동 목록을 한 화면에서 넘겨 봅니다.',
    '**불러오기 3가지**: UWIN 엑셀, 시간표 캡처 이미지(글자 인식), 에브리타임 공유 링크로 분반을 한 번에 담습니다.',
])

# =====================================================================
# 3. 구조와 실행 과정
# =====================================================================
h1('3. 앱의 구조와 실행 과정')
h2('3.1 개발 환경')
table(['항목', '내용'], [
    ['개발 도구', 'Android Studio (Gradle 빌드, Android Gradle Plugin 9.2.1)'],
    ['언어', 'Java (화면 로직, 계산), XML (레이아웃, 리소스)'],
    ['SDK', 'minSdk 35, targetSdk 36'],
    ['라이브러리', 'AppCompat 1.8.0, Material Components 1.14.0, ViewPager2 1.0.0,\nML Kit 한국어 글자 인식(text-recognition-korean) 16.0.1'],
    ['테스트', 'JUnit 4 단위 테스트 (계산과 불러오기 로직), Pixel 8 에뮬레이터(1080×2400)'],
], [3, 14])

h2('3.2 화면 구성')
table(['화면', '클래스 / 레이아웃', '하는 일'], [
    ['① 과목 담기', 'MainActivity\nactivity_main.xml', '분반 목록 보기·추가·수정·삭제, 샘플·불러오기, 과목/분반/조합 수 요약'],
    ['분반 대화상자', 'dialog_add_section.xml', '과목명, 요일, 시작·끝 교시, 강의실(7-211) 입력과 검사'],
    ['불러오기', 'dialog_import_chooser.xml\ndialog_import.xml', 'UWIN 엑셀, 캡처 이미지, 에브리타임 링크 중 고르기'],
    ['② 조건 고르기', 'ConditionActivity\nactivity_condition.xml', '공강 요일, 계단 피하기, 우선순위(동선·공강·늦게 시작)'],
    ['③ 추천 결과', 'ResultActivity, ResultFragment\nactivity_result.xml, fragment_result.xml', '순위 탭, 요약 숫자, 블록 시간표, 동선 지도, 이동 목록'],
], [3.0, 5.2, 8.8])

h2('3.3 화면 흐름도')
figure('flow.png', '그림 1. 화면 흐름도: 실선은 Intent로 화면 이동, 점선은 같은 화면 위에 뜨는 대화상자와 메뉴')
para('화면은 3단계로 이어지고, 위쪽의 진행 바(3칸)가 지금 몇 단계인지 보여 줍니다. 분반 목록은 한 줄짜리 문자열 배열로 바꿔 `putExtra`로 넘기고, '
     '결과 화면의 "과목 고치기"는 `FLAG_ACTIVITY_CLEAR_TOP`으로 첫 화면에 돌아가서 담아 둔 분반이 그대로 남아 있습니다.')

h2('3.4 클래스 구조')
figure('classes.png', '그림 2. 클래스 구조: 화면(보라)은 계산 클래스(초록)를 불러 쓰고, 계산 클래스는 안드로이드에 의존하지 않아 단위 테스트로 확인했습니다.')
table(['파일', '역할'], [
    ['MainActivity.java', '① 과목 담기 화면. 분반 대화상자, 더보기 메뉴, 불러오기 3가지'],
    ['ConditionActivity.java', '② 조건 고르기. 체크할 때마다 만들 수 있는 조합 수를 다시 계산'],
    ['ResultActivity.java / ResultFragment.java / ResultPagerAdapter.java', '③ 결과. 조합 하나 = ViewPager2 한 페이지, 탭 이름 = 순위'],
    ['Section.java', '수업 한 칸(과목, 요일, 교시, 호관, 호수, 층). 분반 묶기(numbering, bundles)'],
    ['Combination.java', '조합 하나(고른 수업 칸들)와 점수, 이동 거리·시간, 등교일'],
    ['TimetableMaker.java', '조합 만들기(재귀 + 가지치기), 점수 계산, 0개일 때 이유'],
    ['Campus.java', '건물 좌표와 엘리베이터, 강의실 사이 이동 시간, 빠듯한 이동 판정'],
    ['SectionAdapter.java / CellAdapter.java', 'ListView 분반 목록 / GridView 블록 시간표 어댑터'],
    ['RouteMapView.java / FullGridView.java', 'Canvas로 그린 동선 지도 / 스크롤 안에서 다 펼쳐지는 GridView'],
    ['Importer.java, UwinImporter.java, TimetableOcr.java, EverytimeImporter.java', '시간표 불러오기 (공통 처리, 엑셀, 캡처 이미지, 공유 링크)'],
    ['Ui.java', 'dp 변환, 상태바·내비게이션바 여백 처리'],
], [6.5, 10.5])

h2('3.5 데이터 형식')
para('분반 목록과 건물 정보는 모두 **쉼표로 나눈 한 줄 문자열**로 다룹니다. 그래서 `arrays.xml`의 string-array에 그대로 넣을 수 있고, '
     '`putExtra(String[])`로 화면 사이에 넘길 수 있습니다.')
table(['데이터', '한 줄 형식', '예'], [
    ['수업 한 칸 (Section)', '과목명,요일,시작교시,끝교시,호관-호수[,분반번호]', '모바일프로그래밍,수,5,7,7-211,1'],
    ['건물 (arrays.xml buildings)', '호관,x(m),y(m),엘리베이터(1/0)', '7,520,320,1'],
    ['샘플 분반 (arrays.xml sample_sections)', '수업 한 칸과 같음', '확률과통계,수,1,3,14-807'],
], [4.2, 6.8, 6.0])
para('강의실은 학교 표기 그대로 **호관-호수**로 씁니다. 호수의 백의 자리가 층입니다(7-211 → 7호관 2층, 14-807 → 14호관 8층). '
     '월·수처럼 일주일에 두 번 하는 분반은 분반 번호가 같은 수업 칸 여러 개로 나타내고, 조합을 만들 때 함께 고릅니다.')
table(['Intent extra', '자료형', '보내는 곳 → 받는 곳'], [
    ['sections', 'String[] (수업 칸 한 줄씩)', 'MainActivity → ConditionActivity → ResultActivity'],
    ['freeDays', 'boolean[5] (월~금 공강 여부)', 'ConditionActivity → ResultActivity'],
    ['avoidStairs', 'boolean (계단 피하기)', 'ConditionActivity → ResultActivity'],
    ['priority', 'int (0 동선, 1 공강, 2 늦게 시작)', 'ConditionActivity → ResultActivity'],
], [3.2, 5.8, 8.0])

h2('3.6 사용자가 앱을 쓰는 순서')
bullets([
    '앱을 켜면 빈 화면에 "내 시간표 불러오기"와 "샘플 시간표로 체험하기"가 보입니다.',
    '분반을 담습니다: 오른쪽 아래 **분반 추가** 버튼으로 직접 입력하거나, UWIN 엑셀·캡처 이미지·에타 링크로 불러옵니다.',
    '위쪽 요약 카드에서 과목 수, 분반 수, 조합 후보 수를 확인하고 **조건 고르러 가기**를 누릅니다.',
    '쉬고 싶은 요일, 계단 피하기, 가장 중요한 기준을 고릅니다. 고를 때마다 만들 수 있는 시간표 수가 바로 바뀝니다.',
    '**시간표 N개 비교하기**를 누르면 순위대로 결과가 나옵니다. 위쪽 탭이나 스와이프로 1위, 2위…를 넘겨 봅니다.',
    '각 결과에서 블록 시간표, 요일별 동선 지도, 이동 목록("충분해요"/"빠듯해요")을 확인합니다.',
    '마음에 들지 않으면 **조건 바꾸기**나 **과목 고치기**로 돌아가 다시 비교합니다.',
], numbered=True)
page_break()

# =====================================================================
# 4. 주요 기능과 UI
# =====================================================================
h1('4. 주요 기능과 사용자 인터페이스(UI)')
para('UI는 교수님 예제처럼 weight로 나눈 기본 버튼을 나란히 두는 방식 대신, 요즘 앱처럼 **카드, 둥근 모서리, 단계 표시, 아래 고정 버튼**으로 만들었습니다. '
     '색은 보라색 하나를 기준색으로 쓰고, 과목마다 연한 색을 정해서 목록과 시간표에서 같은 색으로 보이게 했습니다.')
para('아래는 처음 만든 화면(위)과 고친 화면(아래)입니다. 처음에는 weight로 나눈 단색 버튼, 화면 아래 버튼 두 개, 회색 격자 시간표였습니다.')
images([('old_main.png', '처음: 과목 담기'), ('old_condition.png', '처음: 조건 선택'), ('old_result.png', '처음: 결과')], width_cm=4.2)
images([('06_sample_list.png', '지금: 과목 담기'), ('08_condition.png', '지금: 조건 고르기'), ('09_result_top.png', '지금: 결과')], width_cm=4.2)
table(['처음', '지금', '좋아진 점'], [
    ['weight로 나눈 버튼 두 개(샘플/분반 추가)', '빈 화면 안내 + 떠 있는 분반 추가 버튼 + 아래 고정 버튼 하나', '다음에 할 일이 한눈에 보임'],
    ['숫자만 있는 요약 칸', '과목·분반·조합 후보 요약 카드', '조합이 몇 개나 나올지 미리 알 수 있음'],
    ['기본 체크박스·라디오 버튼', '요일 토글, 설명이 있는 카드형 선택지, 실시간 조합 수', '누르기 쉽고 결과를 바로 알 수 있음'],
    ['회색 격자 시간표, 순위는 "1/100" 글자', '과목 색 블록 시간표, 순위 탭, 동선 지도, 이동 목록', '조합끼리 넘겨 보며 비교하기 쉬움'],
], [5.0, 6.5, 5.5])

# 4.1
h2('4.1 과목 담기 화면 (MainActivity)')
images([('01_empty.png', '① 처음 화면 (빈 상태 안내)'), ('06_sample_list.png', '② 샘플을 담은 목록'),
        ('05_popup_menu.png', '③ 더보기 메뉴')], width_cm=5.0)
bullets([
    '**빈 화면 안내**: 처음에는 무엇을 해야 하는지 문장과 버튼 두 개로 알려 줍니다(①).',
    '**요약 카드**: 과목 수, 분반 수, 시간을 따지기 전 조합 후보 수(분반 수끼리 곱)를 보여 줍니다(②).',
    '**목록**: 과목별로 묶어서 색 점과 "분반 3개 중 1개 선택"을 보여 주고, 각 분반은 요일·교시·시간·강의실·층·엘리베이터 여부를 한 줄로 보여 줍니다. '
    '누르면 수정, 길게 누르면 삭제합니다.',
    '**분반 추가 버튼**: ExtendedFloatingActionButton이라 목록을 내리면 아이콘만 남도록 줄어들어 목록을 가리지 않습니다.',
    '**아래 고정 버튼**: 분반이 없으면 비활성화되고 "분반을 담으면 다음으로 갈 수 있어요"로 이유를 알려 줍니다.',
])
code(method('MainActivity.java', 'void refresh()'), 'MainActivity.refresh() : 목록이 바뀔 때마다 번호를 다시 매기고 화면 전체를 갱신')
code(lines_between('SectionAdapter.java', 'Section s = sections.get(position);', 'tvInfo.setText(s.clockText()'),
     'SectionAdapter.getView() 중 : 과목의 첫 분반 위에만 과목 제목을 보이고, 분반 줄을 채움')
para('`Section.numbering()`이 과목명이 같은 수업 칸끼리 그룹 번호를 매기고, 그룹 안에서 분반 번호(01, 02…)를 매긴 뒤 과목 → 분반 → 수업 칸 순서로 정렬합니다. '
     '그다음 요약 숫자, 빈 화면/목록 전환, 버튼 활성화를 한 번에 처리하고 `notifyDataSetChanged()`로 ListView를 다시 그립니다.')

# 4.2
h2('4.2 분반 추가·수정 대화상자')
images([('07_edit_dialog.png', '분반 수정 대화상자 (값이 채워진 상태)')], width_cm=5.6)
bullets([
    '**과목명 자동완성**: 이미 담은 과목명을 AutoCompleteTextView로 추천해서, 같은 과목인데 오타로 다른 과목이 되는 일을 막습니다.',
    '**요일**: 동그란 RadioButton 5개를 한 줄로 두고, 고르면 보라색으로 채워집니다(selector drawable + color state list).',
    '**교시**: Spinner 두 개. 시작 교시를 끝 교시보다 늦게 고르면 끝 교시가 자동으로 따라오고, 아래에 "09:00 ~ 11:50 · 3시간 수업"을 보여 줍니다.',
    '**강의실 실시간 해석**: `7-411`을 입력하는 동안 TextWatcher가 "7호관 4층 · 엘리베이터 있어요"를 바로 보여 줍니다. 틀린 형식이나 지도에 없는 호관이면 빨간색으로 바뀝니다.',
    '**호관 칩**: 칩을 누르면 "7-"까지 채워져서 호수만 입력하면 됩니다.',
    '**잘못 입력해도 닫히지 않음**: 확인 버튼을 다시 연결해서, 입력이 틀리면 대화상자를 닫지 않고 `setError`로 그 칸을 알려 줍니다.',
])
code(lines_between('MainActivity.java', '// 강의실을 입력하는 동안', '        });'),
     'MainActivity.showSectionDialog() 중 : 강의실 입력칸에 TextWatcher 연결')
code(method('MainActivity.java', 'void updateRoomPreview(', max_lines=24),
     'MainActivity.updateRoomPreview() : 입력 중인 글자를 해석해서 미리보기 색·아이콘·문장을 바꿈')
code(lines_between('MainActivity.java', '// 확인 버튼: 입력이 잘못되면', 'Section added = new Section('),
     'MainActivity.showSectionDialog() 중 : 확인 버튼을 다시 연결해서 검사 (틀리면 return 으로 대화상자를 닫지 않음)')
para('`setPositiveButton(\"담기\", null)`로 만든 뒤 `dialog.getButton(BUTTON_POSITIVE)`에 직접 클릭 리스너를 붙였습니다. '
     '기본 동작은 버튼을 누르면 무조건 대화상자가 닫히지만, 이렇게 하면 검사에 실패했을 때 `return`만 하면 대화상자가 그대로 남습니다.')

# 4.3
h2('4.3 시간표 불러오기 (UWIN 엑셀 · 캡처 이미지 · 에브리타임 링크)')
images([('02_import_chooser.png', '① 불러오기 방법 고르기'), ('03_import_result.png', '② UWIN 엑셀을 불러온 결과'),
        ('13_ocr_import.png', '③ 캡처 이미지를 읽은 결과')], width_cm=5.0)
para('분반을 하나하나 입력하는 수고를 줄이려고 세 가지 불러오기를 만들었습니다. 결과는 모두 같은 `Importer.Result`(담을 수업 칸, 과목 목록, 못 담은 칸과 이유)로 모아서 '
     '`Importer.merge()`로 목록에 합칩니다. 이미 담은 분반과 시간·강의실이 똑같으면 건너뛰고, 못 담은 칸은 이유와 함께 보여 줍니다(②).')
table(['방법', '동작 원리', '확인 결과'], [
    ['UWIN 엑셀(.xlsx)', '시스템 파일 선택기로 파일을 고르고, xlsx(zip)를 풀어 `sharedStrings.xml`과 시트 XML을 정규식으로 읽음. '
                       '행 = 30분 칸, 열 = 요일, 합쳐진 셀 범위 = 수업 길이. 과목코드-분반이 같으면 한 분반으로 묶음',
     '실제 내 시간표 파일로 6과목 11칸을 정확히 담음'],
    ['캡처 이미지', '사진 선택기로 고른 이미지를 ML Kit 한국어 글자 인식(기기 안에서 동작)으로 읽고, 글자 위치로 판단: '
                 '"월~금" 글자의 가로 위치 = 요일 열, 왼쪽 "9시, 10시" 눈금 = 시각, 강의실 글자(7-615) 옆 배경색을 위아래로 따라가 블록의 시작·끝을 찾음',
     '에브리타임 캡처로 11칸 모두 시간·강의실 정확'],
    ['에브리타임 공유 링크', '링크의 아이디로 에브리타임 서버에 요청해서 XML의 과목·요일·시간·강의실을 읽음(작업 스레드 + runOnUiThread)',
     '공개되지 않은 방식이라 실제 서버 응답으로는 확인하지 못함(8장 참고)'],
], [3.2, 9.6, 4.2])
code(method('Importer.java', 'void addSlot(', drop_comments=False, max_lines=32),
     'Importer.Result.addSlot() : 분 단위 시각을 앱의 교시로 바꾸고 검사')
para('앱은 1교시(09:00)부터 9교시(17:50)까지 한 시간 단위로 다룹니다. 그래서 불러온 수업의 시작·끝 시각(분)을 교시로 바꿀 때, '
     '걸치는 교시를 모두 포함하도록 시작은 내림, 끝은 올림으로 계산합니다(예: 12:00~13:30 → 4~5교시). 주말 수업, 강의실이 없는 수업, 지도에 없는 호관은 담지 않고 이유를 기록합니다.')

# 4.4
h2('4.4 조건 고르기 화면 (ConditionActivity)')
images([('08_condition.png', '① 조건 고르기'), ('16_condition_zero.png', '② 0개일 때 이유와 비활성 버튼')], width_cm=6.3)
bullets([
    '**쉬고 싶은 요일**: CheckBox 5개를 동그란 토글 모양으로 꾸몄습니다. 고르면 설명 문장이 "금요일은 수업 없이 비워 둘게요"로 바뀝니다.',
    '**계단 오르기 피하기**: MaterialSwitch. 카드 아무 곳이나 눌러도 켜지고 꺼집니다.',
    '**가장 중요한 것 하나**: RadioGroup 안의 RadioButton 3개를 설명이 있는 큰 카드로 만들어, 고르면 테두리가 보라색이 됩니다.',
    '**실시간 조합 수**: 요일을 누를 때마다 실제로 조합을 만들어 보고 "지금 조건이면 시간표 267개를 만들 수 있어요"를 보여 줍니다. '
    '0개면 빨간 안내에 **이유**("\'확률과통계\'의 분반이 모두 쉬고 싶은 요일에 있어요")를 보여 주고 버튼을 비활성화해서(②), '
    '결과 화면에 가서야 실패를 알게 되는 일이 없습니다.',
])
code(method('ConditionActivity.java', 'void updateLive()'), 'ConditionActivity.updateLive() : 체크할 때마다 만들 수 있는 조합 수를 다시 계산')

# 4.5
h2('4.5 핵심 알고리즘 ① 조합 만들기 (TimetableMaker.search / fits)')
para('과목(그룹)마다 분반을 하나씩 고르는 **재귀 탐색**입니다. 그룹 g에서 분반 하나를 고르고 그룹 g+1로 내려가며, 모든 그룹에서 하나씩 고르면 조합 하나가 완성됩니다. '
     '분반을 고르는 순간 공강 요일에 걸리거나 이미 고른 수업과 시간이 겹치면 그 아래로는 내려가지 않습니다(**가지치기**). '
     '그래서 겹치는 조합을 다 만든 다음 걸러 내는 것보다 훨씬 적게 계산합니다.')
code(method('TimetableMaker.java', 'void search(') + [''] + method('TimetableMaker.java', 'boolean fits('),
     'TimetableMaker.search() / fits()')
table(['단계', '설명'], [
    ['1. 조합 생성', '그룹 g에서 분반 하나를 골라 `picked`에 넣고 search(g+1) 호출'],
    ['2. 가지치기 + 필터', 'fits()가 false면(공강 요일 수업 또는 시간 겹침) 건너뜀'],
    ['3. 되돌리기', '재귀에서 돌아오면 넣었던 수업 칸을 빼고 다음 분반을 시도'],
    ['4. 점수 계산', '완성된 조합마다 score() (다음 절)'],
    ['5. 정렬', '점수가 낮은 순서 = 결과 화면의 1위, 2위…'],
], [3.5, 13.5])
para('샘플 데이터(%s과목, 분반 %s개)는 시간을 따지기 전 조합이 %s개이고, 시간이 겹치는 조합을 빼면 %s개, 금요일 공강까지 고르면 %s개가 남습니다.'
     % (N_COURSE, N_BUNDLE, N_COMBO, R_NONE['count'], R_FRI['count']))

# 4.6
h2('4.6 핵심 알고리즘 ② 이동 시간과 점수 (Campus, TimetableMaker.score)')
para('같은 날 이어지는 두 수업 사이의 이동 시간을 **강의실 층에서 1층으로 내려가기 + 건물 사이 걷기 + 1층에서 다음 강의실 층으로 올라가기**로 계산합니다. '
     '층 이동은 계단이면 한 층에 30초, 엘리베이터가 있으면 기다리는 시간을 포함해 1분 30초로 잡고, 둘 중 빠른 쪽을 씁니다(1~2개 층만 오르내리면 계단이 빠르고, 3개 층이면 같음). '
     '걷는 속도는 언덕길을 생각해 1분에 60m로 잡았습니다.')
code(method('Campus.java', 'double floorMinutes(') + [''] + method('Campus.java', 'double moveMinutes(')
     + [''] + method('Campus.java', 'boolean tooFar('), 'Campus.floorMinutes() / moveMinutes() / tooFar()')
code(lines_between('TimetableMaker.java', 'for (int i = 0; i + 1 < today.size(); i++) {', '}')
     + ['...'] + lines_between('TimetableMaker.java', 'int[] w = WEIGHTS[priority];', '+ (avoidStairs'),
     'TimetableMaker.score() 중 : 하루 안에서 이어지는 두 수업마다 이동 시간을 더하고, 가중치를 곱해 점수 계산')
table(['항목', '계산', '의미'], [
    ['이동', '일주일 이동 시간(분) × 0.6', '1분 걷기(60m)를 0.6점으로'],
    ['빠듯한 이동', '연강인데 이동이 10분 넘는 구간 × 30', '쉬는 시간 안에 못 가는 구간은 크게 감점'],
    ['등교일', '수업 있는 요일 수 × 5', '학교 가는 날이 적을수록 좋음'],
    ['이른 시작', '요일마다 (5 − 첫 교시), 1교시면 4점', '아침 수업이 늦을수록 좋음'],
    ['계단 (스위치 ON)', '엘리베이터 없이 오르는 층 수 × 2', '엘리베이터 없는 건물의 높은 층을 뒤로'],
], [3.2, 6.8, 7.0])
table(['우선순위', 'W동선', 'W공강', 'W시작'], [
    ['동선 우선', '3', '1', '1'], ['공강 우선', '1', '3', '1'], ['늦게 시작', '1', '1', '3'],
], [5, 4, 4, 4])
para('점수 = W동선 × (이동 + 빠듯한 이동) + W공강 × 등교일 × 5 + W시작 × 이른 시작 + 계단. 사용자가 고른 기준의 가중치만 3배가 되어, 같은 분반 목록이라도 기준에 따라 1위가 바뀝니다.')

# 4.7
h2('4.7 추천 결과 화면 (ResultActivity, ResultFragment)')
images([('09_result_top.png', '① 1위: 순위 탭과 요약'), ('10_result_grid.png', '② 블록 시간표')], width_cm=6.3)
images([('14_rush_top.png', '③ 57위: 빠듯한 이동 경고'), ('15_rush_route.png', '④ 빨간 동선과 "빠듯해요"')], width_cm=6.3)
bullets([
    '**순위 탭**: TabLayout과 ViewPager2를 연결해서 탭 이름을 "1위, 2위…"로 했습니다. 탭을 누르거나 옆으로 밀어서 넘깁니다.',
    '**요약**: "일주일 강의실 이동 244m, 약 6분이에요" 한 문장과 주간 이동(분), 등교일, 계단 오르기(층), 빠듯한 이동(곳) 네 숫자.',
    '**블록 시간표**: GridView 칸을 과목 색으로 칠하고, 같은 분반의 첫 칸은 위 모서리, 마지막 칸은 아래 모서리만 둥글게 해서 하나의 블록처럼 보이게 했습니다. 블록 안에 과목명, 강의실, 층을 씁니다.',
    '**동선 지도**: 커스텀 View의 Canvas에 건물을 점으로 찍고 그날 수업 순서대로 화살표를 그립니다. 빠듯한 구간은 빨간 선입니다. 요일 버튼으로 바꿔 봅니다.',
    '**이동 목록**: "22-504 → 26-205 / 691m 걷기 · 2층까지 계단 · 약 14분 / 쉬는 시간 10분"처럼 걷는 거리, 층 이동 방법, 걸리는 시간을 보여 주고 '
    '쉬는 시간 안에 갈 수 있으면 "충분해요", 아니면 빨간 "빠듯해요"를 붙입니다(④). 샘플에서 금 공강 · 동선 우선이면 57위에서 처음 나옵니다.',
])
code(lines_between('ResultActivity.java', 'vpResult.setAdapter(', '}).attach();'), 'ResultActivity : ViewPager2와 TabLayout 연결')
code(lines_between('CellAdapter.java', '// 분반 블록: 첫 칸은', 'tvCell.setTextColor(Color.parseColor(textColors'),
     'CellAdapter.getView() 중 : 같은 분반 칸을 이어 붙여 블록처럼 그리기')
code(lines_between('RouteMapView.java', '// 2) 이동 선:', 'canvas.drawLine(x1, y1, x2, y2, paint);') + ['    ...', '}'],
     'RouteMapView.onDraw() 중 : 수업 순서대로 선 긋기 (빠듯하면 빨간색)')

# 4.8
h2('4.8 사용하기 편하게 만든 장치 (UI 편리성)')
table(['장치', '어디에', '왜'], [
    ['3단계 진행 바', '모든 화면 위쪽', '지금 몇 단계인지, 얼마나 남았는지 알 수 있음'],
    ['빈 화면 안내 + 샘플', '과목 담기', '처음 켰을 때 무엇을 할지 바로 알 수 있음'],
    ['불러오기 3가지', '과목 담기', '분반을 하나하나 입력하지 않아도 됨'],
    ['강의실 실시간 해석', '분반 대화상자', '입력하면서 바로 몇 층인지, 엘리베이터가 있는지 확인'],
    ['호관 칩, 과목명 자동완성', '분반 대화상자', '입력을 줄이고 오타를 막음'],
    ['시작·끝 교시 자동 보정', '분반 대화상자', '끝 교시가 시작보다 앞서는 잘못된 입력이 생기지 않음'],
    ['틀리면 닫히지 않음 + setError', '분반 대화상자', '입력한 내용을 잃지 않고 틀린 칸만 고침'],
    ['같은 시간 분반 중복 방지', '분반 대화상자', '같은 분반을 실수로 두 번 담지 않음'],
    ['분반 전체 / 이 칸만 삭제', '길게 눌러 삭제', '월·수 분반을 지울 때 반쪽만 남는 실수 방지'],
    ['실시간 조합 수, 0개면 버튼 비활성', '조건 고르기', '결과 화면에 가기 전에 조건이 너무 빡빡한지 알 수 있음'],
    ['0개일 때 이유 문장', '조건 고르기', '무엇을 바꾸면 되는지 알려 줌'],
    ['카드 전체를 눌러도 스위치 동작', '조건 고르기', '작은 스위치를 정확히 누르지 않아도 됨'],
    ['FAB 축소', '과목 담기', '목록을 내릴 때 버튼이 내용을 가리지 않음'],
    ['과목별 같은 색', '목록·시간표', '어느 과목인지 색만 보고 알 수 있음'],
], [5.0, 3.4, 8.6])
page_break()

# =====================================================================
# 5. 교과내용 활용
# =====================================================================
h1('5. 배운 교과내용 활용 (9가지)')
para('수업에서 배운 내용 중 9가지를 실제 기능에 썼습니다. 먼저 한눈에 보는 표를 두고, 이어서 하나씩 **적용 위치**와 **구현 방법**을 설명합니다.')
table(['강의', '사용한 기술', '적용 위치'], [
    ['2장 기본 위젯과 이벤트 처리', 'EditText, TextWatcher, OnClickListener, setError, Toast', '분반 대화상자(강의실 입력), 모든 버튼'],
    ['3장 레이아웃', 'LinearLayout(가로·세로, weight, gravity), FrameLayout, ScrollView', '모든 화면 레이아웃'],
    ['5장 컴파운드 버튼', 'CheckBox, RadioGroup + RadioButton, Switch, OnCheckedChangeListener', '조건 고르기, 분반 대화상자, 지도 요일'],
    ['6장 액티비티와 인텐트', 'Intent, putExtra / getXxxExtra, finish(), FLAG_ACTIVITY_CLEAR_TOP', '화면 3개 이동'],
    ['7장 메뉴', 'PopupMenu + res/menu/menu_main.xml', '과목 담기 화면 더보기(⋮) 버튼'],
    ['8장 리소스와 앱바', 'arrays.xml(string-array), colors, themes/styles, selector, color state list, drawable', 'res/values, res/drawable, res/color'],
    ['9장 대화상자', 'AlertDialog + setView 커스텀 화면, 확인·삭제 대화상자', '분반 추가·수정, 불러오기, 삭제 확인'],
    ['10장 어댑터 뷰', 'ListView·GridView + BaseAdapter, Spinner·AutoCompleteTextView + ArrayAdapter', '분반 목록, 블록 시간표, 교시, 과목명'],
    ['10장 프래그먼트·뷰페이저', 'Fragment, ViewPager2 + FragmentStateAdapter, TabLayout', '결과 화면 순위 넘기기'],
], [4.3, 7.0, 5.7])


def tech(title, where, how, code_lines=None, code_title=None, diff=None):
    h2(title)
    para(where, bold_prefix='적용 위치: ')
    para(how, bold_prefix='구현 방법: ')
    if code_lines:
        code(code_lines, code_title)
    if diff:
        para(diff, bold_prefix='수업 예제와 다르게 한 점: ')


tech('5.1 [2장] 기본 위젯과 이벤트 처리: EditText + TextWatcher',
     '`MainActivity.showSectionDialog()`의 강의실 입력칸 `etRoom`(dialog_add_section.xml), `updateRoomPreview()`',
     'EditText에 `addTextChangedListener(new TextWatcher() {...})`로 리스너를 붙이고, 글자가 바뀐 뒤 불리는 `afterTextChanged()`에서 '
     '입력을 정규식(`Section.parseRoom`)으로 "호관-호수"로 나눕니다. 결과에 따라 아래 미리보기 상자의 글자, 아이콘(엘리베이터/계단/경고), 색(보라/빨강)을 바꿉니다. '
     '저장 버튼의 `OnClickListener`에서는 다시 검사해서 틀리면 `setError()`로 입력칸에 오류 표시를 하고, 같은 시간 분반이 있으면 `Toast`로 알립니다.',
     None, None,
     '수업에서는 버튼을 눌렀을 때 EditText 값을 읽는 예제를 했는데, 여기서는 입력하는 동안 바로 반응하도록 TextWatcher를 썼습니다(코드는 4.2절).')

tech('5.2 [3장] 레이아웃: LinearLayout, FrameLayout, ScrollView',
     '모든 레이아웃 XML (activity_main.xml, activity_condition.xml, fragment_result.xml, dialog_*.xml, item_*.xml)',
     '화면 뼈대는 세로 LinearLayout이고, 요약 카드의 숫자 3칸과 요일 버튼 5개는 가로 LinearLayout에 `layout_weight=\"1\"`을 줘서 같은 너비로 나눴습니다. '
     '과목 담기 화면은 목록 위에 분반 추가 버튼을 띄우려고 FrameLayout으로 겹쳤고, 조건·결과 화면은 내용이 길어서 ScrollView(NestedScrollView)로 감쌌습니다. '
     '아래 고정 버튼 영역은 스크롤 영역 밖에 두어 항상 보이게 했습니다.',
     ['<!-- 요약 카드: 가로 LinearLayout 안에 칸 3개를 weight 1 씩 -> 3등분 -->',
      '<LinearLayout',
      '    android:id="@+id/layoutHero"',
      '    android:layout_width="match_parent"',
      '    android:layout_height="wrap_content"',
      '    android:background="@drawable/bg_hero"',
      '    android:orientation="horizontal">  <!-- 여백·그림자 속성은 생략 -->',
      '',
      '    <LinearLayout',
      '        android:layout_width="0dp"',
      '        android:layout_height="wrap_content"',
      '        android:layout_weight="1"',
      '        android:gravity="center"',
      '        android:orientation="vertical">',
      '        <TextView',
      '            android:id="@+id/tvGroupCount"',
      '            android:layout_width="wrap_content"',
      '            android:layout_height="wrap_content"',
      '            android:text="0" />  <!-- 글자 크기·색 생략 -->',
      '        <TextView',
      '            android:layout_width="wrap_content"',
      '            android:layout_height="wrap_content"',
      '            android:text="과목" />',
      '    </LinearLayout>',
      '',
      '    <!-- 칸 사이 세로 구분선(View, 폭 1dp), 분반 수 칸, 조합 후보 칸도 같은 구조 -->',
      '</LinearLayout>'],
     'activity_main.xml 중 : weight 로 나눈 요약 카드',
     'weight로 버튼을 나란히 두는 것은 예제와 같지만, 버튼이 아니라 숫자 카드와 요일 토글에 쓰고, 버튼은 화면 아래에 한 줄로 크게 두었습니다.')

tech('5.3 [5장] 컴파운드 버튼: CheckBox, RadioGroup, Switch',
     '`activity_condition.xml`의 `cbMon`~`cbFri`(CheckBox), `rgPriority`(RadioGroup), `swHigh`(MaterialSwitch) / '
     '`dialog_add_section.xml`의 요일 RadioGroup / `fragment_result.xml`의 지도 요일 RadioGroup',
     'CheckBox 5개에 같은 `OnCheckedChangeListener`를 붙여서, 체크가 바뀔 때마다 `updateLive()`로 조합 수를 다시 계산합니다(4.4절 코드). '
     '"시간표 비교하기"를 누르면 `isChecked()`로 boolean 배열을 만들고, RadioGroup은 `getCheckedRadioButtonId()`로 우선순위 번호(0~2)를 정하고, '
     'Switch는 `isChecked()`로 계단 피하기 여부를 읽어 Intent에 담습니다.',
     lines_between('ConditionActivity.java', '// 요일을 누를 때마다', 'for (CheckBox cb : cbDays)')
     + [''] + lines_between('ConditionActivity.java', 'int priority = 0;', 'else if (id == R.id.rbLate)'),
     'ConditionActivity.onCreate() 중',
     '기본 체크박스 모양 대신 themes.xml의 `DayToggle` 스타일에서 `android:button=\"@null\"`과 selector 배경(bg_day_toggle.xml)으로 동그란 요일 토글을 만들었고, 라디오 버튼은 설명이 들어간 카드 모양으로 꾸몄습니다.')

tech('5.4 [6장] 액티비티와 인텐트: putExtra / getXxxExtra',
     'MainActivity → ConditionActivity → ResultActivity (3.5절 Intent extra 표)',
     '분반 목록은 `Section.toLines()`로 String 배열로 바꿔 `putExtra(\"sections\", String[])`로 넘기고, 받는 쪽에서 `getStringArrayExtra()` 후 `Section.fromLines()`로 되돌립니다. '
     '조건은 boolean 배열, boolean, int로 넘깁니다. "조건 바꾸기"는 `finish()`, "과목 고치기"는 `FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_SINGLE_TOP`으로 '
     '첫 화면을 새로 만들지 않고 돌아가서 담아 둔 분반을 유지합니다.',
     lines_between('ConditionActivity.java', 'Intent intent = new Intent(getApplicationContext(), ResultActivity.class);', 'startActivity(intent);')
     + [''] + lines_between('ResultActivity.java', 'String[] lines = getIntent()', 'priority = getIntent()'),
     'ConditionActivity (보내기) / ResultActivity (받기)',
     'ArrayList를 넘기려고 Serializable을 쓰는 대신, 수업에서 배운 putExtra(String[])만으로 넘기도록 한 줄 문자열 형식을 정했습니다.')

tech('5.5 [7장] 메뉴: PopupMenu',
     '과목 담기 화면 오른쪽 위 더보기(⋮) 버튼 `btnMore`, 메뉴 리소스 `res/menu/menu_main.xml`',
     '`new PopupMenu(this, v)`로 메뉴를 만들고 `getMenuInflater().inflate(R.menu.menu_main, popup.getMenu())`로 XML 메뉴를 채운 뒤, '
     '`setOnMenuItemClickListener`에서 `item.getItemId()`로 "시간표 불러오기 / 샘플 불러오기 / 모두 지우기"를 나눕니다.',
     lines_between('MainActivity.java', '// 오른쪽 위 더보기 메뉴', 'popup.show();'),
     'MainActivity.onCreate() 중', None)

tech('5.6 [8장] 리소스: arrays.xml, 색·스타일, selector',
     '`res/values/arrays.xml`(buildings, sample_sections, course_colors, periods, days), `colors.xml`, `themes.xml`, '
     '`res/drawable/bg_*.xml`, `res/color/sel_day_text.xml`',
     '건물 좌표와 엘리베이터, 샘플 분반, 과목 색을 string-array로 두고 `getResources().getStringArray(R.array.buildings)`로 읽습니다. '
     '코드를 고치지 않고 arrays.xml만 바꾸면 다른 캠퍼스에도 쓸 수 있습니다. 둥근 카드, 입력칸, 요일 토글은 shape·selector drawable로, '
     '글자 색 변화는 color state list로, 반복되는 글자 모양은 themes.xml의 스타일(Text.Title, Text.Desc 등)로 만들었습니다.',
     lines_between('arrays.xml', '<string-array name="buildings">', '</string-array>', base=os.path.join(RES, 'values'))[:8] + ['    ...']
     + lines_between('sel_day_text.xml', '<selector', '</selector>', base=os.path.join(RES, 'color')),
     'arrays.xml 중 건물 목록 / color/sel_day_text.xml', None)

tech('5.7 [9장] 대화상자: AlertDialog + setView',
     '`MainActivity.showSectionDialog()`(분반 추가·수정), `showImportChooser()`(불러오기 고르기), `showLinkDialog()`(링크 입력), '
     '`confirmDelete()`, `confirmClear()`, `loadSample()`',
     '`View.inflate()`로 레이아웃 XML을 펼쳐 `setView()`로 대화상자 안에 넣었습니다. 확인 대화상자는 `setTitle`, `setMessage`, '
     '`setPositiveButton`/`setNegativeButton`/`setNeutralButton`으로 만들었습니다. 분반 삭제는 수업 칸이 여러 개인 분반이면 '
     '"분반 전체 삭제 / 이 칸만 / 취소" 세 버튼을 줍니다. 모든 대화상자는 같은 흰색 둥근 배경을 쓰도록 `dialogBuilder()` 하나로 만듭니다.',
     method('MainActivity.java', 'void showImportChooser()'),
     'MainActivity.showImportChooser() : 카드 3개짜리 커스텀 대화상자',
     '예제의 기본 회색 대화상자 대신 Material 대화상자에 둥근 흰 배경을 쓰고, 목록 대신 아이콘 카드로 고르게 했습니다.')

tech('5.8 [10장] 어댑터 뷰: ListView·GridView + BaseAdapter, Spinner, AutoCompleteTextView',
     '`SectionAdapter`(ListView 분반 목록), `CellAdapter`(GridView 시간표), 대화상자의 Spinner(교시)와 AutoCompleteTextView(과목명)',
     'BaseAdapter를 상속해서 `getCount()`, `getItem()`, `getItemId()`, `getView()`를 구현했습니다. CellAdapter는 5열 × 10행 = 50칸이고, '
     '`position / 5`는 행(0 = 요일 줄, 1~9 = 교시), `position % 5`는 요일이 되어 그 칸에 들어갈 수업을 `Combination.find()`로 찾습니다(4.7절 코드). '
     'Spinner와 AutoCompleteTextView는 ArrayAdapter에 문자열 배열을 넣어 연결했습니다. ListView 항목 클릭은 `setOnItemClickListener`(수정), '
     '길게 누르기는 `setOnItemLongClickListener`(삭제)로 처리합니다.',
     method('CellAdapter.java', 'public View getView(', max_lines=26),
     'CellAdapter.getView() 앞부분',
     'GridView 배경과 칸 간격으로 격자선을 그리는 대신, 같은 분반 칸을 이어 붙여 블록 시간표처럼 보이게 했습니다.')

tech('5.9 [10장] 프래그먼트와 뷰페이저: Fragment + ViewPager2 + TabLayout',
     '`ResultActivity`(vpResult, tabRank), `ResultPagerAdapter`, `ResultFragment`(fragment_result.xml)',
     'FragmentStateAdapter를 상속한 `ResultPagerAdapter`가 페이지 번호(순위)마다 `ResultFragment.newInstance(position)`을 만들고, '
     'ResultFragment는 액티비티가 계산해 둔 결과 목록에서 자기 순위의 조합을 꺼내 화면을 채웁니다. '
     '`TabLayoutMediator`로 탭과 ViewPager2를 연결해서 탭 이름을 "1위, 2위…"로 정했습니다(4.7절 코드).',
     method('ResultPagerAdapter.java', 'public Fragment createFragment('),
     'ResultPagerAdapter.createFragment()', None)
page_break()

# =====================================================================
# 6. 실행 결과
# =====================================================================
h1('6. 실행 결과와 테스트')
h2('6.1 샘플 데이터로 본 조건별 1위')
para('앱에 들어 있는 샘플(과목 %s개, 분반 %s개)로 조건을 바꿔 가며 1위 시간표를 뽑았습니다. 수치는 단위 테스트 `ReportNumbersTest`가 앱과 같은 코드로 계산한 값입니다.'
     % (N_COURSE, N_BUNDLE))


def row(label, r):
    return [label, r['count'] + '개', r['dist'] + 'm / ' + r['minutes'] + '분', r['days'] + '일',
            r['stairs'] + '층', r['maxfloor'] + '층', r['first'] + '교시']


table(['조건', '조합 수', '주간 이동', '등교일', '계단 오르기', '최고 층', '가장 이른 시작'], [
    row('공강 없음 · 동선 우선', R_NONE),
    row('금 공강 · 동선 우선', R_FRI),
    row('금 공강 · 동선 우선 · 계단 피하기', R_FRI_ST),
    row('금 공강 · 공강 우선', R_FRI_FREE),
    row('금 공강 · 늦게 시작', R_FRI_LATE),
], [4.8, 1.8, 2.6, 1.6, 2.2, 1.8, 2.2])
bullets([
    '**계단 피하기를 켜면**: 1위가 "%s" → "%s"로 바뀝니다. 엘리베이터 없이 오르는 층이 %s층에서 %s층으로 줄었습니다. '
    '최고 층은 오히려 높아질 수 있는데, 엘리베이터가 있는 건물의 높은 층은 힘들지 않기 때문입니다.'
    % (R_FRI['picks'].split(';')[3].strip(), R_FRI_ST['picks'].split(';')[3].strip(), R_FRI['stairs'], R_FRI_ST['stairs']),
    '**공강 우선으로 바꾸면**: 등교일이 %s일에서 %s일로 줄지만, 주간 이동은 %sm에서 %sm로 늘어납니다. 같은 분반 목록이라도 기준에 따라 1위가 달라집니다.'
    % (R_FRI['days'], R_FRI_FREE['days'], R_FRI['dist'], R_FRI_FREE['dist']),
    '**빠듯한 이동**: 금 공강 · 동선 우선에서 쉬는 시간 안에 못 가는 구간이 처음 나오는 조합은 %s위입니다. 동선 점수 덕분에 위쪽 순위에는 빠듯한 조합이 오지 않습니다.'
    % R_FRI['rush_rank'],
    '**기존 시간표 마법사라면**: 시간만 보기 때문에 이 조합들의 이동 거리와 계단 차이를 구분하지 못합니다.',
])

h2('6.2 단위 테스트')
para('계산과 불러오기 코드는 안드로이드 화면과 나눠 두어서 JUnit으로 확인했습니다. `gradlew testDebugUnitTest`로 11개 테스트가 모두 통과합니다.')
table(['테스트', '확인하는 것'], [
    ['CampusTest (4개)', '강의실 표기 해석(7-211, 7호관 211호), 호수 → 층, 엘리베이터와 계단 이동 시간 비교, 건물 사이 이동 시간과 빠듯한 이동 판정'],
    ['ImportTest (5개)', 'UWIN 모양 xlsx 읽기(합쳐진 셀, 과목코드 분반 묶음), 에브리타임 XML, 중복 합치기, '
                        '가짜 시간표 이미지로 글자 인식 결과 해석, 과목명 정리와 글자 보정'],
    ['ReportNumbersTest (1개)', '샘플 분반으로 조건별 1위를 계산해 보고서 수치 파일 생성'],
    ['ExampleUnitTest (1개)', '기본 테스트'],
], [4.2, 12.8])

h2('6.3 기기에서 확인한 것')
bullets([
    '빌드 후 에뮬레이터(Pixel 8, Android 16)에서 크래시 없이 실행됩니다.',
    '빈 화면 → 샘플 불러오기 → 조건 → 결과(탭 넘기기, 블록 시간표, 동선 지도, 이동 목록)까지 정상 동작합니다.',
    '실제 UWIN 엑셀 파일로 6과목 11칸, 실제 에브리타임 캡처 이미지로 11칸이 시간과 강의실까지 정확하게 담겼습니다.',
    '공강 요일을 너무 많이 고르면 버튼이 비활성화되고 이유 문장이 바로 나옵니다(4.4절 그림 ②).',
])

# =====================================================================
# 7. 수업 밖 기술
# =====================================================================
h1('7. 수업 밖에서 추가로 공부해서 쓴 기술')
para('아래 기술은 수업에서 다루지 않았지만, 불러오기와 UI를 위해 따로 공부해서 썼습니다. 5장의 교과내용 활용과는 구분해서 적습니다.')
table(['기술', '쓴 곳', '설명'], [
    ['Activity Result API\n(OpenDocument, PickVisualMedia)', 'MainActivity 불러오기', '시스템 파일·사진 선택기를 열고 고른 파일의 Uri를 받음. 저장소 권한이 필요 없음'],
    ['ML Kit 한국어 글자 인식', 'MainActivity.readImage', '이미지 속 글자와 위치(사각형)를 기기 안에서 인식'],
    ['ImageDecoder, Bitmap.getPixel', 'MainActivity.readImage, TimetableOcr', '이미지를 비트맵으로 열고 픽셀 색을 읽어 수업 블록의 위·아래 끝을 찾음'],
    ['ZipInputStream + 정규식', 'UwinImporter', 'xlsx 파일(zip 안의 XML)을 라이브러리 없이 읽음'],
    ['HttpURLConnection + Thread / runOnUiThread', 'EverytimeImporter, showLinkDialog', '네트워크는 작업 스레드에서, 화면 갱신은 UI 스레드에서'],
    ['커스텀 View + Canvas', 'RouteMapView', 'drawCircle, drawLine, drawPath로 동선 지도와 화살표를 그림'],
    ['Material Components', '모든 화면', 'MaterialButton, ExtendedFloatingActionButton, MaterialSwitch, TabLayout, MaterialAlertDialogBuilder'],
    ['Edge-to-edge', 'Ui.applyInsets', '상태바·내비게이션바까지 화면을 쓰고 여백만 맞춤'],
], [5.0, 4.2, 7.8])

# =====================================================================
# 8. 한계
# =====================================================================
h1('8. 한계와 개선 방향')
bullets([
    '**거리 계산**: 건물 사이는 지도 좌표의 직선거리를 걷는 속도로 나눠 계산합니다. 실제 길은 돌아가거나 언덕이 있으므로, 보행로 기준 거리를 넣으면 더 정확해집니다.',
    '**건물 정보**: 건물 좌표와 엘리베이터 여부는 `arrays.xml`에 직접 넣은 값입니다. 학교 건물이 바뀌면 이 파일을 고쳐야 합니다.',
    '**에브리타임 링크**: 공개되지 않은 방식이라 언제든 바뀔 수 있고, 실제 서버 응답으로는 확인하지 못했습니다. 그래서 엑셀과 캡처 이미지를 기본으로 안내합니다.',
    '**캡처 이미지 인식**: 에브리타임과 비슷한 배치(위에 요일, 왼쪽에 시간)의 캡처를 기준으로 만들었습니다. 배치가 아주 다른 캡처나 흐린 사진은 잘못 읽을 수 있어서, 결과를 목록에서 확인하고 고치도록 안내합니다.',
    '**저장**: 수업 범위에 맞춰 파일이나 DB에 저장하지 않아서, 앱을 완전히 끄면 담은 분반이 사라집니다(다크 모드 전환처럼 화면이 다시 만들어질 때는 onSaveInstanceState로 유지). 다음에는 SharedPreferences로 저장하면 좋겠습니다.',
    '**교시 단위**: 1~9교시를 한 시간 단위로 다루어서, 30분 단위로 끝나는 수업은 걸치는 교시까지 차지한 것으로 계산합니다.',
    '**자료끼리 시간이 다른 경우**: 실제로 UWIN 엑셀에는 자료구조및알고리즘이 4~5교시(12:00부터 세 칸)인데 에브리타임 캡처에는 4교시(50분)로 되어 있었습니다. 앱은 두 자료를 각각 정확히 읽지만, 같은 과목이라도 시간이 다르면 다른 분반으로 담습니다. 공식 자료인 UWIN 엑셀을 먼저 쓰도록 "가장 정확" 표시를 붙였습니다.',
])

# =====================================================================
# 9. 문제와 해결
# =====================================================================
h1('9. 개발 과정에서 겪은 문제와 해결')
table(['문제', '원인', '해결'], [
    ['시간표 칸이 납작하고 교시 글자가 잘림', '칸 높이를 고정값으로 정함', '칸 높이를 dp로 계산해서 어댑터에서 지정'],
    ['ScrollView 안의 GridView가 한 줄만 보임', 'GridView가 스크롤 안에서 높이를 모름', 'onMeasure를 고친 FullGridView로 전체 높이를 펼침'],
    ['요약 문장이 "약 6\\n분"처럼 숫자와 단위 사이에서 줄바뀜', '자동 줄바꿈', '숫자와 단위 사이에 줄바꿈 금지 문자(\\u2060)를 넣음'],
    ['강의실을 "3-"까지 입력했을 때 빨간 오류', '입력 중인 상태를 틀린 것으로 판단', '"호관-" 까지는 중간 상태로 보고 호관 정보만 보여 줌'],
    ['캡처 이미지에서 읽은 수업 시간이 실제보다 앞당겨짐', '"9시" 눈금 글자가 칸 가운데에 있는 것을 보정하면서 방향(부호)을 반대로 계산', '눈금 글자 위치의 시각에 칸 길이 절반(30분)을 더하도록 고치고, 가짜 시간표 이미지 단위 테스트로 확인'],
    ['같은 과목이 두 과목으로 나뉨', '글자 인식이 "인공지능기초 및응용"처럼 띄어 씀', '한글 사이 띄어쓰기를 지운 이름으로 비교'],
    ['월·수 분반의 한 칸만 지워짐', '삭제가 수업 칸 하나만 지움', '분반 전체 / 이 칸만 중에서 고르게 함'],
    ['글자를 읽는 동안 화면을 나가면 앱이 죽을 수 있음', '사라진 화면에 대화상자를 띄움', '리스너를 액티비티에 묶어 화면이 멈추면 자동 해제'],
], [5.2, 5.0, 6.8])
h2('AI 도구를 활용한 부분')
bullets([
    '분반 목록(ArrayList)을 다음 화면으로 넘기는 방법을 물었더니 Serializable을 쓰라고 해서, 수업에서 배운 putExtra만으로 넘기는 방법을 다시 물어 한 줄 문자열 배열로 넘기도록 바꿨습니다.',
    '시간표 칸 높이를 45dp로 정했는데 칸이 납작하고 교시 시간이 잘리는 이유를 물어보고 높이 계산 방식을 고쳤습니다.',
    '불러오기 코드를 다른 AI 세션에 리뷰받아, 화면이 사라진 뒤 결과가 도착할 때의 크래시 가능성과 삭제 범위 문제 등을 찾아 고쳤습니다.',
])

# =====================================================================
# 부록
# =====================================================================
h1('부록. 빌드·실행 방법과 파일 목록')
h2('빌드와 실행')
bullets([
    '압축을 풀고 Android Studio에서 CampusWizard 폴더를 엽니다(Open). Gradle 동기화가 끝날 때까지 기다립니다. ML Kit 라이브러리를 받기 위해 처음에는 인터넷이 필요합니다.',
    'Android 15(API 35) 이상 기기나 에뮬레이터를 고르고 Run(▶)을 누릅니다.',
    '처음 화면에서 "샘플 시간표로 체험하기"를 누르면 바로 모든 기능을 볼 수 있습니다.',
    '단위 테스트: Android Studio의 Gradle 창에서 testDebugUnitTest를 실행하거나 터미널에서 `gradlew testDebugUnitTest`.',
], numbered=True)
h2('제출 파일 구성')
table(['경로', '내용'], [
    ['app/src/main/java/com/changhwan/campuswizard/', 'Java 소스 18개 (3.4절 표)'],
    ['app/src/main/res/layout/', '화면·대화상자·목록 항목 레이아웃 XML'],
    ['app/src/main/res/values/', 'arrays.xml(건물·샘플·색·교시), colors.xml, strings.xml, themes.xml'],
    ['app/src/main/res/drawable/, color/, menu/', '아이콘·배경 drawable, 글자 색 selector, 더보기 메뉴'],
    ['app/src/main/AndroidManifest.xml', '액티비티 3개, 인터넷 권한(에브리타임 링크용)'],
    ['app/src/test/', 'JUnit 단위 테스트'],
    ['build.gradle.kts, settings.gradle.kts, gradle/', '빌드 설정'],
], [7.0, 10.0])

doc.save(OUT)
print('saved', OUT)
