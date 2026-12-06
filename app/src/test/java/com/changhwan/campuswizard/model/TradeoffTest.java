package com.changhwan.campuswizard.model;

import java.util.Arrays;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class TradeoffTest {
    @Test
    public void amongListsOnlyPairsWhereBothArePicked() {
        assertEquals(2, Tradeoff.among(Arrays.asList(Criterion.AFTERNOON, Criterion.ROUTE, Criterion.FEWER_DAYS)).size());
        assertEquals(0, Tradeoff.among(Arrays.asList(Criterion.ROUTE, Criterion.AFTERNOON)).size());
    }
}
