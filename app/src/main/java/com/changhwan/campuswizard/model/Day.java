package com.changhwan.campuswizard.model;

import java.time.DayOfWeek;
import java.time.LocalDate;

public enum Day {
    MON("월"), TUE("화"), WED("수"), THU("목"), FRI("금");

    public final String label;

    Day(String label) {
        this.label = label;
    }

    // 평일이면 그 요일, 토·일이면 null
    public static Day of(DayOfWeek d) {
        return d.getValue() <= values().length ? values()[d.getValue() - 1] : null;
    }

    public static Day today() {
        return of(LocalDate.now().getDayOfWeek());
    }

    // 요일 글자("월")의 첫 글자로 찾기, 요일이 아니면 null
    public static Day fromLabel(char c) {
        for (Day d : values()) {
            if (d.label.charAt(0) == c) return d;
        }
        return null;
    }
}
