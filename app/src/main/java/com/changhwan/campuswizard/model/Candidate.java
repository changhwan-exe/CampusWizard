package com.changhwan.campuswizard.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// 과목마다 분반을 하나씩 고른 시간표 조합 하나와, 그 조합의 조건별 값 (작을수록 좋음)
public class Candidate {
    public static final int NOON = 12 * 60;   // 이 시각 전에 걸친 수업을 오전으로 봄
    public static final int LUNCH_FROM = 11 * 60;   // 점심시간대: 이 안에 연속 LUNCH_MIN 분 이상 비어야 점심 확보
    public static final int LUNCH_TO = 14 * 60;
    public static final int LUNCH_MIN = 60;

    public final List<Section> sections;
    public final List<Course> meetings = new ArrayList<>();   // 요일별 수업 블록 전체
    public final double moveMin;    // 같은 날 연속 수업 사이 이동 시간 일주일 합 (분)
    public final int days;          // 등교하는 요일 수
    public final int morningMin;    // 12시 전에 걸친 수업 시간 합 (분)
    public final int lunchMissDays; // 점심을 못 먹는 날 수 (수업 있는 날만 셈)
    public final int gapMin;        // 하루 안 수업 사이 공강 시간의 일주일 합 (분, 우주공강)

    public Candidate(List<Section> sections, TimetableMaker.Mover mover) {
        this.sections = sections;
        for (Section s : sections) meetings.addAll(s.meetings);

        double move = 0;
        int dayCount = 0, morning = 0, lunchMiss = 0, gap = 0;
        for (Day day : Day.values()) {
            List<Course> today = new ArrayList<>();
            for (Course c : meetings) {
                if (c.day == day) today.add(c);
            }
            if (today.isEmpty()) continue;
            dayCount++;
            today.sort(Comparator.comparingInt(c -> c.startMin));
            int free = 0, cursor = LUNCH_FROM;   // 점심시간대에서 가장 긴 빈 시간
            for (int i = 0; i < today.size(); i++) {
                Course c = today.get(i);
                free = Math.max(free, Math.min(c.startMin, LUNCH_TO) - cursor);
                cursor = Math.max(cursor, Math.min(c.endMin, LUNCH_TO));
                if (i > 0) gap += c.startMin - today.get(i - 1).endMin;
                morning += Math.max(0, Math.min(today.get(i).endMin, NOON) - today.get(i).startMin);
                if (i > 0) move += mover.minutes(today.get(i - 1), today.get(i));
            }
            free = Math.max(free, LUNCH_TO - cursor);
            if (free < LUNCH_MIN) lunchMiss++;
        }
        this.moveMin = move;
        this.days = dayCount;
        this.morningMin = morning;
        this.lunchMissDays = lunchMiss;
        this.gapMin = gap;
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
