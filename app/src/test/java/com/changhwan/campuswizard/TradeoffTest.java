package com.changhwan.campuswizard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

public class TradeoffTest {
    @Test
    public void findIgnoresOrder() {
        assertSame(Tradeoff.find(Criterion.LUNCH, Criterion.ROUTE), Tradeoff.find(Criterion.ROUTE, Criterion.LUNCH));
    }

    @Test
    public void everyPairHasRelationExceptRouteAfternoon() {
        Criterion[] all = Criterion.values();
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) {
                boolean unrelated = all[i] == Criterion.ROUTE && all[j] == Criterion.AFTERNOON;
                if (unrelated) assertNull(Tradeoff.find(all[i], all[j]));
                else assertNotNull(all[i] + "-" + all[j], Tradeoff.find(all[i], all[j]));
            }
        }
    }

    @Test
    public void onlyTwoConflicts() {
        assertEquals(Tradeoff.Kind.CONFLICT, Tradeoff.find(Criterion.FEWER_DAYS, Criterion.LUNCH).kind);
        assertEquals(Tradeoff.Kind.CONFLICT, Tradeoff.find(Criterion.COMPACT, Criterion.LUNCH).kind);
        int conflicts = 0;
        Criterion[] all = Criterion.values();
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) {
                Tradeoff t = Tradeoff.find(all[i], all[j]);
                if (t != null && t.kind == Tradeoff.Kind.CONFLICT) conflicts++;
            }
        }
        assertEquals(2, conflicts);
    }
}
