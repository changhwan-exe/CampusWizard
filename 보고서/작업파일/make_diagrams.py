# 보고서용 그림: 화면 흐름도, 패키지·클래스 구조도 (PIL 로 그림)
# 실행: python 보고서/작업파일/make_diagrams.py  -> 보고서/작업파일/img/flow.png, classes.png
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
    W, H = 1840, 760
    im = Image.new('RGB', (W, H), 'white')
    d = ImageDraw.Draw(im)
    bw, bh, y = 400, 230, 150
    xs = [30, 720, 1410]
    screens = [('① 과목 담기', ['MainActivity', '분반 목록 · 요약 카드']),
               ('② 조건 고르기', ['ConditionActivity', '공강 요일 · 우선순위']),
               ('③ 추천 결과', ['ResultActivity', '순위 탭 · 시간표 · 동선 지도'])]
    for x, (t, ls) in zip(xs, screens):
        box(d, x, y, bw, bh, t, ls)
    # 앞으로 (Intent)
    for i, label in enumerate(['조건 고르러 가기', '시간표 N개 비교하기']):
        x1, x2 = xs[i] + bw, xs[i + 1]
        arrow(d, x1 + 6, y + 80, x2 - 6, y + 80, GREEN)
        center(d, (x1 + x2) / 2, y + 36, label, font(28, True), DARK)
        center(d, (x1 + x2) / 2, y + 100, 'Intent putExtra', font(26), SUB)
    # 되돌아가기
    for i, label in enumerate(['뒤로', '조건 바꾸기 / 과목 고치기']):
        x1, x2 = xs[i + 1], xs[i] + bw
        arrow(d, x1 - 6, y + 175, x2 + 6, y + 175, LINE)
        center(d, (x1 + x2) / 2, y + 185, label, font(26), SUB)
    # 화면 아래 구성 요소
    parts = [(xs[0], ['수업 추가·수정 대화상자', '개설강좌 고르기 대화상자', '삭제·초기화 확인']),
             (xs[1], ['쉬고 싶은 요일 선택', '우선순위 3가지', '만들 수 있는 조합 수(실시간)']),
             (xs[2], ['ViewPager2: 조합 하나 = 한 페이지', 'GridView 블록 시간표', 'RouteMapView 동선 지도'])]
    for x, ls in parts:
        arrow(d, x + bw / 2, y + bh + 6, x + bw / 2, y + bh + 70, LINE, 4)
        d.rounded_rectangle([x - 30, y + bh + 80, x + bw + 30, y + bh + 340], radius=18, fill='white', outline=LINE, width=3)
        for i, ln in enumerate(ls):
            center(d, x + bw / 2, y + bh + 106 + i * 56, ln, font(27), INK)
    center(d, W / 2, 40, '앱 실행 과정: 3단계 화면 (위쪽 진행 바가 지금 몇 단계인지 보여 줌)', font(34, True), DARK)
    im.save(os.path.join(IMG, 'flow.png'))


def classes():
    W, H = 1840, 1000
    im = Image.new('RGB', (W, H), 'white')
    d = ImageDraw.Draw(im)
    # ui 패키지 (화면)
    d.rounded_rectangle([30, 30, 1060, 960], radius=26, fill=(247, 251, 249), outline=GREEN, width=6)
    center(d, 545, 48, 'ui 패키지 : 화면', font(42, True), DARK)
    groups = [
        ('액티비티', [('MainActivity', '① 과목 담기'), ('ConditionActivity', '② 조건 고르기'), ('ResultActivity', '③ 결과 화면'),
                  ('ResultFragment', '조합 하나 = 한 페이지'), ('ResultPagerAdapter', 'ViewPager2 어댑터')]),
        ('대화상자', [('SectionDialog', '수업 추가·수정'), ('CatalogDialog', '개설강좌 고르기·샘플'), ('ConfirmDialogs', '삭제·모두 지우기')]),
        ('화면 부품', [('SectionAdapter', 'ListView 분반 목록'), ('CellAdapter', 'GridView 시간표'), ('FullGridView', '펼쳐지는 GridView'),
                   ('RouteMapView', 'Canvas 동선 지도'), ('Ui', 'dp · 여백 · 배경')]),
    ]
    for (title, items), x in zip(groups, [55, 400, 745]):
        w = 310
        h = 80 + 86 * len(items)
        d.rounded_rectangle([x, 120, x + w, 120 + h], radius=18, fill=SOFT, outline=GREEN, width=4)
        center(d, x + w / 2, 132, title, font(32, True), DARK)
        for i, (n, desc) in enumerate(items):
            d.text((x + 18, 190 + i * 86), n, font=font(28, True), fill=INK)
            d.text((x + 18, 224 + i * 86), desc, font=font(24), fill=SUB)
    # 리소스
    d.rounded_rectangle([55, 640, 1035, 940], radius=18, fill='white', outline=LINE, width=3)
    center(d, 545, 654, '리소스·데이터 파일 (res/)', font(32, True), DARK)
    rows = ['layout/*.xml  화면·대화상자·목록 항목 레이아웃', 'drawable/  카드·입력칸 모양, 벡터 아이콘',
            'values/arrays.xml  건물 표(좌표·엘리베이터·걷는 시간)', 'raw/campus_map.txt  OpenStreetMap 건물·길·녹지',
            'raw/courses.txt  개설강좌 표']
    for i, r in enumerate(rows):
        d.text((85, 710 + i * 42), r, font=font(27), fill=INK)
    # model 패키지 (계산·데이터)
    d.rounded_rectangle([1170, 30, 1810, 960], radius=26, fill=(247, 249, 253), outline=BLUE, width=6)
    center(d, 1490, 48, 'model 패키지 : 계산·데이터', font(40, True), BLUE)
    items = [('Section', '수업 한 칸, 분반 묶기, 조합 수'), ('Combination', '조합 하나와 점수'),
             ('TimetableMaker', '조합 탐색 + 점수 + 정렬'), ('Campus', '건물 표, 이동 시간'),
             ('CampusMap', '지도 읽기, 최단 경로'), ('Importer', '수업 검사, 합치기'),
             ('CourseListImporter', '개설강좌 표 읽기')]
    for i, (n, desc) in enumerate(items):
        yy = 125 + i * 118
        d.rounded_rectangle([1195, yy, 1785, yy + 100], radius=16, fill=BLUE_SOFT, outline=BLUE, width=3)
        d.text((1215, yy + 8), n, font=font(32, True), fill=BLUE)
        d.text((1215, yy + 54), desc, font=font(26), fill=INK)
    arrow(d, 1070, 500, 1160, 500, DARK, 7)
    center(d, 1115, 440, '불러 씀', font(26), SUB)
    im.save(os.path.join(IMG, 'classes.png'))


flow()
classes()
