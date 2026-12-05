package com.changhwan.campuswizard.model;

import com.changhwan.campuswizard.R;

// 우선순위로 고를 수 있는 조건 (카드 표시 순서). 카드에는 목적 문장, 요약·안내에는 짧은 이름을 씀
public enum Criterion {
    ROUTE("🚶", R.string.c_route, R.string.c_route_wish, R.string.c_route_desc),
    FEWER_DAYS("🏠", R.string.c_days, R.string.c_days_wish, R.string.c_days_desc),
    AFTERNOON("🌙", R.string.c_afternoon, R.string.c_afternoon_wish, R.string.c_afternoon_desc);

    public final String emoji;
    public final int nameRes, wishRes, descRes;

    Criterion(String emoji, int nameRes, int wishRes, int descRes) {
        this.emoji = emoji;
        this.nameRes = nameRes;
        this.wishRes = wishRes;
        this.descRes = descRes;
    }
}
