package com.changhwan.campuswizard.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.changhwan.campuswizard.model.Candidate;
import com.changhwan.campuswizard.model.Course;
import com.changhwan.campuswizard.model.Criterion;
import com.changhwan.campuswizard.model.Day;
import com.changhwan.campuswizard.model.Section;
import com.changhwan.campuswizard.model.TimetableMaker;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class WizardViewModelTest {
    private static final List<String> ALL = Arrays.asList("01", "02", "03");

    @Test
    public void pickingAddsAllSectionsAndPickingAgainRemoves() {
        WizardViewModel w = new WizardViewModel();
        w.togglePicked("EN0113", ALL);
        assertEquals(3, w.picked.get("EN0113").size());
        w.togglePicked("EN0113", ALL);
        assertFalse(w.picked.containsKey("EN0113"));
    }

    @Test
    public void uncheckingLastSectionDropsSubjectAndCollapsesIt() {
        WizardViewModel w = new WizardViewModel();
        w.togglePicked("EN0113", ALL);
        w.toggleExpanded("EN0113");
        w.toggleSection("EN0113", "01");
        w.toggleSection("EN0113", "02");
        Set<String> left = w.picked.get("EN0113");
        assertEquals(1, left.size());
        assertTrue(w.expanded.contains("EN0113"));
        w.toggleSection("EN0113", "03");
        assertFalse(w.picked.containsKey("EN0113"));
        assertFalse(w.expanded.contains("EN0113"));
    }

    @Test
    public void unpickedSubjectCannotBeExpanded() {
        WizardViewModel w = new WizardViewModel();
        w.toggleExpanded("EN0113");
        assertFalse(w.expanded.contains("EN0113"));
    }

    private static Section sec(String code, String number, Day day, int hour) {
        Course c = new Course(code, "7-101", day, hour * 60, hour * 60 + 60);
        return new Section(code, code, number, "전선", 3, "교수", Collections.singletonList(c));
    }

    @Test
    public void planUsesOnlyTheSectionsLeftChecked() {
        WizardViewModel w = new WizardViewModel();
        List<Section> all = Arrays.asList(sec("A", "01", Day.MON, 9), sec("A", "02", Day.TUE, 9), sec("B", "01", Day.WED, 9));
        w.togglePicked("A", Arrays.asList("01", "02"));
        w.togglePicked("B", Arrays.asList("01"));
        w.toggleSection("A", "01");   // 01분반은 뺌
        w.ranking.add(Criterion.FEWER_DAYS);
        w.plan(all, (a, b) -> 0);
        assertEquals(1, w.candidates.size());
        assertEquals("02", w.candidates.get(0).sections.get(0).number);
        assertEquals(2, w.selectedMeetings().size());
    }

    @Test
    public void planKeepsEveryComboAndChosenFollowsThePick() {
        WizardViewModel w = new WizardViewModel();
        List<Section> all = Arrays.asList(sec("A", "01", Day.MON, 9), sec("A", "02", Day.TUE, 9), sec("B", "01", Day.WED, 9));
        w.togglePicked("A", Arrays.asList("01", "02"));
        w.togglePicked("B", Arrays.asList("01"));
        w.ranking.add(Criterion.FEWER_DAYS);
        w.plan(all, (a, b) -> 0);
        assertEquals(2, w.allCandidates.size());
        assertTrue(w.allCandidates.containsAll(w.candidates));
        assertTrue(w.chosen == w.candidates.get(0));
        w.chosen = w.allCandidates.get(1);
        assertEquals(w.allCandidates.get(1).meetings, w.selectedMeetings());
    }

    @Test
    public void sortAllChangesOrderAndPlanAgainResetsIt() {
        WizardViewModel w = new WizardViewModel();
        List<Section> all = Arrays.asList(sec("A", "01", Day.MON, 9), sec("A", "02", Day.TUE, 13), sec("B", "01", Day.WED, 9));
        w.togglePicked("A", Arrays.asList("01", "02"));
        w.togglePicked("B", Arrays.asList("01"));
        w.ranking.add(Criterion.FEWER_DAYS);
        w.plan(all, (a, b) -> 0);
        w.sortAll(TimetableMaker.SortBy.MORNING);
        assertEquals(TimetableMaker.SortBy.MORNING, w.sortBy);
        assertTrue(w.allCandidates.get(0).morningMin <= w.allCandidates.get(1).morningMin);
        Candidate keep = w.chosen;
        w.sortAll(TimetableMaker.SortBy.ROUTE);
        assertTrue(w.chosen == keep);   // 정렬해도 고른 조합은 그대로
        w.plan(all, (a, b) -> 0);
        assertEquals(TimetableMaker.SortBy.RANKING, w.sortBy);
        assertEquals(2, w.allCandidates.size());
    }

    @Test
    public void planWithNoComboLeavesNothingChosen() {
        WizardViewModel w = new WizardViewModel();
        List<Section> all = Arrays.asList(sec("A", "01", Day.MON, 9), sec("B", "01", Day.MON, 9));
        w.togglePicked("A", Arrays.asList("01"));
        w.togglePicked("B", Arrays.asList("01"));
        w.plan(all, (a, b) -> 0);
        assertTrue(w.allCandidates.isEmpty());
        assertTrue(w.chosen == null);
    }
}
