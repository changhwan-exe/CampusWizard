package com.changhwan.campuswizard.model;

import java.util.List;
import java.util.Locale;

// 개설강좌의 분반 하나. 시간은 요일별 Course 블록으로 들고 있음
public class Section {
    public final String code;     // 과목번호 (분반이 달라도 같음)
    public final String name;
    public final String number;   // 분반 "01"
    public final String category; // 이수구분 (교필, 전필, 교선, 전선). 같은 과목도 분반마다 다를 수 있음
    public final int credits;     // 학점 (분반이 달라도 같음)
    public final String professor;
    public final List<Course> meetings;

    public Section(String code, String name, String number, String category, int credits, String professor, List<Course> meetings) {
        this.code = code;
        this.name = name;
        this.number = number;
        this.category = category;
        this.credits = credits;
        this.professor = professor;
        this.meetings = meetings;
    }

    // 교필·교선은 교양, 나머지는 전공으로 나눔
    public boolean isLiberal() {
        return category.startsWith("교");
    }

    // "월 11:00~12:00, 수 09:00~11:00"
    public String summary() {
        StringBuilder sb = new StringBuilder();
        for (Course c : meetings) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(c.day.label).append(' ').append(clock(c.startMin)).append('~').append(clock(c.endMin));
        }
        return sb.toString();
    }

    private static String clock(int min) {
        return String.format(Locale.US, "%02d:%02d", min / 60, min % 60);
    }
}
