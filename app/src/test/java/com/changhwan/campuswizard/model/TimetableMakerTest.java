package com.changhwan.campuswizard.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class TimetableMakerTest {
    private static final TimetableMaker.Mover NO_MOVE = (a, b) -> 0;

    // 분반 하나: 요일과 시각(시) 하나만 가짐
    private static Section sec(String code, String no, Day day, int from, int to, String room) {
        Course c = new Course(code, room, day, from * 60, to * 60);
        return new Section(code, code, no, "전선", 3, "교수", Collections.singletonList(c));
    }

    private static List<List<Section>> groups(List<Section>... g) {
        return new ArrayList<>(Arrays.asList(g));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void clashingSectionsAreNeverCombined() {
        List<Candidate> r = TimetableMaker.recommend(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 9, 11, "7-101"), sec("B", "02", Day.TUE, 9, 10, "7-101"))),
                NO_MOVE, Arrays.asList(Criterion.FEWER_DAYS));
        assertEquals(1, r.size());
        assertEquals("02", r.get(0).sections.get(1).number);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void noCombinationGivesEmptyList() {
        List<Candidate> r = TimetableMaker.recommend(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 9, 10, "7-101"))),
                NO_MOVE, Arrays.asList(Criterion.ROUTE));
        assertTrue(r.isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    public void fewerDaysPicksTheCombinationWithFewestDays() {
        List<Candidate> r = TimetableMaker.recommend(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101"), sec("A", "02", Day.TUE, 9, 10, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 11, 12, "7-101"), sec("B", "02", Day.WED, 11, 12, "7-101"))),
                NO_MOVE, Arrays.asList(Criterion.FEWER_DAYS));
        assertEquals(1, r.get(0).days);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void afternoonPicksTheCombinationWithLeastMorning() {
        List<Candidate> r = TimetableMaker.recommend(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101"), sec("A", "02", Day.MON, 14, 15, "7-101"))),
                NO_MOVE, Arrays.asList(Criterion.AFTERNOON));
        assertEquals("02", r.get(0).sections.get(0).number);
        assertEquals(0, r.get(0).morningMin);
    }

    // B1 은 월요일(방이 달라 이동 있음, 등교 1일), B2 는 화요일(이동 없음, 등교 2일)
    @SuppressWarnings("unchecked")
    private static Candidate routeFirstThenFewerDays(double moveBetweenRooms) {
        return TimetableMaker.recommend(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 10, 11, "7-202"), sec("B", "02", Day.TUE, 10, 11, "7-101"))),
                (a, b) -> a.room.equals(b.room) ? 0 : moveBetweenRooms,
                Arrays.asList(Criterion.ROUTE, Criterion.FEWER_DAYS)).get(0);
    }

    @Test
    public void routeDifferenceWithinToleranceFallsThroughToNextPriority() {
        assertEquals(1, routeFirstThenFewerDays(1.0).days);   // 이동 1분 차이는 같은 편 -> 공강이 결정
    }

    @Test
    public void routeDifferenceBeyondToleranceDecidesAlone() {
        assertEquals(2, routeFirstThenFewerDays(5.0).days);   // 이동 5분 차이는 동선이 결정
    }

    @Test
    @SuppressWarnings("unchecked")
    public void recommendationsAreDistinctCombinations() {
        List<Candidate> r = TimetableMaker.recommend(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101"), sec("A", "02", Day.TUE, 9, 10, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 11, 12, "7-101"), sec("B", "02", Day.WED, 11, 12, "7-101"))),
                NO_MOVE, Arrays.asList(Criterion.FEWER_DAYS));
        assertEquals(3, r.size());
        assertNotSame(r.get(0), r.get(1));
        assertTrue(r.get(0).days <= r.get(1).days && r.get(1).days <= r.get(2).days);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void secondRecommendationSecuresLunchAndThirdCutsGaps() {
        // B1(12-14)과 A1(11-12)을 같이 들으면 점심시간대가 꽉 참. A1 만 이동이 0이라 동선 1순위로는 A1 이 추천 1
        TimetableMaker.Mover mover = (a, b) -> a.room.equals(b.room) ? 0 : 5;
        List<Candidate> r = TimetableMaker.recommend(groups(
                Arrays.asList(sec("A", "1", Day.MON, 11, 12, "7-101"), sec("A", "2", Day.MON, 9, 10, "7-202"),
                        sec("A", "3", Day.MON, 10, 11, "7-202")),
                Arrays.asList(sec("B", "1", Day.MON, 12, 14, "7-101"))),
                mover, Arrays.asList(Criterion.ROUTE));
        assertEquals(3, r.size());
        assertEquals(1, r.get(0).lunchMissDays);
        assertEquals(0, r.get(1).lunchMissDays);
        assertEquals(60, r.get(2).gapMin);   // 10-11, 12-14 사이 1시간
        assertNotSame(r.get(1), r.get(2));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void lunchCountsOnlyDaysWithClassAndNeedsAnHourFree() {
        TimetableMaker.Mover none = (a, b) -> 0;
        Candidate free = new Candidate(Arrays.asList(
                sec("A", "1", Day.MON, 9, 11, "7-101"), sec("B", "1", Day.MON, 12, 14, "7-101")), none);   // 11-12 한 시간 빔
        Candidate tight = new Candidate(Arrays.asList(
                sec("A", "1", Day.MON, 9, 11, "7-101"), sec("B", "1", Day.MON, 11, 14, "7-101")), none);
        assertEquals(0, free.lunchMissDays);
        assertEquals(1, tight.lunchMissDays);
        assertEquals(60, free.gapMin);
    }
}
