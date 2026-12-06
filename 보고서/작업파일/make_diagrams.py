# 보고서용 그림: 화면 흐름도, 패키지·클래스 구조도 (PIL 로 그림)
# 실행: python 보고서/작업파일/make_diagrams.py  -> 보고서/작업파일/img/flow.png, classes.png (새 앱 기준)
# 보고서 본문 폭(16cm)에 맞춰 가로 1840px 기준, 글자는 28px 이상(인쇄 약 6pt 이상)
import math
import os

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
IMG = os.path.join(HERE, 'img')
FONT = r'C:\Windows\Fonts\malgun.ttf'
FONT_B = r'C:\Windows\Fonts\malgunbd.ttf'

GREEN = (0, 166, 99)
DARK = (0, 122, 74)
SOFT = (234, 246, 239)
INK = (26, 26, 26)
SUB = (90, 104, 96)
LINE = (184, 196, 189)
BLUE_SOFT = (232, 240, 252)
BLUE = (52, 104, 190)


def font(size, bold=False):
    return ImageFont.truetype(FONT_B if bold else FONT, size)


def arrow(d, x1, y1, x2, y2, color=INK, width=5):
    d.line([x1, y1, x2, y2], fill=color, width=width)
    ang = math.atan2(y2 - y1, x2 - x1)
    L = 26
    p1 = (x2 - L * math.cos(ang - 0.45), y2 - L * math.sin(ang - 0.45))
    p2 = (x2 - L * math.cos(ang + 0.45), y2 - L * math.sin(ang + 0.45))
    d.polygon([(x2, y2), p1, p2], fill=color)


def center(d, cx, y, text, f, fill=INK):
    w = d.textlength(text, font=f)
    d.text((cx - w / 2, y), text, font=f, fill=fill)


def box(d, x, y, w, h, title, lines, fill=SOFT, outline=GREEN, title_color=DARK):
    d.rounded_rectangle([x, y, x + w, y + h], radius=22, fill=fill, outline=outline, width=5)
    center(d, x + w / 2, y + 18, title, font(36, True), title_color)
    for i, ln in enumerate(lines):
        center(d, x + w / 2, y + 74 + i * 42, ln, font(29), INK)


def flow():
    W, H = 1560, 780
    im = Image.new('RGB', (W, H), 'white')
    d = ImageDraw.Draw(im)
    center(d, W / 2, 24, '앱 실행 과정: 메인 -> 마법사 3단계 -> 메인', font(34, True), DARK)
    bw = 300
    d.rounded_rectangle([440, 90, 1545, 420], radius=26, fill=(247, 251, 249), outline=GREEN, width=5)
    d.text((460, 98), 'WizardActivity: Fragment 교체 + WizardViewModel 로 상태 공유', font=font(26, True), fill=DARK)
    boxes = [(15, 'MainActivity', ['저장된 시간표', '오늘 카드 · 지도']),
             (470, '1 과목 담기', ['StepCourses', 'Fragment']),
             (830, '2 조건 고르기', ['StepCondition', 'Fragment']),
             (1190, '3 결과', ['StepResult', 'Fragment'])]
    for x, t, ls in boxes:
        box(d, x, 160, bw, 200, t, ls)
    arrow(d, 15 + bw + 6, 215, 470 - 6, 215, GREEN)
    center(d, (15 + bw + 470) / 2, 170, '마법사', font(24, True), DARK)
    arrow(d, 470 - 6, 310, 15 + bw + 6, 310, GREEN)
    center(d, (15 + bw + 470) / 2, 318, 'putExtra', font(24, True), DARK)
    for a, b in ((470, 830), (830, 1190)):
        arrow(d, a + bw + 6, 260, b - 6, 260, GREEN)
    center(d, 165, 372, '파일에 저장 (TimetableStore)', font(24), DARK)
    parts = [(470, ['courses.txt 읽기', '(CourseCatalog)']), (830, ['우선순위 1~3 고르기', '(Criterion)']),
             (1190, ['조합 만들기·거르기', '(TimetableMaker)', '이동 시간 (Campus)'])]
    for x, ls in parts:
        arrow(d, x + bw / 2, 366, x + bw / 2, 500, LINE, 4)
        d.rounded_rectangle([x - 10, 506, x + bw + 10, 690], radius=18, fill='white', outline=LINE, width=3)
        for i, ln in enumerate(ls):
            center(d, x + bw / 2, 526 + i * 50, ln, font(26), INK)
    im.save(os.path.join(IMG, 'flow.png'))


def classes():
    W, H = 1840, 1000
    im = Image.new('RGB', (W, H), 'white')
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([30, 30, 1060, 960], radius=26, fill=(247, 251, 249), outline=GREEN, width=6)
    center(d, 545, 48, 'ui 패키지 : 화면', font(42, True), DARK)
    groups = [
        ('화면', [('MainActivity', '시간표·오늘 카드·지도'), ('WizardActivity', '단계 Fragment 교체'), ('StepCoursesFragment', '1 과목 담기'),
                ('StepConditionFragment', '2 조건 고르기'), ('StepResultFragment', '3 추천 결과')]),
        ('부품', [('WizardViewModel', '단계 사이 상태 공유'), ('SubjectAdapter', 'ListView 과목·분반'), ('TimetableController', '시간표 격자 생성'),
                ('RouteSection', '요일 칩 + 지도 + 목록'), ('RouteMapView', 'Canvas 지도'),
                ('CandidateAdapter', 'RecyclerView 전체 목록'), ('MiniTimetableView', 'Canvas 미니 시간표')]),
    ]
    for (title, items), x in zip(groups, [55, 555]):
        w = 470
        pitch = 100 if len(items) <= 5 else 78
        h = 80 + pitch * len(items)
        d.rounded_rectangle([x, 120, x + w, 120 + h], radius=18, fill=SOFT, outline=GREEN, width=4)
        center(d, x + w / 2, 132, title, font(32, True), DARK)
        for i, (n, desc) in enumerate(items):
            d.text((x + 20, 190 + i * pitch), n, font=font(30, True), fill=INK)
            d.text((x + 20, 228 + i * pitch), desc, font=font(26), fill=SUB)
    d.rounded_rectangle([55, 760, 1035, 940], radius=18, fill='white', outline=LINE, width=3)
    center(d, 545, 772, '리소스·데이터 파일 (res/)', font(30, True), DARK)
    rows = ['layout/*.xml  화면·목록 항목  /  drawable/  카드·탭·막대 모양', 'values/  strings, themes(style), colors  /  color/  탭 글자색',
            'raw/courses.txt 개설강좌, buildings.txt 건물 표, campus_map.txt 지도']
    for i, r in enumerate(rows):
        d.text((75, 820 + i * 38), r, font=font(25), fill=INK)
    d.rounded_rectangle([1170, 30, 1810, 960], radius=26, fill=(247, 249, 253), outline=BLUE, width=6)
    center(d, 1490, 48, 'model 패키지 : 계산·데이터', font(40, True), BLUE)
    items = [('Day · Course', '요일, 수업 한 칸(호관·층)'), ('Section · CourseCatalog', '분반, 개설강좌 읽기'),
             ('Criterion · Tradeoff', '우선순위 조건, 부딪힘 안내'), ('Candidate', '조합 하나와 조건별 값'),
             ('TimetableMaker', '조합 만들기 + 우선순위로 거르기'), ('Campus', '건물 표, 이동 시간(걷기+층)'),
             ('CampusMap', '지도 읽기, 최단 경로'), ('TimetableStore', '정한 시간표 파일 저장')]
    for i, (n, desc) in enumerate(items):
        yy = 125 + i * 103
        d.rounded_rectangle([1195, yy, 1785, yy + 88], radius=16, fill=BLUE_SOFT, outline=BLUE, width=3)
        d.text((1215, yy + 6), n, font=font(30, True), fill=BLUE)
        d.text((1215, yy + 46), desc, font=font(25), fill=INK)
    arrow(d, 1070, 500, 1160, 500, DARK, 7)
    center(d, 1115, 440, '불러 씀', font(26), SUB)
    im.save(os.path.join(IMG, 'classes.png'))


flow()
classes()
