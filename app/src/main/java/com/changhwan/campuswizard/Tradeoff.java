package com.changhwan.campuswizard;

import static com.changhwan.campuswizard.Criterion.*;

// 두 조건을 함께 골랐을 때의 관계. 화면 안내용이고 계산에는 쓰지 않음
public class Tradeoff {
    public enum Kind {
        SYNERGY(R.string.kind_synergy), MILD(R.string.kind_mild), CONFLICT(R.string.kind_conflict);

        public final int labelRes;

        Kind(int labelRes) {
            this.labelRes = labelRes;
        }
    }

    private static final Tradeoff[] ALL = {
            new Tradeoff(ROUTE, FEWER_DAYS, Kind.MILD, R.string.t_route_days),
            new Tradeoff(ROUTE, LUNCH, Kind.SYNERGY, R.string.t_route_lunch),
            new Tradeoff(ROUTE, COMPACT, Kind.MILD, R.string.t_route_compact),
            new Tradeoff(FEWER_DAYS, AFTERNOON, Kind.MILD, R.string.t_days_afternoon),
            new Tradeoff(FEWER_DAYS, LUNCH, Kind.CONFLICT, R.string.t_days_lunch),
            new Tradeoff(FEWER_DAYS, COMPACT, Kind.SYNERGY, R.string.t_days_compact),
            new Tradeoff(AFTERNOON, LUNCH, Kind.SYNERGY, R.string.t_afternoon_lunch),
            new Tradeoff(AFTERNOON, COMPACT, Kind.SYNERGY, R.string.t_afternoon_compact),
            new Tradeoff(LUNCH, COMPACT, Kind.CONFLICT, R.string.t_lunch_compact),
    };

    public final Criterion a, b;
    public final Kind kind;
    public final int textRes;

    private Tradeoff(Criterion a, Criterion b, Kind kind, int textRes) {
        this.a = a;
        this.b = b;
        this.kind = kind;
        this.textRes = textRes;
    }

    // 순서 상관없이 찾고, 관계가 없는 쌍(동선-오후)은 null
    public static Tradeoff find(Criterion x, Criterion y) {
        for (Tradeoff t : ALL) {
            if ((t.a == x && t.b == y) || (t.a == y && t.b == x)) return t;
        }
        return null;
    }
}
