package com.changhwan.campuswizard.model;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public class TradeoffTest {
    @Test
    public void findIgnoresOrder() {
        assertSame(Tradeoff.find(Criterion.FEWER_DAYS, Criterion.ROUTE), Tradeoff.find(Criterion.ROUTE, Criterion.FEWER_DAYS));
    }

    @Test
    public void onlyRouteAfternoonIsUnrelated() {
        assertNotNull(Tradeoff.find(Criterion.ROUTE, Criterion.FEWER_DAYS));
        assertNotNull(Tradeoff.find(Criterion.FEWER_DAYS, Criterion.AFTERNOON));
        assertNull(Tradeoff.find(Criterion.ROUTE, Criterion.AFTERNOON));
    }
}
