package com.changhwan.campuswizard.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// 가능한 시간표 조합을 만들고, 우선순위 조건을 앞에서부터 하나씩 적용해 거른 추천을 고름 (docs/추천-로직.md)
public class TimetableMaker {
    // 두 수업 사이 이동 시간(분)
    public interface Mover {
        double minutes(Course a, Course b);
    }

    public static final int MAX_COMBOS = 20000;           // 조합이 이보다 많아지면 더 만들지 않음
    public static final double ROUTE_TOLERANCE = 1.5;     // 동선이 최적보다 이만큼(분, 걷기 약 100m) 이내면 같은 편으로 봄

    // groups: 과목마다 후보 분반들. ranking: 1순위부터. 추천은 서로 다른 조합으로 최대 count 개
    // shortcut: 조합을 MAX_COMBOS 까지만 만들어 그 뒤 조합은 못 봄, 과목·분반이 아주 많아지면 가지치기를 더 일찍 할 것
    public static List<Candidate> make(List<List<Section>> groups, Mover mover, List<Criterion> ranking, int count) {
        List<List<Section>> combos = new ArrayList<>();
        search(groups, 0, new ArrayList<>(), combos);
        List<Candidate> pool = new ArrayList<>();
        for (List<Section> combo : combos) pool.add(new Candidate(combo, mover));

        // 순위에 없는 조건도 뒤에 붙여 동점을 가름
        List<Criterion> order = new ArrayList<>(ranking);
        for (Criterion c : Criterion.values()) {
            if (!order.contains(c)) order.add(c);
        }
        Comparator<Candidate> byOrder = (a, b) -> {
            for (Criterion c : order) {
                int cmp = Double.compare(a.value(c), b.value(c));
                if (cmp != 0) return cmp;
            }
            return 0;
        };

        List<Candidate> result = new ArrayList<>();
        while (result.size() < count && !pool.isEmpty()) {
            List<Candidate> keep = pool;
            for (Criterion c : ranking) {
                double best = Double.MAX_VALUE;
                for (Candidate k : keep) best = Math.min(best, k.value(c));
                double limit = best + (c == Criterion.ROUTE ? ROUTE_TOLERANCE : 0);
                List<Candidate> next = new ArrayList<>();
                for (Candidate k : keep) {
                    if (k.value(c) <= limit) next.add(k);
                }
                keep = next;
            }
            Candidate top = keep.get(0);
            for (Candidate k : keep) {
                if (byOrder.compare(k, top) < 0) top = k;
            }
            result.add(top);
            pool.remove(top);
        }
        return result;
    }

    // 과목마다 분반 하나씩 고르며, 이미 고른 수업과 시간이 겹치면 그 분반은 건너뜀
    private static void search(List<List<Section>> groups, int g, List<Section> picked, List<List<Section>> out) {
        if (out.size() >= MAX_COMBOS) return;
        if (g == groups.size()) {
            out.add(new ArrayList<>(picked));
            return;
        }
        for (Section s : groups.get(g)) {
            if (clashes(s, picked)) continue;
            picked.add(s);
            search(groups, g + 1, picked, out);
            picked.remove(picked.size() - 1);
        }
    }

    private static boolean clashes(Section s, List<Section> picked) {
        for (Section p : picked) {
            for (Course a : s.meetings) {
                for (Course b : p.meetings) {
                    if (a.overlaps(b)) return true;
                }
            }
        }
        return false;
    }
}
