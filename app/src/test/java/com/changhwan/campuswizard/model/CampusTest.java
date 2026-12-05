package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

// 강의실 표기 해석 · 층 / 엘리베이터 이동 시간 확인
public class CampusTest {

    // 7호관: 엘리베이터 있음, 22호관: 없음, 둘 사이 450m
    Campus campus = new Campus(new String[]{"7,0,0,1", "22,450,0,0"});

    @Test
    public void parseRoom() {
        assertArrayEquals(new int[]{7, 211}, Section.parseRoom("7-211"));
        assertArrayEquals(new int[]{7, 211}, Section.parseRoom(" 7 - 211 "));
        assertArrayEquals(new int[]{7, 211}, Section.parseRoom("7호관 211호"));
        assertArrayEquals(new int[]{36, 1012}, Section.parseRoom("36-1012"));
        assertNull(Section.parseRoom("7211"));
        assertNull(Section.parseRoom("7-21"));
        assertNull(Section.parseRoom(""));
    }

    @Test
    public void floorFromRoom() {
        assertEquals(2, Section.floorOf(211));
        assertEquals(10, Section.floorOf(1012));
        assertEquals(1, Section.floorOf(101));
        assertEquals("7-211", new Section("a", 0, 1, 2, 7, 211).roomText());
        Section s = Section.fromLine("모바일,수,5,7,7-211");
        assertEquals(7, s.building);
        assertEquals(2, s.floor);
        assertEquals("모바일,수,5,7,7-211,-1", s.toLine());   // 끝 = 분반 번호 (아직 없음)
    }

    @Test
    public void elevatorVsStairs() {
        // 엘리베이터 있는 7호관: 1→6층은 엘리베이터(1.5분)가 계단(2.5분)보다 빠름
        assertEquals(1.5, campus.floorMinutes(7, 1, 6), 1e-9);
        // 1→2층은 계단(0.5분)이 더 빠름
        assertEquals(0.5, campus.floorMinutes(7, 1, 2), 1e-9);
        // 엘리베이터 없는 22호관: 1→6층 계단 2.5분
        assertEquals(2.5, campus.floorMinutes(22, 1, 6), 1e-9);

        assertEquals(0, campus.stairFloors(new Section("a", 0, 1, 1, 7, 611)));
        assertEquals(5, campus.stairFloors(new Section("a", 0, 1, 1, 22, 611)));
    }

    @Test
    public void moveMinutes() {
        Section a = new Section("a", 0, 1, 1, 7, 611);   // 7호관 6층
        Section b = new Section("b", 0, 2, 2, 22, 611);  // 바로 다음 교시, 22호관 6층 (계단)
        // 엘베로 내려가기 1.5 + 걷기 450m(초당 1.3m) 약 5.8분 + 계단 5층 2.5 = 약 9.8분
        assertEquals(1.5 + 450 / 1.3 / 60 + 2.5, campus.moveMinutes(a, b), 1e-9);

        // 22호관 9층이면 계단 8층 4분
        Section c = new Section("c", 0, 2, 2, 22, 911);
        assertEquals(1.5 + 450 / 1.3 / 60 + 4.0, campus.moveMinutes(a, c), 1e-9);
        assertEquals("9층까지 계단", campus.climbText(a, c));
        assertEquals("6층까지 엘리베이터", campus.climbText(b, new Section("d", 0, 3, 3, 7, 611)));
    }

    // 걷는 거리 표가 있으면 직선거리(450m) 대신 표의 값을 씀. 한 칸 = "미터/초"
    @Test
    public void walkTable() {
        Campus c = new Campus(new String[]{"7,0,0,1,0/0,420/400", "22,450,0,0,420/400,0/0"});
        assertEquals(420, c.distance(7, 22));
        assertEquals(0, c.distance(22, 22));
        assertEquals(400 / 60.0, c.walkMinutes(7, 22), 1e-9);   // 계단이 있는 길이라 420m / 1.3 보다 오래 걸림
        assertEquals(450, campus.distance(7, 22));
        assertEquals(450 / 1.3 / 60, campus.walkMinutes(7, 22), 1e-9);
    }

    // 초가 없는 옛 형식("420")은 걷는 속도로 계산
    @Test
    public void walkTableWithoutSeconds() {
        Campus c = new Campus(new String[]{"7,0,0,1,0,420", "22,450,0,0,420,0"});
        assertEquals(420, c.distance(7, 22));
        assertEquals(420 / 1.3 / 60, c.walkMinutes(7, 22), 0.01);
    }
}
