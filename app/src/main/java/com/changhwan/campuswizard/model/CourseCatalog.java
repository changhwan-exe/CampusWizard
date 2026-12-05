package com.changhwan.campuswizard.model;

import android.content.Context;
import com.changhwan.campuswizard.R;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// res/raw/courses.txt (탭으로 나뉜 개설강좌 표, 한 줄 = 분반 하나) 읽기
// 열: 0 이수구분, 1 과목번호, 2 과목명, 3 분반, 4 학년, 5 과정, 6 학점, 7 강의시간, 8 교수, 9 강의실
//   강의시간 "월3,수1,2": 요일 글자 뒤로 교시가 이어지고, 글자 없는 토큰은 앞 요일에 붙음
//   "7A,7B": 한 교시의 앞·뒤 30분.  1교시 = 09:00, 한 교시 60분
//   강의실 "19-509,19-509": 요일 묶음마다 하나, 모자라면 마지막 것
public class CourseCatalog {
    private static final int FIRST_MIN = 9 * 60;

    public static List<Section> load(Context context) {
        try (InputStream in = context.getResources().openRawResource(R.raw.courses)) {
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static List<Section> parse(String text) {
        List<Section> result = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            String[] c = line.split("\t");
            if (c.length < 10) continue;
            try {
                List<Course> meetings = meetings(c[2].trim(), c[7].trim(), c[9].trim().split(","));
                if (!meetings.isEmpty()) result.add(new Section(c[1].trim(), c[2].trim(), c[3].trim(), c[0].trim(), c[8].trim(), meetings));
            } catch (RuntimeException e) {
                // 형식이 다르거나 토요일 같은 지원하지 않는 요일이 든 줄은 건너뜀
            }
        }
        return result;
    }

    private static List<Course> meetings(String name, String time, String[] rooms) {
        List<Course> list = new ArrayList<>();
        Day day = null;
        int group = -1, start = -1, end = -1;   // start < 0 이면 이어 붙일 블록 없음
        for (String token : time.split(",")) {
            int dayIndex = "월화수목금".indexOf(token.charAt(0));
            if (dayIndex >= 0) {
                if (start >= 0) list.add(block(name, rooms, group, day, start, end));
                day = Day.values()[dayIndex];
                group++;
                start = -1;
                token = token.substring(1);
            }
            char last = token.charAt(token.length() - 1);
            boolean half = last == 'A' || last == 'B';
            int period = Integer.parseInt(half ? token.substring(0, token.length() - 1) : token);
            int s = FIRST_MIN + (period - 1) * 60 + (last == 'B' ? 30 : 0);
            int e = s + (half ? 30 : 60);
            if (day == null) throw new IllegalArgumentException("요일 없이 시작: " + time);
            if (start >= 0 && s == end) {
                end = e;   // 바로 이어지는 시간은 블록 하나로
            } else {
                if (start >= 0) list.add(block(name, rooms, group, day, start, end));
                start = s;
                end = e;
            }
        }
        if (start >= 0) list.add(block(name, rooms, group, day, start, end));
        return list;
    }

    private static Course block(String name, String[] rooms, int group, Day day, int start, int end) {
        return new Course(name, rooms[Math.min(group, rooms.length - 1)].trim(), day, start, end);
    }
}
