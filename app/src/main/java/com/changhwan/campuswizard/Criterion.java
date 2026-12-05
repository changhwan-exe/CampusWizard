package com.changhwan.campuswizard;

// 우선순위로 고를 수 있는 조건 (카드 표시 순서)
public enum Criterion {
    ROUTE(R.string.c_route, R.string.c_route_desc),
    FEWER_DAYS(R.string.c_days, R.string.c_days_desc),
    AFTERNOON(R.string.c_afternoon, R.string.c_afternoon_desc);

    public final int nameRes, descRes;

    Criterion(int nameRes, int descRes) {
        this.nameRes = nameRes;
        this.descRes = descRes;
    }
}
