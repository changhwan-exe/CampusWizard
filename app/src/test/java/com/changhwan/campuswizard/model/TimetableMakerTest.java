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

    @Test
    @SuppressWarnings("unchecked")
    public void poolHoldsEveryNonClashingCombination() {
        List<Candidate> pool = TimetableMaker.pool(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101"), sec("A", "02", Day.TUE, 9, 10, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 9, 10, "7-101"), sec("B", "02", Day.WED, 9, 10, "7-101"))), NO_MOVE);
        assertEquals(3, pool.size());   // A01+B01 은 시간이 겹침
    }

    @SuppressWarnings("unchecked")
    private static List<Candidate> fourCombos() {
        return TimetableMaker.pool(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101"), sec("A", "02", Day.TUE, 9, 10, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 11, 12, "7-101"), sec("B", "02", Day.WED, 11, 12, "7-101"))), NO_MOVE);
    }

    @Test
    public void sortPutsTheChosenKeyFirst() {
        List<Candidate> list = fourCombos();
        TimetableMaker.sort(list, TimetableMaker.SortBy.DAYS, Arrays.asList(Criterion.ROUTE));
        assertEquals(4, list.size());
        assertEquals(1, list.get(0).days);
        for (int i = 1; i < list.size(); i++) assertTrue(list.get(i - 1).days <= list.get(i).days);
    }

    @Test
    public void rankingSortFollowsMyRankingAndKeepsEveryCombination() {
        List<Candidate> list = fourCombos();
        TimetableMaker.sort(list, TimetableMaker.SortBy.RANKING, Arrays.asList(Criterion.FEWER_DAYS));
        assertEquals(4, list.size());
        assertEquals(1, list.get(0).days);
    }

    @Test
    public void recommendFromPoolMatchesTheGroupsVersionAndLeavesPoolIntact() {
        List<Candidate> pool = fourCombos();
        List<Criterion> ranking = Arrays.asList(Criterion.FEWER_DAYS);
        List<Candidate> fromPool = TimetableMaker.recommend(pool, ranking);
        assertEquals(4, pool.size());   // 추천을 뽑아도 전체 목록은 그대로
        assertEquals(3, fromPool.size());
        assertEquals(1, fromPool.get(0).days);
        assertTrue(pool.containsAll(fromPool));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void recommendFromPoolGivesTheSameCombinationsAsFromGroups() {
        List<List<Section>> g = groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101"), sec("A", "02", Day.TUE, 13, 14, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 11, 12, "7-101"), sec("B", "02", Day.WED, 15, 16, "7-101")));
        List<Criterion> ranking = Arrays.asList(Criterion.AFTERNOON, Criterion.FEWER_DAYS);
        List<Candidate> a = TimetableMaker.recommend(g, NO_MOVE, ranking);
        List<Candidate> b = TimetableMaker.recommend(TimetableMaker.pool(g, NO_MOVE), ranking);
        assertEquals(a.size(), b.size());
        for (int i = 0; i < a.size(); i++) assertEquals(a.get(i).sections, b.get(i).sections);
    }

    @Test
    @SuppressWarnings("unchecked")
    public void sortByMorningAndGapAndLunchAreAscending() {
        List<Candidate> list = TimetableMaker.pool(groups(
                Arrays.asList(sec("A", "01", Day.MON, 9, 10, "7-101"), sec("A", "02", Day.MON, 13, 14, "7-101")),
                Arrays.asList(sec("B", "01", Day.MON, 11, 12, "7-101"), sec("B", "02", Day.TUE, 15, 16, "7-101"))), NO_MOVE);
        TimetableMaker.sort(list, TimetableMaker.SortBy.MORNING, Arrays.asList(Criterion.ROUTE));
        for (int i = 1; i < list.size(); i++) assertTrue(list.get(i - 1).morningMin <= list.get(i).morningMin);
        TimetableMaker.sort(list, TimetableMaker.SortBy.GAP, Arrays.asList(Criterion.ROUTE));
        for (int i = 1; i < list.size(); i++) assertTrue(list.get(i - 1).gapMin <= list.get(i).gapMin);
        TimetableMaker.sort(list, TimetableMaker.SortBy.LUNCH, Arrays.asList(Criterion.ROUTE));
        for (int i = 1; i < list.size(); i++) assertTrue(list.get(i - 1).lunchMissDays <= list.get(i).lunchMissDays);
    }

    @Test
    public void sortAndRecommendOnEmptyPoolAreEmpty() {
        List<Candidate> none = new ArrayList<>();
        TimetableMaker.sort(none, TimetableMaker.SortBy.ROUTE, Arrays.asList(Criterion.ROUTE));
        assertTrue(none.isEmpty());
        assertTrue(TimetableMaker.recommend(none, Arrays.asList(Criterion.ROUTE)).isEmpty());
    }

    @Test
    public void truncatedOnlyWhenTheCapIsReached() {
        assertTrue(TimetableMaker.truncated(TimetableMaker.MAX_COMBOS));
        assertTrue(!TimetableMaker.truncated(TimetableMaker.MAX_COMBOS - 1));
    }
}
