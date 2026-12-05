package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

// 컴공 2학년 기준 비교용 테스트 시간표: 전공필수 2 + 전공선택 3 + 교양 1 을 담고 우선순위만 바꿨을 때 결과가 뚜렷이 갈리는 세트
public class RecommendationScenarioTest {
    private static final List<String> REQUIRED = Arrays.asList("EN0077", "EN0113");   // 인공지능기초및응용, 자료구조및알고리즘
    private static final List<String> OPTIONAL = Arrays.asList("G01058", "G03766", "G03827");   // 데이터통신, 모바일프로그래밍, 시스템프로그래밍

    private static Candidate top(String liberal, Criterion first) throws Exception {
        Campus campus = Campus.parse(Files.readString(Paths.get("src/main/res/raw/buildings.txt")));
        Map<String, List<Section>> by = new LinkedHashMap<>();
        for (Section s : CourseCatalog.parse(Files.readString(Paths.get("src/main/res/raw/courses.txt")))) {
            by.computeIfAbsent(s.code, k -> new ArrayList<>()).add(s);
        }
        List<List<Section>> groups = new ArrayList<>();
        for (String c : REQUIRED) groups.add(by.get(c));
        for (String c : OPTIONAL) groups.add(by.get(c));
        groups.add(by.get(liberal));
        return TimetableMaker.recommend(groups, campus, Arrays.asList(first)).get(0);
    }

    // 세 우선순위가 각자 자기 기준에서 가장 좋고, 나머지 둘과 최소 이만큼 차이남
    private static void check(String liberal, int dayGain, double moveGain, int morningGain) throws Exception {
        Candidate route = top(liberal, Criterion.ROUTE), days = top(liberal, Criterion.FEWER_DAYS), after = top(liberal, Criterion.AFTERNOON);
        assertTrue(Math.min(days.moveMin, after.moveMin) - route.moveMin >= moveGain);
        assertTrue(Math.min(route.days, after.days) - days.days >= dayGain);
        assertTrue(Math.min(route.morningMin, days.morningMin) - after.morningMin >= morningGain);
    }

    @Test
    public void 세트1_인공지능과인간의미래() throws Exception {
        check("A01361", 2, 9.0, 60);   // 동선 9.8분 / 공강 3일 / 오후 오전 360분
    }

    @Test
    public void 세트2_성의생물학() throws Exception {
        check("A00133", 2, 6.0, 60);   // 동선 7.9분 / 공강 3일 / 오후 오전 360분
    }

    @Test
    public void 공강우선은_AI트랙_분반까지_써서_3일로_줄임() throws Exception {
        Candidate days = top("A00133", Criterion.FEWER_DAYS);
        assertEquals(3, days.days);
        boolean usesOtherTrack = false;
        for (Section s : days.sections) usesOtherTrack |= s.tracks.contains("AI") && !s.tracks.contains("컴공");
        assertTrue(usesOtherTrack);   // 모바일 03(AI)·자료구조 03(AI): 트랙이 달라도 컴공이 신청 가능
    }
}
