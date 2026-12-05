package com.changhwan.campuswizard.model;

import java.io.Serializable;
import java.util.Locale;

// 수업 하나의 한 요일 시간. 시간은 자정부터 흐른 분 (09:00 = 540)
public class Course implements Serializable {
    public final String name;
    public final String room;
    public final Day day;
    public final int startMin;
    public final int endMin;

    public Course(String name, String room, Day day, int startMin, int endMin) {
        this.name = name;
        this.room = room;
        this.day = day;
        this.startMin = startMin;
        this.endMin = endMin;
    }

    // 자정부터 흐른 분 -> "09:00"
    public static String clock(int min) {
        return String.format(Locale.US, "%02d:%02d", min / 60, min % 60);
    }

    // 강의실 "7-615" -> 7호관, 읽을 수 없으면 -1
    public int building() {
        try {
            return Integer.parseInt(room.substring(0, room.indexOf('-')));
        } catch (RuntimeException e) {
            return -1;
        }
    }

    // 강의실 "7-615" -> 6층 (뒤 숫자 / 100), 읽을 수 없으면 1층
    public int floor() {
        try {
            return Math.max(1, Integer.parseInt(room.substring(room.indexOf('-') + 1)) / 100);
        } catch (RuntimeException e) {
            return 1;
        }
    }

    // 같은 요일에 시간이 겹치는지 (맞닿기만 하면 겹침 아님)
    public boolean overlaps(Course o) {
        return day == o.day && startMin < o.endMin && o.startMin < endMin;
    }
}
