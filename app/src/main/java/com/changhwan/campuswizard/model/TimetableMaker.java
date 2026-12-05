package com.changhwan.campuswizard.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

// 가능한 시간표 조합을 만들고, 조건을 앞에서부터 하나씩 적용해 거른 추천을 고름 (docs/추천-로직.md)
public class TimetableMaker {
    // 두 수업 사이 이동 시간(분)
    public interface Mover {
        double minutes(Course a, Course b);
    }

    // 거르는 기준 하나: 값이 작을수록 좋고, 최적 + tolerance 이내면 같은 편
    private static final class Key {
        final ToDoubleFunction<Candidate> value;
        final double tolerance;

        Key(ToDoubleFunction<Candidate> value, double tolerance) {
            this.value = value;
            this.tolerance = tolerance;
        }
    }

    public static final int MAX_COMBOS = 20000;           // 조합이 이보다 많아지면 더 만들지 않음
    public static final double ROUTE_TOLERANCE = 1.5;     // 동선이 최적보다 이만큼(분, 걷기 약 100m) 이내면 같은 편으로 봄
    private static final Key LUNCH = new Key(c -> c.lunchMissDays, 0);
    private static final Key GAP = new Key(c -> c.gapMin, 0);

    // 추천 1: 내 순위대로 / 추천 2: 점심 확보를 먼저, 그다음 내 순위 / 추천 3: 우주공강 줄이기를 먼저, 그다음 내 순위
    // 서로 다른 조합이며 조합이 모자라면 적게 돌려줌
    public static List<Candidate> recommend(List<List<Section>> groups, Mover mover, List<Criterion> ranking) {
        List<Candidate> pool = pool(groups, mover);
        List<Candidate> result = new ArrayList<>();
        // 이 순서가 결과 화면 탭 이름(strings.xml 의 result_focus)과 같아야 함
        for (Key lead : new Key[]{null, LUNCH, GAP}) {
            if (pool.isEmpty()) break;
            List<Key> keys = keys(ranking);
            if (lead != null) keys.add(0, lead);
            Candidate top = pick(pool, keys, rest(ranking));
            result.add(top);
            pool.remove(top);
        }
        return result;
    }

    // shortcut: 조합을 MAX_COMBOS 까지만 만들어 그 뒤 조합은 못 봄, 과목·분반이 아주 많아지면 가지치기를 더 일찍 할 것
    private static List<Candidate> pool(List<List<Section>> groups, Mover mover) {
        List<List<Section>> combos = new ArrayList<>();
        search(groups, 0, new ArrayList<>(), combos);
        List<Candidate> pool = new ArrayList<>();
        for (List<Section> combo : combos) pool.add(new Candidate(combo, mover));
        return pool;
    }

    private static List<Key> keys(List<Criterion> criteria) {
        List<Key> keys = new ArrayList<>();
        for (Criterion c : criteria) {
            keys.add(new Key(k -> k.value(c), c == Criterion.ROUTE ? ROUTE_TOLERANCE : 0));
        }
        return keys;
    }

    // 순위에 없는 조건: 거르지는 않고 동점을 가를 때만 씀
    private static List<Key> rest(List<Criterion> ranking) {
        List<Criterion> others = new ArrayList<>();
        for (Criterion c : Criterion.values()) {
            if (!ranking.contains(c)) others.add(c);
        }
        return keys(others);
    }

    // 기준을 앞에서부터 적용해 남긴 뒤, 남은 것 중 기준 순서대로 가장 좋은 것 하나
    private static Candidate pick(List<Candidate> pool, List<Key> keys, List<Key> rest) {
        List<Candidate> keep = pool;
        for (Key key : keys) {
            double best = Double.MAX_VALUE;
            for (Candidate k : keep) best = Math.min(best, key.value.applyAsDouble(k));
            List<Candidate> next = new ArrayList<>();
            for (Candidate k : keep) {
                if (key.value.applyAsDouble(k) <= best + key.tolerance) next.add(k);
            }
            keep = next;
        }
        List<Key> order = new ArrayList<>(keys);
        order.addAll(rest);
        Comparator<Candidate> byOrder = (a, b) -> {
            for (Key key : order) {
                int cmp = Double.compare(key.value.applyAsDouble(a), key.value.applyAsDouble(b));
                if (cmp != 0) return cmp;
            }
            return 0;
        };
        Candidate top = keep.get(0);
        for (Candidate k : keep) {
            if (byOrder.compare(k, top) < 0) top = k;
        }
        return top;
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
