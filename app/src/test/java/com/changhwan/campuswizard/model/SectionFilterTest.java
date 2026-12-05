package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class SectionFilterTest {
    // 열: 이수구분 과목번호 과목명 분반 학년 과정 학점 시간 교수 강의실 성적평가 트랙 교양영역 비고
    private static final String TEXT =
            "전선\tG02592\t컴퓨터 구조\t01\t2\t학부\t3\t월5,6,목6\t교수I\t7-615,7-615\t등급\t컴공\n"
                    + "전선\tG03766\t모바일프로그래밍\t03\t2\t학부\t3\t수3,목1,2\t교수F\t19-509,18-100\t등급\tAI\n"
                    + "전필\tEN0040\tICT융합개론\t01\t1\t학부\t3\t월8,9\t교수V\t19-502\tS/U\t컴공,AI,산업ICT,데이터수학\n"
                    + "교선\tA01380\t기초확률\t01\t1\t학부\t3\t월4,수3,4\t김유라\t7-613\t등급\t\t학부\n"
                    + "교선\tA00075\t철학의이해\t01\t0\t학부\t2\t화3,4\t김영희\t10-102\t등급\t\t균형·인본\t원격수업\n";

    private final List<Section> all = CourseCatalog.parse(TEXT);
    private final Section com = all.get(0), mobile = all.get(1), ict = all.get(2), prob = all.get(3), phil = all.get(4);

    private static Set<String> names(SectionFilter f, List<Section> sections) {
        Set<String> r = new HashSet<>();
        for (Section s : sections) if (f.matches(s)) r.add(s.name);
        return r;
    }

    @Test
    public void 열을_읽음() {
        assertEquals(5, all.size());
        assertEquals(2, com.grade);
        assertEquals(Set.of("컴공"), com.tracks);
        assertEquals(Set.of("컴공", "AI", "산업ICT", "데이터수학"), ict.tracks);
        assertTrue(prob.tracks.isEmpty());
        assertEquals("학부", prob.area);
        assertEquals("균형·인본", phil.area);
        assertEquals("원격수업", phil.note);
        assertEquals("", com.area);
    }

    @Test
    public void 아무것도_안_고르면_모두_통과() {
        SectionFilter f = new SectionFilter();
        assertEquals(5, names(f, all).size());
        assertTrue(f.actives().isEmpty());
    }

    @Test
    public void 학년은_복수_선택에_정확히_일치하고_0은_통과() {
        SectionFilter f = new SectionFilter();
        f.set(SectionFilter.GRADE, "2", true);
        assertEquals(Set.of("컴퓨터 구조", "모바일프로그래밍", "철학의이해"), names(f, all));   // 철학은 학년 0 → 통과
        f.set(SectionFilter.GRADE, "1", true);
        assertEquals(5, names(f, all).size());   // 1·2학년 둘 다 켬 → 전부
        f.set(SectionFilter.GRADE, "2", false);
        assertEquals(Set.of("ICT융합개론", "기초확률", "철학의이해"), names(f, all));
    }

    @Test
    public void 트랙은_전공에만_적용되고_교양은_통과() {
        SectionFilter f = new SectionFilter();
        f.set(SectionFilter.CATEGORY, "전공", true);
        f.set(SectionFilter.CATEGORY, "교양", true);   // 둘 다 켬 → 전체 이수구분
        f.set(SectionFilter.TRACK, "컴공", true);
        assertEquals(Set.of("컴퓨터 구조", "ICT융합개론", "기초확률", "철학의이해"), names(f, all));
        f.set(SectionFilter.TRACK, "AI", true);   // 같은 그룹은 OR
        assertEquals(5, names(f, all).size());
    }

    @Test
    public void 트랙은_과목_단위라_다른_트랙_분반도_같이_통과() {
        // 같은 과목코드: 01=컴공, 03=AI. 다른 과목은 AI만
        List<Section> course = CourseCatalog.parse(
                "전선\tEN0113\t자료구조\t01\t2\t학부\t3\t화1,2\t교수B\t7-615\t등급\t컴공\n"
                        + "전선\tEN0113\t자료구조\t03\t2\t학부\t3\t수1,2\t교수C\t7-615\t등급\tAI\n");
        List<Section> aiOnly = CourseCatalog.parse("전선\tEN0112\tAI데이터베이스\t01\t2\t학부\t3\t목1,2\t교수D\t7-615\t등급\tAI\n");
        SectionFilter f = new SectionFilter();
        f.set(SectionFilter.CATEGORY, "전공", true);
        f.set(SectionFilter.TRACK, "컴공", true);
        assertTrue(f.matches(course.get(0), course));
        assertTrue(f.matches(course.get(1), course));      // AI 분반도 과목이 컴공이라 통과
        assertFalse(f.matches(aiOnly.get(0), aiOnly));     // 컴공 분반이 없는 과목은 탈락
        assertFalse(f.matches(course.get(1)));             // 과목 정보 없이 분반만 보면 AI 분반은 탈락(단일 호출)
        f.set(SectionFilter.DAY, "화", true);              // 요일은 분반 단위: 트랙을 통과해도 요일 안 맞는 분반은 제외
        assertTrue(f.matches(course.get(0), course));
        assertFalse(f.matches(course.get(1), course));
    }

    @Test
    public void 컴공_2학년은_모바일의_AI분반과_3학년분반도_보지만_AI전용_과목은_못_봄() {
        List<Section> mobile3 = CourseCatalog.parse(
                "전선\tG03766\t모바일\t01\t3\t학부\t3\t월1,2,목3\t교수F\t19-509\t등급\n"
                        + "전선\tG03766\t모바일\t02\t2\t학부\t3\t월3,수1,2\t교수F\t19-509\t등급\t컴공\n"
                        + "전선\tG03766\t모바일\t03\t2\t학부\t3\t수3,목1,2\t교수F\t19-509\t등급\tAI\n");
        List<Section> signal = CourseCatalog.parse("전선\tEN0066\tAI신호처리\t01\t2\t학부\t3\t금1,2\t교수S\t19-509\t등급\tAI\n");
        List<Section> noTrack = CourseCatalog.parse("전선\tX0001\t트랙없는과목\t01\t2\t학부\t3\t화5\t교수N\t19-509\t등급\n");
        List<Section> leak = CourseCatalog.parse(
                "전선\tL0001\t빈트랙섞인과목\t01\t2\t학부\t3\t월5\t교수L\t19-509\t등급\n"
                        + "전선\tL0001\t빈트랙섞인과목\t02\t2\t학부\t3\t화5\t교수L\t19-509\t등급\tAI\n");
        SectionFilter f = SectionFilter.defaults();   // 전공 · 2학년 · 컴공
        for (Section s : mobile3) assertTrue(s.number, f.matches(s, mobile3));   // 01(3학년·트랙 빈 칸) 02(컴공) 03(AI) 모두 보임
        assertFalse(f.matches(signal.get(0), signal));         // AI 분반만 있는 과목은 컴공에서 안 보임
        assertTrue(f.matches(noTrack.get(0), noTrack));        // 트랙 정보가 아예 없으면 거르지 않음
        assertFalse(f.matches(leak.get(0), leak));             // 빈 트랙 분반이 있어도 AI 과목이 컴공에 새지 않음
        f.set(SectionFilter.TRACK, "컴공", false);
        f.set(SectionFilter.TRACK, "AI", true);                // AI로 바꾸면 신호처리도 보임
        assertTrue(f.matches(signal.get(0), signal));
        f.clear();
        f.set(SectionFilter.CATEGORY, "전공", true);
        f.set(SectionFilter.TRACK, "컴공", true);
        f.set(SectionFilter.DAY, "수", true);                  // 요일은 분반 단위: 수요일 있는 분반만
        assertTrue(f.matches(mobile3.get(1), mobile3));
        assertTrue(f.matches(mobile3.get(2), mobile3));
        assertFalse(f.matches(mobile3.get(0), mobile3));
    }

    @Test
    public void 그룹끼리는_AND() {
        SectionFilter f = SectionFilter.defaults();   // 전공 · 2학년 · 컴공
        assertEquals(Set.of("컴퓨터 구조"), names(f, all));
        f.set(SectionFilter.CATEGORY, "교양", true);
        f.set(SectionFilter.AREA, "균형·인본", true);   // 영역을 고르면 그 영역 교양만(전공은 영역 칸이 비어 탈락)
        assertEquals(Set.of("철학의이해"), names(f, all));
    }

    @Test
    public void 요일과_학점과_이수구분() {
        SectionFilter f = new SectionFilter();
        f.set(SectionFilter.DAY, "화", true);
        assertEquals(Set.of("철학의이해"), names(f, all));
        f.clear();
        f.set(SectionFilter.CREDITS, "2", true);
        assertEquals(Set.of("철학의이해"), names(f, all));
        f.clear();
        f.set(SectionFilter.CATEGORY, "교양", true);
        assertEquals(Set.of("기초확률", "철학의이해"), names(f, all));
        f.set(SectionFilter.CATEGORY, "교양", false);
        f.set(SectionFilter.CATEGORY, "전공", true);
        assertEquals(Set.of("컴퓨터 구조", "모바일프로그래밍", "ICT융합개론"), names(f, all));
    }

    @Test
    public void 켜진_조건은_그룹_표_순서로() {
        SectionFilter f = new SectionFilter();
        f.set(SectionFilter.CATEGORY, "전공", true);
        f.set(SectionFilter.TRACK, "컴공", true);
        f.set(SectionFilter.GRADE, "2", true);
        List<SectionFilter.Active> a = f.actives();
        assertEquals(SectionFilter.CATEGORY, a.get(0).groupId);
        assertEquals(SectionFilter.GRADE, a.get(1).groupId);
        assertEquals(SectionFilter.TRACK, a.get(2).groupId);
        f.set(SectionFilter.GRADE, "2", false);
        assertEquals(2, f.actives().size());
    }

    @Test
    public void 교양을_끄면_영역_선택이_지워지고_전공을_끄면_트랙이_지워짐() {
        SectionFilter f = new SectionFilter();
        f.set(SectionFilter.CATEGORY, "교양", true);
        f.set(SectionFilter.AREA, "학부", true);
        assertEquals(2, f.actives().size());
        f.set(SectionFilter.CATEGORY, "교양", false);
        assertFalse(f.has(SectionFilter.AREA, "학부"));   // 숨겨진 그룹의 값은 삭제
        assertTrue(f.actives().isEmpty());
        assertEquals(5, names(f, all).size());            // 몰래 적용되는 조건 없음
        f.set(SectionFilter.CATEGORY, "전공", true);
        f.set(SectionFilter.TRACK, "AI", true);
        f.set(SectionFilter.CATEGORY, "전공", false);
        assertFalse(f.has(SectionFilter.TRACK, "AI"));
    }

    @Test
    public void 트랙과_영역은_해당_이수구분을_골라야_보임() {
        SectionFilter f = new SectionFilter();
        for (SectionFilter.Group g : SectionFilter.GROUPS) {
            boolean dependent = g.id.equals(SectionFilter.TRACK) || g.id.equals(SectionFilter.AREA);
            assertEquals(g.id, !dependent, f.isVisible(g));
        }
        f.set(SectionFilter.CATEGORY, "전공", true);
        for (SectionFilter.Group g : SectionFilter.GROUPS) {
            if (g.id.equals(SectionFilter.TRACK)) assertTrue(f.isVisible(g));
            if (g.id.equals(SectionFilter.AREA)) assertFalse(f.isVisible(g));
        }
    }

    @Test
    public void 모든_그룹은_고를_값을_가짐() {
        for (SectionFilter.Group g : SectionFilter.GROUPS) assertFalse(g.id, g.options.isEmpty());
    }

    @Test
    public void 검색은_과목명_번호_교수를_공백과_대소문자_없이() {
        assertTrue(com.matchesQuery("컴퓨터구조"));   // 이름 속 공백 무시
        assertTrue(com.matchesQuery(" g02592 "));
        assertTrue(com.matchesQuery("교수i"));
        assertTrue(com.matchesQuery(""));
        assertFalse(com.matchesQuery("모바일"));
    }

    @Test
    public void 요일_요약과_강의실() {
        assertEquals("월·목", com.days());
        assertEquals("월 13:00~15:00, 목 14:00~15:00 · 7-615", com.summaryWithRoom());   // 강의실이 같으면 끝에 한 번
        assertTrue(mobile.summaryWithRoom().contains("수 11:00~12:00 · 19-509"));         // 다르면 시간마다
        assertTrue(mobile.summaryWithRoom().contains("목 09:00~11:00 · 18-100"));
    }
}
