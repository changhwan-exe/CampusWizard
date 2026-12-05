package com.changhwan.campuswizard;

// 수업 하나의 한 요일 시간. 시간은 자정부터 흐른 분 (09:00 = 540)
public class Course {
    public final String name;
    public final String professor;
    public final String room;
    public final Day day;
    public final int startMin;
    public final int endMin;

    public Course(String name, String professor, String room, Day day, int startMin, int endMin) {
        this.name = name;
        this.professor = professor;
        this.room = room;
        this.day = day;
        this.startMin = startMin;
        this.endMin = endMin;
    }
}
