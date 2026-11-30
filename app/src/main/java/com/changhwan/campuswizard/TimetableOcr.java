package com.changhwan.campuswizard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 시간표 캡처 이미지에서 글자 인식(OCR) 결과를 수업 칸으로 바꾸기
// (글자 인식 자체는 MainActivity 에서 ML Kit 으로 하고, 여기서는 글자 위치만 보고 판단 -> 단위 테스트 가능)
//
// 1) 요일 머리줄 찾기: "월" "화" "수" "목" "금" 글자의 가로 위치 = 요일 열
// 2) 시간 눈금 찾기: 왼쪽의 "9시" "10시" (또는 "09:00") 글자의 세로 위치 -> y 좌표를 시각으로 바꾸는 식
// 3) 강의실 글자("7-615")마다: 가로 위치로 요일, 그 위 글자로 과목명
// 4) 수업 블록의 위·아래 끝: 강의실 글자 옆 배경색을 위아래로 따라가서 색이 바뀌는 곳
public class TimetableOcr {

    // 인식된 글자 한 줄과 위치 (픽셀)
    static class Line {
        String text;
        int left, top, right, bottom;

        Line(String text, int left, int top, int right, int bottom) {
            this.text = text.trim();
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        int cx() {
            return (left + right) / 2;
        }

        int cy() {
            return (top + bottom) / 2;
        }
    }

    // 이미지의 픽셀 색 (안드로이드에서는 Bitmap.getPixel, 테스트에서는 가짜 이미지)
    interface Pixels {
        int width();

        int height();

        int rgb(int x, int y);
    }

    static final Pattern HOUR = Pattern.compile("^(?:오전|오후)?\\s*(\\d{1,2})\\s*시$");
    static final Pattern CLOCK = Pattern.compile("(\\d{1,2})\\s*:\\s*(\\d{2})");
    static final Pattern BARE = Pattern.compile("^(\\d{1,2})$");
    static final Pattern ROOM_IN = Pattern.compile("(\\d{1,3})\\s*-\\s*(\\d{3,4})");
    static final Pattern CODE = Pattern.compile("\\(?([A-Z]{1,3}\\d{3,6}-\\d{1,3})\\)?");
    static final Pattern PERSON = Pattern.compile("^[가-힣]{2,4}$");   // 교수님 이름처럼 보이는 줄
    // 강의실처럼 생긴 부분 (O 와 0, l 과 1 을 헷갈린 것까지): "19-5O9"
    static final Pattern ROOM_LIKE = Pattern.compile("[0-9OolI]{1,3}\\s*-\\s*[0-9OolI]{3,4}");

    ArrayList<Line> lines;
    Pixels pixels;
    int[] dayX = new int[5];          // 요일 열 가운데 x (없으면 -1)
    int colHalf;                      // 요일 열 폭의 절반
    double minPerPx, minAtZero;       // 시각(분) = minAtZero + y * minPerPx
    String error;                     // 실패 이유

    TimetableOcr(ArrayList<Line> lines, Pixels pixels) {
        this.lines = new ArrayList<>();
        for (Line l : lines) {
            if (!l.text.isEmpty()) this.lines.add(fix(l));
        }
        this.pixels = pixels;
    }

    // 글자 인식에서 자주 헷갈리는 문자 고치기: 긴 줄표 -> -, 그리고 강의실 부분에서만 O -> 0, l -> 1
    // (줄 전체를 바꾸면 "College English 1" 같은 영어 과목명이 망가지므로 강의실처럼 생긴 부분만)
    static Line fix(Line l) {
        String t = l.text.replace('–', '-').replace('—', '-').replace('ㅡ', '-').replace('~', '-');
        Matcher m = ROOM_LIKE.matcher(t);
        StringBuilder sb = new StringBuilder();
        int last = 0;
        while (m.find()) {
            String part = m.group();
            if (part.matches(".*\\d.*")) {   // 숫자가 하나라도 있어야 강의실로 봄
                part = part.replace('O', '0').replace('o', '0').replace('l', '1').replace('I', '1');
            }
            sb.append(t, last, m.start()).append(part);
            last = m.end();
        }
        sb.append(t.substring(last));
        return new Line(sb.toString(), l.left, l.top, l.right, l.bottom);
    }

    Importer.Result read(Campus campus, int firstBundle) {
        Importer.Result result = new Importer.Result();
        if (!findDays()) {
            error = "요일(월~금) 머리줄을 찾지 못했어요";
            return result;
        }
        if (!findTimeScale()) {
            error = "왼쪽 시간(9시, 10시 …)을 찾지 못했어요";
            return result;
        }

        HashMap<String, Integer> bundleOf = new HashMap<>();
        int next = firstBundle;
        for (Line room : lines) {
            Matcher rm = ROOM_IN.matcher(room.text);
            if (!rm.find()) continue;
            int day = dayOf(room.cx());
            if (day < 0 || room.top < headerBottom) continue;
            String place = rm.group(1) + "-" + rm.group(2);

            // 블록 위·아래 끝 (픽셀 색으로), 못 찾으면 글자 위치로 대신
            int[] span = blockSpan(room, day);
            int top = span[0], bottom = span[1];

            // 블록 안, 강의실 글자 위에 있는 글자 = 과목명 (+ 교수님 이름, 과목코드)
            ArrayList<Line> above = new ArrayList<>();
            for (Line l : lines) {
                if (l == room || dayOf(l.cx()) != day) continue;
                if (l.top >= top - 2 && l.bottom <= room.top + 2 && l.cy() < room.cy()) above.add(l);
            }
            Collections.sort(above, new Comparator<Line>() {
                @Override
                public int compare(Line a, Line b) {
                    return a.top - b.top;
                }
            });
            String code = null;
            ArrayList<String> names = new ArrayList<>();
            for (Line l : above) {
                Matcher cm = CODE.matcher(l.text);
                if (cm.find() && l.text.replaceAll("[()\\s]", "").equals(cm.group(1))) code = cm.group(1);
                else if (!ROOM_IN.matcher(l.text).find()) names.add(l.text);
            }
            // 에브리타임: 과목명 / 교수님 / 강의실 -> 강의실 바로 위 짧은 한글 이름 줄은 교수님으로 보고 뺌
            // (한계: 교수님 줄이 없는데 긴 과목명의 둘째 줄이 "래밍"처럼 짧으면 과목명 끝이 빠짐 -> 목록에서 고치면 됨)
            if (names.size() >= 2 && PERSON.matcher(names.get(names.size() - 1)).matches()) {
                names.remove(names.size() - 1);
            }
            if (names.isEmpty()) {
                result.skipped.add(place + " (과목명을 못 읽음)");
                continue;
            }
            // 긴 과목명은 두 줄로 나뉘어 인식되므로 이어 붙임 (영어끼리만 띄어쓰기)
            StringBuilder nb = new StringBuilder();
            for (String part : names) {
                if (nb.length() > 0 && Character.isLetter(nb.charAt(nb.length() - 1))
                        && nb.charAt(nb.length() - 1) < 128 && part.charAt(0) < 128) nb.append(' ');
                nb.append(part);
            }
            // 분반을 묶는 기준도 정리한 이름으로 ("인공지능기초 및응용" 과 "인공지능기초및응용" 이 한 분반)
            String name = Importer.cleanName(nb.toString());

            int startMin = snap(toMinute(top)), endMin = snap(toMinute(bottom));
            String key = code != null ? code : name;
            if (!bundleOf.containsKey(key)) bundleOf.put(key, next++);
            result.addSlot(name, day, startMin, endMin, place, bundleOf.get(key), campus);
        }
        if (result.sections.isEmpty() && result.skipped.isEmpty()) error = "강의실(예: 7-615)이 적힌 수업을 찾지 못했어요";
        return result;
    }

    int headerBottom;   // 요일 머리줄 아래 끝 y

    // 1) 요일 머리줄: 한 글자 "월" ~ "금" (또는 "월요일") 중 가장 위에 있는 것
    boolean findDays() {
        Line[] header = new Line[5];
        for (Line l : lines) {
            String t = l.text.replace("요일", "");
            if (t.length() != 1) continue;
            int d = Section.DAYS.indexOf(t);
            if (d < 0) continue;
            if (header[d] == null || l.top < header[d].top) header[d] = l;
        }
        headerBottom = 0;
        for (int d = 0; d < 5; d++) {
            dayX[d] = header[d] == null ? -1 : header[d].cx();
            if (header[d] != null) headerBottom = Math.max(headerBottom, header[d].bottom);
        }
        // 찾은 요일들의 간격으로 빠진 요일 채우기
        int found = 0, first = -1, last = -1;
        for (int d = 0; d < 5; d++) {
            if (dayX[d] >= 0) {
                found++;
                if (first < 0) first = d;
                last = d;
            }
        }
        if (found < 2) return false;
        double step = (dayX[last] - dayX[first]) / (double) (last - first);
        if (step <= 0) return false;
        for (int d = 0; d < 5; d++) {
            if (dayX[d] < 0) dayX[d] = (int) Math.round(dayX[first] + (d - first) * step);
        }
        colHalf = (int) (step / 2);
        return true;
    }

    int dayOf(int x) {
        for (int d = 0; d < 5; d++) {
            if (Math.abs(x - dayX[d]) <= colHalf) return d;
        }
        return -1;
    }

    // 2) 시간 눈금: 월요일 열보다 왼쪽에 있는 "9시" "10시" "09:00" 같은 글자
    // 눈금 글자는 보통 한 칸의 세로 가운데에 있으므로, 글자 가운데 = 그 칸 시작 시각 + 칸 길이/2
    boolean findTimeScale() {
        ArrayList<double[]> marks = new ArrayList<>();   // {y, 분}
        int clockMarks = 0;                              // "09:00" 모양 눈금 수
        int leftLimit = dayX[0] - colHalf;
        for (Line l : lines) {
            if (l.cx() >= leftLimit || l.top < headerBottom) continue;
            int minute = -1;
            Matcher m = HOUR.matcher(l.text);
            Matcher c = CLOCK.matcher(l.text);
            Matcher b = BARE.matcher(l.text);
            if (m.matches()) minute = Integer.parseInt(m.group(1)) * 60;
            else if (c.find()) {
                minute = Integer.parseInt(c.group(1)) * 60 + Integer.parseInt(c.group(2));
                clockMarks++;
            }
            else if (b.matches()) minute = Integer.parseInt(b.group(1)) * 60;
            if (minute < 0) continue;
            if (minute < 8 * 60) minute += 12 * 60;   // 오후 1시를 "1시"로 쓴 경우
            marks.add(new double[]{l.cy(), minute});
        }
        if (marks.size() < 2) return false;

        // 가장 위 눈금과 가장 아래 눈금, 두 점을 지나는 직선: 분 = a + minPerPx * y
        double[] topMark = marks.get(0), bottomMark = marks.get(0);
        for (double[] p : marks) {
            if (p[0] < topMark[0]) topMark = p;
            if (p[0] > bottomMark[0]) bottomMark = p;
        }
        if (bottomMark[0] == topMark[0]) return false;
        minPerPx = (bottomMark[1] - topMark[1]) / (bottomMark[0] - topMark[0]);
        if (minPerPx <= 0) return false;
        double a = topMark[1] - minPerPx * topMark[0];

        // 눈금 간격(분) 구하기: 눈금 글자 가운데 = 칸 가운데
        ArrayList<Double> ms = new ArrayList<>();
        for (double[] p : marks) ms.add(p[1]);
        Collections.sort(ms);
        double gap = 60;
        for (int i = 1; i < ms.size(); i++) {
            if (ms.get(i) > ms.get(i - 1)) {
                gap = Math.min(gap, ms.get(i) - ms.get(i - 1));
            }
        }
        // 예) 에브리타임의 "9시" 글자 가운데(y=80) = 9시 칸의 가운데 = 9:30 이므로 칸 길이 절반(30분)을 더함
        // "09:00" 모양 눈금은 보통 격자선 옆에 붙어 있으므로 보정하지 않음
        boolean onLine = clockMarks * 2 > marks.size();
        minAtZero = onLine ? a : a + gap / 2;
        return true;
    }

    double toMinute(int y) {
        return minAtZero + y * minPerPx;
    }

    // 15분 단위로 맞춤 (블록 끝이 10:49 로 읽혀도 10:45)
    static int snap(double minute) {
        return (int) Math.round(minute / 15.0) * 15;
    }

    // 4) 블록 위·아래 끝: 강의실 글자 바로 오른쪽 배경색에서 시작해 위아래로 같은 색(또는 다른 글자 위)인 동안 이동
    int[] blockSpan(Line room, int day) {
        // 픽셀로 못 찾을 때 대신 쓸 범위: 강의실 글자 위로 줄 간격이 촘촘하게 이어진 글자들의 맨 위
        int lineH = Math.max(1, room.bottom - room.top);
        int topText = room.top;
        boolean moved = true;
        while (moved) {
            moved = false;
            for (Line l : lines) {
                if (l != room && dayOf(l.cx()) == day && l.top < topText && l.top > headerBottom   // 요일 머리줄은 빼고
                        && l.bottom <= topText + 2 && topText - l.bottom < lineH) {
                    topText = l.top;
                    moved = true;
                }
            }
        }
        int[] fallback = {topText, room.bottom};
        if (pixels == null) return fallback;

        int colRight = dayX[day] + colHalf - 2;
        int x = Math.min(room.right + 6, colRight);
        int y0 = room.cy();
        if (x < 0 || x >= pixels.width() || y0 < 0 || y0 >= pixels.height()) return fallback;
        int bg = pixels.rgb(x, y0);

        int top = y0;
        while (top - 1 > headerBottom && (similar(pixels.rgb(x, top - 1), bg) || insideText(x, top - 1))) top--;
        int bottom = y0;
        while (bottom + 1 < pixels.height() && (similar(pixels.rgb(x, bottom + 1), bg) || insideText(x, bottom + 1))) bottom++;

        // 글자보다 좁게 잡히면(배경을 잘못 고른 경우) 글자 위치 사용
        if (top > topText || bottom < room.bottom) return fallback;
        // 너무 길게 잡혀도(블록 밖 흰 배경을 따라간 경우: 4시간 넘음, 머리줄이나 이미지 끝에 닿음) 글자 위치 사용
        if ((bottom - top) * minPerPx > 240 || top - 1 <= headerBottom || bottom + 1 >= pixels.height()) return fallback;
        return new int[]{top, bottom + 1};
    }

    boolean insideText(int x, int y) {
        for (Line l : lines) {
            if (x >= l.left - 2 && x <= l.right + 2 && y >= l.top - 2 && y <= l.bottom + 2) return true;
        }
        return false;
    }

    static boolean similar(int c1, int c2) {
        int dr = ((c1 >> 16) & 0xFF) - ((c2 >> 16) & 0xFF);
        int dg = ((c1 >> 8) & 0xFF) - ((c2 >> 8) & 0xFF);
        int db = (c1 & 0xFF) - (c2 & 0xFF);
        return dr * dr + dg * dg + db * db < 18 * 18;
    }
}
