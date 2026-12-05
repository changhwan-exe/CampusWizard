package com.changhwan.campuswizard.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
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
}
