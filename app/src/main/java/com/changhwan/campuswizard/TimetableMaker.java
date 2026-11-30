package com.changhwan.campuswizard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

// 조합 생성 -> 필터 -> 점수 계산 -> 정렬
public class TimetableMaker {
    static final int RUSH_PENALTY = 30;          // 쉬는 시간 안에 못 가는 구간 감점
    static final int STAIRS_PENALTY = 2;         // 계단 피하기: 계단으로 1층 오를 때마다 감점
    static final double MOVE_PER_MIN = 0.6;      // 이동 1분 = 0.6점 (걷기 60m/분이라 100m당 1점과 같음)

    // 우선순위별 가중치 {동선, 공강, 늦게 시작}
    static final int[][] WEIGHTS = {
            {3, 1, 1},   // 동선 우선
            {1, 3, 1},   // 공강 우선
            {1, 1, 3}    // 늦게 시작
    };

    Campus campus;
    ArrayList<ArrayList<ArrayList<Section>>> groups;   // 과목 -> 분반 -> 수업 칸
    boolean[] freeDays;
    ArrayList<Combination> results = new ArrayList<>();

    TimetableMaker(Campus campus) {
        this.campus = campus;
    }

    ArrayList<Combination> make(ArrayList<Section> sections, boolean[] freeDays,
                                boolean avoidStairs, int priority) {
        results = new ArrayList<>();
        this.freeDays = freeDays;
        groups = Section.bundles(sections);
        if (groups.isEmpty()) return results;

        search(0, new ArrayList<Section>());

        for (Combination c : results) score(c, avoidStairs, priority);
        Collections.sort(results, new Comparator<Combination>() {
            @Override
            public int compare(Combination a, Combination b) {
                return Double.compare(a.score, b.score);
            }
        });
        return results;
    }

    // 1. 조합 생성: 그룹 g 에서 분반 하나를 고르고 다음 그룹으로 (재귀)
    void search(int g, ArrayList<Section> picked) {
        if (g == groups.size()) {                   // 모든 그룹에서 하나씩 골랐으면 완성
            results.add(new Combination(new ArrayList<>(picked)));
            return;
        }
        for (ArrayList<Section> bundle : groups.get(g)) {   // 분반 하나 = 수업 칸 1개 이상
            if (!fits(bundle, picked)) continue;   // 2. 필터 + 가지치기
            picked.addAll(bundle);
            search(g + 1, picked);
            for (int i = 0; i < bundle.size(); i++) picked.remove(picked.size() - 1);   // 되돌리고 다음 분반
        }
    }

    // 분반의 모든 수업 칸이 공강 요일이 아니고, 이미 고른 수업과 시간이 안 겹치면 true
    boolean fits(ArrayList<Section> bundle, ArrayList<Section> picked) {
        for (Section s : bundle) {
            if (freeDays[s.day]) return false;
            for (Section p : picked) {
                if (s.overlaps(p)) return false;
            }
        }
        return true;
    }

    // 조합이 0개일 때 이유 찾기: 모든 분반이 공강 요일에 걸린 과목이 있는지
    String emptyReason(ArrayList<Section> sections, boolean[] freeDays) {
        for (ArrayList<ArrayList<Section>> group : Section.bundles(sections)) {
            String name = group.get(0).get(0).name;
            boolean possible = false;
            for (ArrayList<Section> bundle : group) {   // 공강 요일에 걸리지 않는 분반이 하나라도 있는지
                boolean ok = true;
                for (Section s : bundle) {
                    if (freeDays[s.day]) ok = false;
                }
                if (ok) possible = true;
            }
            if (!possible) {
                return "'" + name + "'의 분반이 모두 쉬고 싶은 요일에 있어요.\n공강 요일을 하나 빼 보세요.";
            }
        }
        return "어떤 조합을 골라도 수업 시간이 겹쳐요.\n분반을 더 담거나 공강 요일을 줄여 보세요.";
    }

    // 3~5. 동선(걷기 + 층 이동) / 계단 / 우선순위 가중치로 점수 계산 (낮을수록 좋음)
    void score(Combination c, boolean avoidStairs, int priority) {
        int dist = 0, rush = 0, days = 0, early = 0, stairs = 0, maxFloor = 0;
        int first = 9;
        double minutes = 0;

        for (int d = 0; d < 5; d++) {
            ArrayList<Section> today = c.sectionsOn(d);
            if (today.isEmpty()) continue;
            days++;
            early += Math.max(0, 5 - today.get(0).start);   // 1교시 시작이면 4점
            first = Math.min(first, today.get(0).start);

            for (int i = 0; i + 1 < today.size(); i++) {
                Section a = today.get(i);
                Section b = today.get(i + 1);
                dist += campus.distance(a.building, b.building);
                minutes += campus.moveMinutes(a, b);     // 엘리베이터 없는 고층이면 더 오래 걸림
                if (campus.tooFar(a, b)) rush++;
            }
        }
        for (Section s : c.sections) {
            stairs += campus.stairFloors(s);              // 엘리베이터 있는 건물은 0
            maxFloor = Math.max(maxFloor, s.floor);
        }

        int[] w = WEIGHTS[priority];
        double move = minutes * MOVE_PER_MIN + rush * RUSH_PENALTY;
        c.score = w[0] * move + w[1] * days * 5 + w[2] * early
                + (avoidStairs ? stairs * STAIRS_PENALTY : 0);

        c.totalDistance = dist;
        c.totalMinutes = (int) Math.round(minutes);
        c.stairFloors = stairs;
        c.rushCount = rush;
        c.classDays = days;
        c.maxFloor = maxFloor;
        c.firstPeriod = first;
    }
}
