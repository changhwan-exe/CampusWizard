package com.changhwan.campuswizard.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// 과목마다 분반을 하나씩 고른 시간표 조합 하나와, 그 조합의 조건별 값 (작을수록 좋음)
public class Candidate {
    public static final int NOON = 12 * 60;   // 이 시각 전에 걸친 수업을 오전으로 봄

    public final List<Section> sections;
    public final List<Course> meetings = new ArrayList<>();   // 요일별 수업 블록 전체
    public final double moveMin;    // 같은 날 연속 수업 사이 이동 시간 일주일 합 (분)
    public final int days;          // 등교하는 요일 수
    public final int morningMin;    // 12시 전에 걸친 수업 시간 합 (분)

    public Candidate(List<Section> sections, TimetableMaker.Mover mover) {
        this.sections = sections;
        for (Section s : sections) meetings.addAll(s.meetings);

        double move = 0;
        int dayCount = 0, morning = 0;
        for (Day day : Day.values()) {
            List<Course> today = new ArrayList<>();
            for (Course c : meetings) {
                if (c.day == day) today.add(c);
            }
            if (today.isEmpty()) continue;
            dayCount++;
            today.sort(Comparator.comparingInt(c -> c.startMin));
            for (int i = 0; i < today.size(); i++) {
                morning += Math.max(0, Math.min(today.get(i).endMin, NOON) - today.get(i).startMin);
                if (i > 0) move += mover.minutes(today.get(i - 1), today.get(i));
            }
        }
        this.moveMin = move;
        this.days = dayCount;
        this.morningMin = morning;
    }

    // 조건에 해당하는 값
    public double value(Criterion c) {
        switch (c) {
            case ROUTE:
                return moveMin;
            case FEWER_DAYS:
                return days;
            default:
                return morningMin;
        }
    }
}
