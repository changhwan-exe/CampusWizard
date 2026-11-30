package com.changhwan.campuswizard;

// 캠퍼스 건물 정보(좌표, 엘리베이터)와 강의실 사이 이동 시간 계산
// arrays.xml 의 buildings 사용: "호관,x(m),y(m),엘리베이터(1/0),[실제 걷는 거리(m)...]"
// 걷는 거리는 uou-campus.site 의 캠퍼스 길 데이터로 미리 계산한 값 (줄 순서대로 각 호관까지)
public class Campus {
    static final int WALK_PER_MIN = 60;          // 1분에 걷는 거리(m), 언덕길이라 느리게 잡음
    static final int BREAK_MIN = 10;             // 쉬는 시간(분)
    static final double STAIRS_PER_FLOOR = 0.5;  // 계단 한 층 오르내리기(분) = 30초
    static final double ELEVATOR_MIN = 1.5;      // 엘리베이터 기다렸다 타는 시간(분), 층수와 상관없이

    int[] bx = new int[1000];                    // 호관 번호별 x 좌표 (m)
    int[] by = new int[1000];                    // 호관 번호별 y 좌표 (m)
    boolean[] exists = new boolean[1000];        // 지도에 있는 호관인지
    boolean[] elevator = new boolean[1000];      // 엘리베이터가 있는지
    int[] numbers;                               // 지도에 있는 호관 번호 (arrays.xml 순서)
    int[] index = new int[1000];                 // 호관 번호 -> arrays.xml 줄 번호
    int[][] walk;                                // 길을 따라 걷는 거리(m), 없으면 직선거리 사용

    Campus(String[] lines) {
        numbers = new int[lines.length];
        for (int i = 0; i < lines.length; i++) {
            String[] p = lines[i].split(",");
            int no = Integer.parseInt(p[0]);
            numbers[i] = no;
            bx[no] = Integer.parseInt(p[1]);
            by[no] = Integer.parseInt(p[2]);
            elevator[no] = p[3].equals("1");
            exists[no] = true;
            index[no] = i;
            if (p.length > 4) {
                if (walk == null) walk = new int[lines.length][];
                walk[i] = new int[p.length - 4];
                for (int k = 4; k < p.length; k++) walk[i][k - 4] = Integer.parseInt(p[k]);
            }
        }
    }

    boolean has(int no) {
        return no >= 0 && no < exists.length && exists[no];
    }

    // 두 건물 사이 거리 (m): 걷는 거리 표가 있으면 그 값, 없으면 직선거리
    int distance(int b1, int b2) {
        if (walk != null) return walk[index[b1]][index[b2]];
        double dx = bx[b1] - bx[b2];
        double dy = by[b1] - by[b2];
        return (int) Math.round(Math.sqrt(dx * dx + dy * dy));
    }

    // 한 건물 안에서 층을 옮기는 시간(분)
    // 엘리베이터가 있으면 계단과 엘리베이터 중 빠른 쪽 (1~2개 층만 오르내리면 계단이 빠르고, 3개 층이면 같음)
    double floorMinutes(int building, int from, int to) {
        int floors = Math.abs(to - from);
        if (floors == 0) return 0;
        double stairs = floors * STAIRS_PER_FLOOR;
        return elevator[building] ? Math.min(stairs, ELEVATOR_MIN) : stairs;
    }

    // 강의실 a -> 강의실 b 이동 시간(분)
    // 다른 건물이면: a 층에서 1층까지 내려가기 + 걷기 + 1층에서 b 층까지 올라가기
    double moveMinutes(Section a, Section b) {
        if (a.building == b.building) return floorMinutes(a.building, a.floor, b.floor);
        return floorMinutes(a.building, a.floor, 1)
                + distance(a.building, b.building) / (double) WALK_PER_MIN
                + floorMinutes(b.building, 1, b.floor);
    }

    // 엘리베이터를 못 써서 계단으로 올라가야 하는 층 수 (1층 강의실이면 0)
    int stairFloors(Section s) {
        return elevator[s.building] ? 0 : s.floor - 1;
    }

    // a 수업이 끝나고 바로 b 수업인데(연강) 쉬는 시간 10분 안에 못 가면 true
    boolean tooFar(Section a, Section b) {
        boolean noGap = (b.start == a.end + 1);
        return noGap && moveMinutes(a, b) > BREAK_MIN;
    }

    // "7호관 · 엘리베이터 있음"
    String buildingText(int no) {
        return no + "호관 · 엘리베이터 " + (elevator[no] ? "있음" : "없음");
    }

    // b 강의실까지 층 이동을 어떻게 하는지: "6층까지 엘리베이터", "2층으로 계단", 층 이동 없으면 ""
    String climbText(Section a, Section b) {
        int from = (a.building == b.building) ? a.floor : 1;
        if (from == b.floor) return "";
        boolean lift = elevator[b.building]
                && ELEVATOR_MIN < Math.abs(b.floor - from) * STAIRS_PER_FLOOR;
        return b.floor + (b.floor > from ? "층까지 " : "층으로 ") + (lift ? "엘리베이터" : "계단");
    }

    // 걷기 시간 (올림)
    static int walkMinutes(int meters) {
        return (int) Math.ceil(meters / (double) WALK_PER_MIN);
    }
}
