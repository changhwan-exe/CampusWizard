package com.changhwan.campuswizard.model;

public enum Day {
    MON("월"), TUE("화"), WED("수"), THU("목"), FRI("금");

    public final String label;

    Day(String label) {
        this.label = label;
    }

    // 요일 글자("월")의 첫 글자로 찾기, 요일이 아니면 null
    public static Day fromLabel(char c) {
        for (Day d : values()) {
            if (d.label.charAt(0) == c) return d;
        }
        return null;
    }
}
