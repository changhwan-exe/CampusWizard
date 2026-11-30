package com.changhwan.campuswizard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

// 각 그룹에서 분반을 하나씩 고른 시간표 조합 하나
public class Combination {
    ArrayList<Section> sections;
    int totalDistance;   // 총 이동거리 (m)
    int totalMinutes;    // 총 이동 시간 (분, 걷기 + 층 이동)
    int maxFloor;        // 가장 높은 층
    int stairFloors;     // 엘리베이터 없이 계단으로 오르는 층 수 (일주일 합)
    int rushCount;       // 쉬는 시간 안에 이동하기 어려운 구간 수
    int classDays;       // 학교 가는 날 수
    int firstPeriod;     // 일주일 중 가장 이른 시작 교시
    double score;        // 점수 (낮을수록 좋음)

    Combination(ArrayList<Section> sections) {
        this.sections = sections;
    }

    // 그 요일 수업을 시작 교시 순서대로
    ArrayList<Section> sectionsOn(int day) {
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
    Section find(int day, int period) {
        for (Section s : sections) {
            if (s.day == day && s.start <= period && period <= s.end) return s;
        }
        return null;
    }
}
