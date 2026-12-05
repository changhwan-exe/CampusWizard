package com.changhwan.campuswizard.model;

import com.changhwan.campuswizard.R;

import static com.changhwan.campuswizard.model.Criterion.*;

// 두 조건을 함께 골랐을 때 서로 방해될 수 있는 경우의 안내 문구. 화면 안내용이고 계산에는 쓰지 않음
public class Tradeoff {
    private static final Tradeoff[] ALL = {
            new Tradeoff(ROUTE, FEWER_DAYS, R.string.t_route_days),
            new Tradeoff(FEWER_DAYS, AFTERNOON, R.string.t_days_afternoon),
    };

    public final Criterion a, b;
    public final int textRes;

    private Tradeoff(Criterion a, Criterion b, int textRes) {
        this.a = a;
        this.b = b;
        this.textRes = textRes;
    }

    // 순서 상관없이 찾고, 부딪힐 일이 없는 쌍(동선-오후)은 null
    public static Tradeoff find(Criterion x, Criterion y) {
        for (Tradeoff t : ALL) {
            if ((t.a == x && t.b == y) || (t.a == y && t.b == x)) return t;
        }
        return null;
    }
}
