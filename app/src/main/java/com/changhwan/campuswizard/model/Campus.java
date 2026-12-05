package com.changhwan.campuswizard.model;

// 건물 정보와 강의실 사이 이동 시간
// arrays.xml buildings: "호관,x,y,엘리베이터(1/0),[미터/초 ...]"
// 건물 사이 걷는 거리(m)와 시간(초)은 uou-campus.site 의 최소시간 계산식으로 tools/gen_buildings.js 가 미리 계산
public class Campus {
    public static final double WALK_MPS = 1.3;          // 걷는 속도(m/초), uou-campus.site 와 같음. 표가 없을 때만 씀
    public static final double STAIRS_PER_FLOOR = 0.5;  // 계단 한 층(분)
    public static final double ELEVATOR_MIN = 1.5;      // 엘리베이터 기다리고 타는 시간(분)

    public int[] bx = new int[1000];                    // 호관 번호별 x 좌표 (m)
    public int[] by = new int[1000];                    // 호관 번호별 y 좌표 (m)
    public boolean[] exists = new boolean[1000];        // 지도에 있는 호관인지
    public boolean[] elevator = new boolean[1000];      // 엘리베이터가 있는지
    public int[] numbers;                               // 지도에 있는 호관 번호 (arrays.xml 순서)
    public int[] index = new int[1000];                 // 호관 번호 -> arrays.xml 줄 번호
    public int[][] walk;                                // 길을 따라 걷는 거리(m), 없으면 직선거리 사용
    public int[][] walkSec;                             // 길을 따라 걷는 시간(초), 계단은 더 오래 걸림

    public Campus(String[] lines) {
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
                if (walk == null) {
                    walk = new int[lines.length][];
                    walkSec = new int[lines.length][];
                }
                walk[i] = new int[p.length - 4];
                walkSec[i] = new int[p.length - 4];
                for (int k = 4; k < p.length; k++) {
                    String[] cell = p[k].split("/");   // "미터/초", 초가 없으면 걷는 속도로 계산
                    int m = Integer.parseInt(cell[0]);
                    walk[i][k - 4] = m;
                    walkSec[i][k - 4] = cell.length > 1 ? Integer.parseInt(cell[1]) : (int) Math.round(m / WALK_MPS);
                }
            }
        }
    }

    public boolean has(int no) {
        return no >= 0 && no < exists.length && exists[no];
    }

    // 두 건물 사이 거리 (m): 걷는 거리 표가 있으면 그 값, 없으면 직선거리
    public int distance(int b1, int b2) {
        if (walk != null) return walk[index[b1]][index[b2]];
        double dx = bx[b1] - bx[b2];
        double dy = by[b1] - by[b2];
        return (int) Math.round(Math.sqrt(dx * dx + dy * dy));
    }

    // 두 건물 사이 걷는 시간(분)
    public double walkMinutes(int b1, int b2) {
        if (walkSec != null) return walkSec[index[b1]][index[b2]] / 60.0;
        return distance(b1, b2) / WALK_MPS / 60;
    }

    // 층 이동 시간(분): 엘리베이터가 있으면 계단과 비교해 빠른 쪽
    public double floorMinutes(int building, int from, int to) {
        int floors = Math.abs(to - from);
        if (floors == 0) return 0;
        double stairs = floors * STAIRS_PER_FLOOR;
        return elevator[building] ? Math.min(stairs, ELEVATOR_MIN) : stairs;
    }

    // 강의실 a -> 강의실 b 이동 시간(분)
    // 다른 건물이면: a 층에서 1층까지 내려가기 + 걷기 + 1층에서 b 층까지 올라가기
    public double moveMinutes(Section a, Section b) {
        if (a.building == b.building) return floorMinutes(a.building, a.floor, b.floor);
        return floorMinutes(a.building, a.floor, 1)
                + walkMinutes(a.building, b.building)
                + floorMinutes(b.building, 1, b.floor);
    }

    // 엘리베이터를 못 써서 계단으로 올라가야 하는 층 수 (1층 강의실이면 0)
    public int stairFloors(Section s) {
        return elevator[s.building] ? 0 : s.floor - 1;
    }

    // "7호관 · 엘리베이터 있음"
    public String buildingText(int no) {
        return no + "호관 · 엘리베이터 " + (elevator[no] ? "있음" : "없음");
    }

    // "6층까지 엘리베이터", "2층으로 계단", 없으면 ""
    public String climbText(Section a, Section b) {
        int from = (a.building == b.building) ? a.floor : 1;
        if (from == b.floor) return "";
        boolean lift = elevator[b.building]
                && ELEVATOR_MIN < Math.abs(b.floor - from) * STAIRS_PER_FLOOR;
        return b.floor + (b.floor > from ? "층까지 " : "층으로 ") + (lift ? "엘리베이터" : "계단");
    }
}
