package com.changhwan.campuswizard.model;

import android.content.Context;
import com.changhwan.campuswizard.R;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 건물 표(res/raw/buildings.txt)로 강의실 사이 이동 시간을 계산
// 줄: "호관,x,y,엘리베이터(1/0),각 호관까지 걷는 '미터/초' ..." (셀 순서는 줄 순서와 같음)
// 걷는 거리·시간은 tools/gen_buildings.js 가 캠퍼스 길 데이터로 미리 계산해 둠 (지도 데이터 © OpenStreetMap 기여자, ODbL)
public class Campus implements TimetableMaker.Mover {
    public static final double STAIRS_PER_FLOOR = 0.5;   // 계단 한 층(분)
    public static final double ELEVATOR_MIN = 1.5;       // 엘리베이터 기다리고 타는 시간(분)
    private static final int FIRST_CELL = 4;

    private final Map<Integer, Integer> row = new HashMap<>();   // 호관 -> 줄 번호
    private boolean[] elevator;
    private int[][] walkSec;                                      // [줄][줄] 걷는 시간(초)
    private int[][] walkM;                                        // [줄][줄] 걷는 거리(m)
    private int[] bx, by;                                         // 건물 위치(m)
    private final List<Integer> numbers = new ArrayList<>();     // 표에 있는 호관 번호

    public static Campus load(Context context) {
        try (InputStream in = context.getResources().openRawResource(R.raw.buildings)) {
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static Campus parse(String text) {
        String[] lines = text.trim().split("\r?\n");
        Campus c = new Campus();
        c.elevator = new boolean[lines.length];
        c.walkSec = new int[lines.length][lines.length];
        c.walkM = new int[lines.length][lines.length];
        c.bx = new int[lines.length];
        c.by = new int[lines.length];
        for (int i = 0; i < lines.length; i++) {
            String[] p = lines[i].trim().split(",");
            c.row.put(Integer.parseInt(p[0]), i);
            c.numbers.add(Integer.parseInt(p[0]));
            c.bx[i] = Integer.parseInt(p[1]);
            c.by[i] = Integer.parseInt(p[2]);
            c.elevator[i] = p[3].equals("1");
            for (int k = 0; k < lines.length; k++) {
                String[] cell = p[FIRST_CELL + k].split("/");   // "걷는 거리(m)/걷는 시간(초)"
                c.walkM[i][k] = Integer.parseInt(cell[0]);
                c.walkSec[i][k] = Integer.parseInt(cell[1]);
            }
        }
        return c;
    }

    public List<Integer> buildings() {
        return numbers;
    }

    public int x(int building) {
        return bx[row.get(building)];
    }

    public int y(int building) {
        return by[row.get(building)];
    }

    // 두 건물 사이 걷는 거리(m)
    public int meters(int a, int b) {
        return walkM[row.get(a)][row.get(b)];
    }

    public boolean has(int building) {
        return row.containsKey(building);
    }

    // 강의실 a -> b 이동 시간(분). 다른 건물이면 a 층에서 1층 + 걷기 + 1층에서 b 층
    // shortcut: 표에 없는 건물이 끼면 이동 0으로 봄, 새 건물이 생기면 buildings.txt 를 다시 만들 것
    @Override
    public double minutes(Course a, Course b) {
        if (!has(a.building()) || !has(b.building())) return 0;
        if (a.building() == b.building()) return floorMinutes(a.building(), a.floor(), b.floor());
        return floorMinutes(a.building(), a.floor(), 1)
                + walkSec[row.get(a.building())][row.get(b.building())] / 60.0
                + floorMinutes(b.building(), 1, b.floor());
    }

    // 층 이동 시간(분): 엘리베이터가 있으면 계단과 비교해 빠른 쪽
    private double floorMinutes(int building, int from, int to) {
        double stairs = Math.abs(to - from) * STAIRS_PER_FLOOR;
        return elevator[row.get(building)] ? Math.min(stairs, ELEVATOR_MIN) : stairs;
    }
}
