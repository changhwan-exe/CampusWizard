package com.changhwan.campuswizard;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;

// UWINS 개설강좌 표 붙여넣기 읽기 확인
public class CourseListTest {

    Campus campus = new Campus(new String[]{"5,0,0,0", "7,0,0,1", "8,0,0,0", "19,100,0,1"});

    static String slots(ArrayList<Section> list) {
        StringBuilder sb = new StringBuilder();
        for (Section s : list) sb.append(s.toLine()).append(';');
        return sb.toString();
    }

    @Test
    public void dayGroupsAndRooms() {
        // 탭으로 나뉜 줄, 요일 묶음마다 강의실 하나
        Importer.Result r = CourseListImporter.parse(
                "교선\tA01380\t기초확률\t01\t1\t학부\t3\t월4,수3,4\t홍길동\t7-613,19-506\t등급", campus, 10);
        assertEquals("기초확률,월,4,4,7-613,10;기초확률,수,3,4,19-506,10;", slots(r.sections));
    }

    @Test
    public void halfPeriodsAndOneRoom() {
        // 7A,7B,8A = 15:00~16:30 -> 7~8교시 / 강의실이 하나면 모든 요일에 같은 강의실
        Importer.Result r = CourseListImporter.parse(
                "전필    EN0113    자료구조및알고리즘    02    2    학부    3    화7A,7B,8A,금7A,7B,8A    홍길동    7-615    등급",
                campus, 0);
        assertEquals("자료구조및알고리즘,화,7,8,7-615,0;자료구조및알고리즘,금,7,8,7-615,0;", slots(r.sections));
    }

    @Test
    public void realPaste() throws Exception {
        String text = new String(Files.readAllBytes(Paths.get("src/main/res/raw/courses.txt")), StandardCharsets.UTF_8);
        Importer.Result r = CourseListImporter.parse(text, campus, 0);
        // 분반 24개 중 강의시간 없는 2개(기초프로그래밍II 07, 전공상담II) 빼고 22개, 과목 9개 (전공상담II 는 담을 칸이 없음)
        assertEquals(2, r.skipped.size());
        assertEquals(9, r.courses.size());
        ArrayList<Integer> bundles = new ArrayList<>();
        for (Section s : r.sections) if (!bundles.contains(s.bundle)) bundles.add(s.bundle);
        assertEquals(22, bundles.size());
    }
}
