package com.changhwan.campuswizard.model;

import android.content.Context;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// 정한 시간표를 앱 내부 파일(timetable.txt)에 한 줄에 수업 하나씩 저장·복원 (앱을 껐다 켜도 남게)
// 줄: 과목명 \t 강의실 \t 요일번호(0=월) \t 시작(분) \t 끝(분)
public class TimetableStore {
    private static final String FILE = "timetable.txt";

    public static String format(List<Course> courses) {
        StringBuilder sb = new StringBuilder();
        for (Course c : courses) {
            sb.append(c.name).append('\t').append(c.room).append('\t').append(c.day.ordinal()).append('\t')
                    .append(c.startMin).append('\t').append(c.endMin).append('\n');
        }
        return sb.toString();
    }

    // 읽을 수 없는 줄은 건너뜀
    public static List<Course> parse(String text) {
        List<Course> result = new ArrayList<>();
        for (String line : text.split("\r?\n")) {
            String[] p = line.split("\t");
            if (p.length < 5) continue;
            try {
                result.add(new Course(p[0], p[1], Day.values()[Integer.parseInt(p[2])],
                        Integer.parseInt(p[3]), Integer.parseInt(p[4])));
            } catch (RuntimeException e) {
                // 형식이 다른 줄
            }
        }
        return result;
    }

    // 저장된 게 없거나 못 읽으면 빈 목록
    public static List<Course> load(Context context) {
        try (var in = context.openFileInput(FILE)) {
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (FileNotFoundException e) {
            return new ArrayList<>();
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    public static void save(Context context, List<Course> courses) {
        try (var out = context.openFileOutput(FILE, Context.MODE_PRIVATE)) {
            out.write(format(courses).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // 저장 실패는 이번 실행에만 영향: 화면에는 그대로 보임
        }
    }
}
