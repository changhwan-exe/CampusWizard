package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

// 지도 데이터 읽기와 실제 길 따라가는 경로 확인
public class CampusMapTest {

    // 7호관(0,0) -> 19호관(100,0): 바로 가는 길은 꺾여서 길고(가운데 50,80), 노드 2를 거치면 짧음
    // 노드 2 -> 19호관 길은 거꾸로(19호관 -> 노드 2) 적혀 있어도 방향을 맞춰야 함
    static final String MAP = "N 0 0 7\nN 100 0 19\nN 50 10\n"
            + "E 0 1 50,80\nE 0 2\nE 1 2 75,5\nB 0,0 10,0 10,10\n";

    @Test
    public void shortestRouteAlongPaths() {
        CampusMap map = new CampusMap(MAP);
        assertEquals(1, map.outlines.size());
        assertArrayEquals(new float[]{0, 0, 50, 10, 75, 5, 100, 0}, map.route(7, 19), 0.01f);
        assertArrayEquals(new float[]{100, 0, 75, 5, 50, 10, 0, 0}, map.route(19, 7), 0.01f);
        assertNull(map.route(7, 22));   // 지도에 없는 호관
    }

    // 배경 그림용 줄: R 주변 길, G 종류 + 녹지·운동장, X 보여줄 범위
    @Test
    public void backgroundLines() {
        CampusMap map = new CampusMap(MAP + "R 0,0 10,10 20,5"+"\n" + "G p 0,0 5,0 5,5"+"\n" + "X -10 -20 300 200"+"\n");
        assertEquals(1, map.roads.size());
        assertArrayEquals(new float[]{0, 0, 10, 10, 20, 5}, map.roads.get(0), 0.01f);
        assertEquals(1, map.greens.size());
        assertEquals('p', (char) map.greenKinds.get(0));
        assertArrayEquals(new int[]{-10, -20, 300, 200}, map.bounds);
        assertNull(new CampusMap(MAP).bounds);   // X 줄이 없으면 null
    }

    @Test
    public void realMapConnectsAllBuildings() throws Exception {
        CampusMap map = new CampusMap(new String(Files.readAllBytes(
                Paths.get("src/main/res/raw/campus_map.txt")), StandardCharsets.UTF_8));
        int[] nos = {1, 7, 19, 22, 26, 36, 41, 46};
        for (int a : nos) for (int b : nos) {
            float[] r = map.route(a, b);
            if (r == null) throw new AssertionError(a + " -> " + b + " 길 없음");
        }
    }
}
