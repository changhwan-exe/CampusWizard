package com.changhwan.campuswizard;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

// 강의실 표기 해석 · 층 / 엘리베이터 이동 시간 확인
public class CampusTest {

    // 7호관: 엘리베이터 있음, 22호관: 없음, 둘 사이 300m
    Campus campus = new Campus(new String[]{"7,0,0,1", "22,300,0,0"});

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
    public void moveAndTooFar() {
        Section a = new Section("a", 0, 1, 1, 7, 611);   // 7호관 6층
        Section b = new Section("b", 0, 2, 2, 22, 611);  // 바로 다음 교시, 22호관 6층 (계단)
        // 엘베로 내려가기 1.5 + 걷기 300m 5분 + 계단 5층 2.5 = 9분 -> 10분 안에 갈 수 있음
        assertEquals(9.0, campus.moveMinutes(a, b), 1e-9);
        assertFalse(campus.tooFar(a, b));

        // 22호관 9층이면 계단 4분 -> 10.5분이라 빠듯함
        Section c = new Section("c", 0, 2, 2, 22, 911);
        assertTrue(campus.tooFar(a, c));
        assertEquals("9층까지 계단", campus.climbText(a, c));
        assertEquals("6층까지 엘리베이터", campus.climbText(b, new Section("d", 0, 3, 3, 7, 611)));
    }

    // 걷는 거리 표가 있으면 직선거리(300m) 대신 표의 값을 씀
    @Test
    public void walkTable() {
        Campus c = new Campus(new String[]{"7,0,0,1,0,420", "22,300,0,0,420,0"});
        assertEquals(420, c.distance(7, 22));
        assertEquals(0, c.distance(22, 22));
        assertEquals(300, campus.distance(7, 22));
    }
}
