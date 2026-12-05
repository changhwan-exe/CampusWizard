package com.changhwan.campuswizard.model;

// (다음 커밋에서 조합 생성과 거르기를 채움)
public class TimetableMaker {
    // 두 수업 사이 이동 시간(분)
    public interface Mover {
        double minutes(Course a, Course b);
    }
}
