package com.changhwan.campuswizard.model;

import org.junit.Test;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CourseCatalogTest {
    private static String line(String time, String rooms) {
        return String.join("\t", "전선", "G03766", "모바일프로그래밍", "02", "2", "학부", "3", time, "교수F", rooms, "등급");
    }

    @Test
    public void 요일마다_블록하나_강의실_짝짓기() {
        Section s = CourseCatalog.parse(line("월3,수1,2", "19-509,18-100")).get(0);
        assertEquals("월 11:00~12:00, 수 09:00~11:00", s.summary());
        assertEquals("전선", s.category);
        assertEquals("교수F", s.professor);
        assertEquals("19-509", s.meetings.get(0).room);
        assertEquals("18-100", s.meetings.get(1).room);
    }

    @Test
    public void 반교시_AB는_이어서_블록하나() {
        Section s = CourseCatalog.parse(line("화7A,7B,8A,금7A,7B,8A", "7-615,7-615")).get(0);
        assertEquals("화 15:00~16:30, 금 15:00~16:30", s.summary());
    }

    @Test
    public void 강의실이_모자라면_마지막_것() {
        Section s = CourseCatalog.parse(line("월4,5,6", "7-611")).get(0);
        assertEquals("월 12:00~15:00", s.summary());
        assertEquals("7-611", s.meetings.get(0).room);
    }

    @Test
    public void 읽을수_없는_줄은_건너뜀() {
        String text = line("", "7-611") + "\n" + line("토1,2", "7-611") + "\n짧은 줄\n" + line("월1", "7-611");
        assertEquals(1, CourseCatalog.parse(text).size());
    }

    @Test
    public void 개설강좌_파일_전체() throws Exception {
        List<Section> all = CourseCatalog.parse(Files.readString(Paths.get("src/main/res/raw/courses.txt")));
        Set<String> codes = new HashSet<>();
        for (Section s : all) codes.add(s.code);
        Set<String> aiCategories = new HashSet<>();   // 같은 과목도 분반마다 이수구분이 다름
        for (Section s : all) if (s.code.equals("EN0077")) aiCategories.add(s.category);
        assertEquals(new HashSet<>(List.of("전필", "전선")), aiCategories);
        for (Section s : all) assertTrue(s.name, s.credits >= 1 && s.credits <= 3);
        assertEquals(144, all.size());   // 시간이 비어 있는 교양 1줄은 건너뜀
        assertEquals(85, codes.size());
    }
}
