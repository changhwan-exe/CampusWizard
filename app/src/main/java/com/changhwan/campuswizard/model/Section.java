package com.changhwan.campuswizard.model;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// 개설강좌의 분반 하나. 시간은 요일별 Course 블록으로 들고 있음
public class Section {
    public final String code;     // 과목번호 (분반이 달라도 같음)
    public final String name;
    public final String number;   // 분반 "01"
    public final String category; // 이수구분 (교필, 전필, 교선, 전선). 같은 과목도 분반마다 다를 수 있음
    public final int credits;     // 학점 (분반이 달라도 같음)
    public final String professor;
    public final List<Course> meetings;
    public final int grade;            // 대상 학년 (0 = 학년 구분 없음)
    public final Set<String> tracks;   // 속한 트랙 (컴공, AI, 산업ICT, 데이터수학). 교양은 비어 있음
    public final String area;          // 교양 영역 ("균형·인본" 등). 전공은 빈 문자열
    public final String note;          // 비고 메모 ("원격수업" 등). 없으면 빈 문자열

    public Section(String code, String name, String number, String category, int credits, String professor, List<Course> meetings) {
        this(code, name, number, category, credits, professor, meetings, 0, Collections.emptySet(), "", "");
    }

    public Section(String code, String name, String number, String category, int credits, String professor,
                   List<Course> meetings, int grade, Set<String> tracks, String area, String note) {
        this.code = code;
        this.name = name;
        this.number = number;
        this.category = category;
        this.credits = credits;
        this.professor = professor;
        this.meetings = meetings;
        this.grade = grade;
        this.tracks = tracks;
        this.area = area;
        this.note = note;
    }

    // 교필·교선은 교양, 나머지는 전공으로 나눔
    public boolean isLiberal() {
        return category.startsWith("교");
    }

    // 검색어가 과목명·과목번호·교수 이름에 들어 있는가 (공백·대소문자 무시)
    public boolean matchesQuery(String query) {
        String q = squash(query);
        return q.isEmpty() || squash(name).contains(q) || squash(code).contains(q) || squash(professor).contains(q);
    }

    private static String squash(String s) {
        return s.replaceAll("\\s+", "").toLowerCase();
    }

    // "월·수" (겹치는 요일은 한 번만)
    public String days() {
        Set<String> days = new LinkedHashSet<>();
        for (Course c : meetings) days.add(c.day.label);
        return String.join("·", days);
    }

    // 강의실이 모두 같으면 끝에 한 번만, 다르면 시간마다 붙임: "월 11:00~12:00 · 7-615"
    public String summaryWithRoom() {
        Set<String> rooms = new LinkedHashSet<>();
        for (Course c : meetings) if (c.room != null && !c.room.isEmpty()) rooms.add(c.room);
        if (rooms.size() <= 1) return rooms.isEmpty() ? summary() : summary() + " · " + rooms.iterator().next();
        StringBuilder sb = new StringBuilder();
        for (Course c : meetings) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(c.day.label).append(' ').append(Course.clock(c.startMin)).append('~').append(Course.clock(c.endMin));
            if (c.room != null && !c.room.isEmpty()) sb.append(" · ").append(c.room);
        }
        return sb.toString();
    }

    // "월 11:00~12:00, 수 09:00~11:00"
    public String summary() {
        StringBuilder sb = new StringBuilder();
        for (Course c : meetings) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(c.day.label).append(' ').append(Course.clock(c.startMin)).append('~').append(Course.clock(c.endMin));
        }
        return sb.toString();
    }
}
