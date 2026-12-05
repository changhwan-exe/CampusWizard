package com.changhwan.campuswizard.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

// 각 그룹에서 분반을 하나씩 고른 시간표 조합 하나
public class Combination {
    public ArrayList<Section> sections;
    public int totalDistance;   // 총 이동거리 (m)
    public int totalMinutes;    // 총 이동 시간 (분, 걷기 + 층 이동)
    public int maxFloor;        // 가장 높은 층
    public int stairFloors;     // 엘리베이터 없이 계단으로 오르는 층 수 (일주일 합)
    public int classDays;       // 학교 가는 날 수
    public int firstPeriod;     // 일주일 중 가장 이른 시작 교시
    public double score;        // 점수 (낮을수록 좋음)

    public Combination(ArrayList<Section> sections) {
        this.sections = sections;
    }

    // 그 요일 수업을 시작 교시 순서대로
    public ArrayList<Section> sectionsOn(int day) {
        ArrayList<Section> today = new ArrayList<>();
        for (Section s : sections) {
            if (s.day == day) today.add(s);
        }
        Collections.sort(today, new Comparator<Section>() {
            @Override
            public int compare(Section a, Section b) {
                return a.start - b.start;
            }
        });
        return today;
    }

    // 시간표 칸 (요일, 교시)에 들어가는 분반, 없으면 null
    public Section find(int day, int period) {
        for (Section s : sections) {
            if (s.day == day && s.start <= period && period <= s.end) return s;
        }
        return null;
    }
}
