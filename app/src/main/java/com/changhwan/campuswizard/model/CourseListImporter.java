package com.changhwan.campuswizard.model;

import java.util.regex.Pattern;

// UWINS "강의시간및수업계획서조회" 결과 표를 복사해서 붙여넣은 글자 읽기 (res/raw/courses.txt)
// 한 줄 = 분반 하나: 이수구분 과목번호 교과목명 분반 학년 과정구분 학점 강의시간 담당교수 강의실 ...
//   예) 교선  A01380  기초확률  01  1  학부  3  월4,수3,4  홍길동  7-613,7-613  등급
// 빈 칸이 있으면 칸 위치가 밀릴 수 있어서, 칸 순서 대신 생김새로 찾음
//   과목번호: A01380 같은 영문+숫자 / 그 다음 두 칸: 교과목명, 분반
//   강의시간: "월4,수3,4", "화7A,7B,8A,금7A,7B,8A" (A·B 는 한 교시의 앞·뒤 30분)
//   강의실: "7-613,7-613" (요일 묶음마다 하나, 모자라면 마지막 것)
public class CourseListImporter {

    public static final Pattern CODE = Pattern.compile("[A-Z]{1,3}\\d{4,5}");
    public static final Pattern TIME = Pattern.compile("[월화수목금토일]\\d+[AB]?(,[월화수목금토일]?\\d+[AB]?)*");
    public static final Pattern ROOMS = Pattern.compile("\\d{1,3}-\\d{3,4}(,\\d{1,3}-\\d{3,4})*");
    public static final String WEEK = "월화수목금토일";

    public static Importer.Result parse(String text, Campus campus, int firstBundle) {
        Importer.Result result = new Importer.Result();
        int bundle = firstBundle;
        for (String line : text.split("\\r?\\n")) {
            String[] cells = line.trim().split("\\t+|\\s{2,}");   // 탭, 또는 공백 2칸 이상으로 나눔
            int code = -1;
            String time = null, rooms = "";
            for (int i = 0; i < cells.length; i++) {
                String c = cells[i].trim();
                if (code < 0 && CODE.matcher(c).matches()) code = i;
                else if (time == null && TIME.matcher(c).matches()) time = c;
                else if (ROOMS.matcher(c).matches()) rooms = c;
            }
            if (code < 0 || code + 1 >= cells.length) continue;   // 머리줄, 빈 줄
            String name = cells[code + 1].trim();
            if (time == null) {
                result.skipped.add(name + " (강의시간 없음)");
                continue;
            }
            addTimes(result, name, time, rooms.isEmpty() ? new String[0] : rooms.split(","), bundle++, campus);
        }
        return result;
    }

    // "월4,수3,4" -> 월 4교시, 수 3~4교시. 한 요일 안에서 이어진 시간끼리 수업 칸 하나
    public static void addTimes(Importer.Result result, String name, String time, String[] rooms, int bundle, Campus campus) {
        int day = -1, group = -1, runStart = -1, runEnd = -1;
        for (String t : time.split(",")) {
            if (WEEK.indexOf(t.charAt(0)) >= 0) {
                if (runStart >= 0) result.addSlot(name, day, runStart, runEnd, room(rooms, group), bundle, campus);
                day = WEEK.indexOf(t.charAt(0));
                group++;
                runStart = -1;
                t = t.substring(1);
            }
            char half = t.charAt(t.length() - 1);
            boolean hasHalf = half == 'A' || half == 'B';
            int period = Integer.parseInt(hasHalf ? t.substring(0, t.length() - 1) : t);
            int start = 540 + (period - 1) * 60 + (half == 'B' ? 30 : 0);   // 1교시 = 09:00
            int end = start + (hasHalf ? 30 : 60);
            if (runStart >= 0 && start == runEnd) {
                runEnd = end;   // 바로 이어지는 시간
            } else {
                if (runStart >= 0) result.addSlot(name, day, runStart, runEnd, room(rooms, group), bundle, campus);
                runStart = start;
                runEnd = end;
            }
        }
        if (runStart >= 0) result.addSlot(name, day, runStart, runEnd, room(rooms, group), bundle, campus);
    }

    public static String room(String[] rooms, int group) {
        if (rooms.length == 0) return "";
        return rooms[Math.min(group, rooms.length - 1)];
    }
}
