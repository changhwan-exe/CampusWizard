# 보고서용 그림: 화면 흐름도, 클래스 구조도 (PIL 로 그림)
# 실행: python 보고서/작업파일/make_diagrams.py  -> 보고서/작업파일/img/flow.png, classes.png
# 보고서에는 본문 폭(17cm)으로 들어가므로 가로 1840px 기준, 글자는 28px 이상(인쇄 약 6pt 이상)
import math
import os

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
IMG = os.path.join(HERE, 'img')
FONT = r'C:\Windows\Fonts\malgun.ttf'
FONT_B = r'C:\Windows\Fonts\malgunbd.ttf'
MONO = r'C:\Windows\Fonts\consola.ttf'

PRIMARY = (91, 76, 240)
SOFT = (239, 237, 255)
INK = (25, 31, 40)
SUB = (90, 98, 110)
LINE = (190, 196, 206)
GOOD = (14, 140, 100)
ORANGE = (190, 110, 0)


def font(size, bold=False):
    return ImageFont.truetype(FONT_B if bold else FONT, size)


def mono(size):
    return ImageFont.truetype(MONO, size)


def arrow(d, x1, y1, x2, y2, color=INK, width=4, dashed=False):
    if dashed:
        n = max(2, int(math.hypot(x2 - x1, y2 - y1) / 20))
        for i in range(0, n, 2):
            a, b = i / n, min(1, (i + 1) / n)
            d.line([x1 + (x2 - x1) * a, y1 + (y2 - y1) * a, x1 + (x2 - x1) * b, y1 + (y2 - y1) * b],
                   fill=color, width=width)
    else:
        d.line([x1, y1, x2, y2], fill=color, width=width)
    ang = math.atan2(y2 - y1, x2 - x1)
    L = 24
    p1 = (x2 - L * math.cos(ang - 0.45), y2 - L * math.sin(ang - 0.45))
    p2 = (x2 - L * math.cos(ang + 0.45), y2 - L * math.sin(ang + 0.45))
    d.polygon([(x2, y2), p1, p2], fill=color)


def flow():
    W, H = 1840, 850
    im = Image.new('RGB', (W, H), 'white')
    d = ImageDraw.Draw(im)

    # 가운데 화면 3개
    bw, bh, y = 400, 260, 330
    xs = [350, 880, 1410]
    screens = [('① 과목 담기', ['MainActivity', 'ListView 분반 목록', '요약 카드']),
               ('② 조건 고르기', ['ConditionActivity', 'CheckBox · Switch', 'RadioGroup']),
               ('③ 추천 결과', ['ResultActivity', 'ViewPager2 + 순위 탭', 'GridView · 동선 지도'])]
    for x, (title, lines) in zip(xs, screens):
        d.rounded_rectangle([x, y, x + bw, y + bh], radius=24, fill=SOFT, outline=PRIMARY, width=5)
        d.text((x + bw / 2, y + 42), title, font=font(38, True), fill=PRIMARY, anchor='mm')
        for i, ln in enumerate(lines):
            d.text((x + bw / 2, y + 108 + i * 50), ln, font=font(30), fill=INK, anchor='mm')

    # 앞으로: Intent (A, B 는 본문 표에서 설명)
    for k in range(2):
        x1, x2 = xs[k] + bw, xs[k + 1]
        arrow(d, x1 + 4, y + 110, x2 - 4, y + 110, PRIMARY, 6)
        d.text(((x1 + x2) / 2, y + 70), 'Intent', font=font(28, True), fill=PRIMARY, anchor='mm')
        d.text(((x1 + x2) / 2, y + 150), '(%s)' % 'AB'[k], font=font(28, True), fill=PRIMARY, anchor='mm')

    # ③ -> ② 조건 바꾸기
    arrow(d, xs[2] - 4, y + 215, xs[1] + bw + 4, y + 215, SUB, 4)
    d.text(((xs[1] + bw + xs[2]) / 2, y + 245), 'finish()', font=mono(26), fill=SUB, anchor='mm')

    # 아래: 돌아가기
    yb = y + bh + 70
    d.line([xs[1] + bw / 2, y + bh, xs[1] + bw / 2, yb], fill=SUB, width=4)
    d.line([xs[1] + bw / 2, yb, xs[0] + bw / 2 + 70, yb], fill=SUB, width=4)
    arrow(d, xs[0] + bw / 2 + 70, yb, xs[0] + bw / 2 + 70, y + bh + 6, SUB, 4)
    d.text(((xs[0] + xs[1] + bw) / 2 + 40, yb + 32), '뒤로: finish()', font=font(28), fill=SUB, anchor='mm')
    yb2 = yb + 110
    d.line([xs[2] + bw / 2, y + bh, xs[2] + bw / 2, yb2], fill=SUB, width=4)
    d.line([xs[2] + bw / 2, yb2, xs[0] + bw / 2 - 70, yb2], fill=SUB, width=4)
    arrow(d, xs[0] + bw / 2 - 70, yb2, xs[0] + bw / 2 - 70, y + bh + 6, SUB, 4)
    d.text(((xs[0] + xs[2] + bw) / 2, yb2 + 34), '과목 고치기: FLAG_ACTIVITY_CLEAR_TOP (담아 둔 분반 유지)',
           font=font(28), fill=SUB, anchor='mm')

    # 왼쪽: ① 위에 뜨는 대화상자 / 메뉴
    items = ['분반 추가·수정', '불러오기 고르기', '더보기 메뉴']
    for i, t in enumerate(items):
        by = 300 + i * 115
        d.rounded_rectangle([20, by, 290, by + 90], radius=18, fill='white', outline=LINE, width=4)
        d.text((155, by + 45), t, font=font(29, True), fill=INK, anchor='mm')
        arrow(d, xs[0] - 2, by + 45, 294, by + 45, SUB, 4, dashed=True)

    # 위: 불러오기 3가지
    sx, sy = 350, 60
    d.rounded_rectangle([sx, sy, sx + 930, sy + 170], radius=20, fill=(248, 248, 250), outline=LINE, width=4)
    d.text((sx + 465, sy + 50), '시간표 불러오기 → 목록에 합치기', font=font(32, True), fill=INK, anchor='mm')
    d.text((sx + 465, sy + 115), 'UWIN 엑셀 · 캡처 이미지 · 에타 링크', font=font(30), fill=SUB, anchor='mm')
    arrow(d, sx + 200, sy + 170, sx + 200, y - 4, SUB, 4, dashed=True)

    # 범례
    d.text((W - 30, 120), '실선 = 화면 이동', font=font(28), fill=SUB, anchor='rm')
    d.text((W - 30, 165), '점선 = 같은 화면 위의', font=font(28), fill=SUB, anchor='rm')
    d.text((W - 30, 205), '대화상자 · 메뉴', font=font(28), fill=SUB, anchor='rm')
    im.save(os.path.join(IMG, 'flow.png'))


def classes():
    W, H = 1840, 1080
    im = Image.new('RGB', (W, H), 'white')
    d = ImageDraw.Draw(im)

    kinds = {'act': (SOFT, PRIMARY, '화면'), 'logic': ((227, 248, 239), GOOD, '계산'),
             'view': ((255, 244, 230), ORANGE, '화면 부품'), 'imp': ((245, 245, 248), SUB, '불러오기')}

    def cbox(x, y, w, title, lines, kind):
        fill, edge, tag = kinds[kind]
        h = 78 + 42 * len(lines)
        d.rounded_rectangle([x, y, x + w, y + h], radius=20, fill=fill, outline=edge, width=5)
        d.text((x + 22, y + 14), title, font=font(34, True), fill=edge)
        d.text((x + w - 20, y + 34), '[' + tag + ']', font=font(26, True), fill=edge, anchor='rm')
        for i, ln in enumerate(lines):
            d.text((x + 22, y + 70 + i * 42), ln, font=font(28), fill=INK)
        return (x, y, w, h)

    a1 = cbox(20, 30, 580, 'MainActivity', ['분반 목록, 추가·수정 대화상자', '불러오기 3가지'], 'act')
    a2 = cbox(630, 30, 580, 'ConditionActivity', ['공강 요일 · 계단 · 우선순위', '실시간 조합 수'], 'act')
    a3 = cbox(1240, 30, 580, 'ResultActivity', ['순위 탭 (ViewPager2)', '→ ResultFragment 한 페이지'], 'act')

    v2 = cbox(20, 380, 580, '불러오기', ['Importer · UwinImporter', 'TimetableOcr', 'EverytimeImporter'], 'imp')
    l1 = cbox(630, 380, 580, 'TimetableMaker', ['search · fits : 재귀 + 가지치기', 'score : 점수 계산', 'emptyReason : 0개 이유'], 'logic')
    v1 = cbox(1240, 380, 580, '어댑터 · 뷰', ['SectionAdapter (ListView)', 'CellAdapter (GridView)', 'RouteMapView (Canvas)'], 'view')

    l3 = cbox(250, 770, 620, 'Section / Combination', ['수업 한 칸 · 분반 묶음', '조합 하나 + 점수'], 'logic')
    l2 = cbox(970, 770, 620, 'Campus', ['건물 좌표 · 엘리베이터', '이동 시간 · 빠듯한 이동'], 'logic')

    def bot(b, dx=0):
        return (b[0] + b[2] / 2 + dx, b[1] + b[3])

    def top(b, dx=0):
        return (b[0] + b[2] / 2 + dx, b[1])

    for a, b in [(a1, a2), (a2, a3)]:
        arrow(d, a[0] + a[2] + 2, a[1] + 70, b[0] - 2, b[1] + 70, PRIMARY, 6)
    arrow(d, *bot(a1), *top(v2), SUB, 4, dashed=True)
    arrow(d, *bot(a2), *top(l1), SUB, 4)
    arrow(d, *bot(a3, -200), *top(l1, 200), SUB, 4)
    arrow(d, *bot(a3), *top(v1), SUB, 4, dashed=True)
    arrow(d, *bot(l1, -150), *top(l3, 150), SUB, 4)
    arrow(d, *bot(l1, 150), *top(l2, -150), SUB, 4)
    arrow(d, *bot(v2, 150), *top(l3, -150), SUB, 4)
    arrow(d, *bot(v1, -150), *top(l2, 150), SUB, 4)

    d.text((W / 2, H - 40), '화살표 = 불러서 씀 (실선: 계산 / 점선: 화면 부품·불러오기)', font=font(28), fill=SUB, anchor='mm')
    im.save(os.path.join(IMG, 'classes.png'))


flow()
classes()
print('ok')
