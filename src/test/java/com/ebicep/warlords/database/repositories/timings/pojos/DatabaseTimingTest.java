package com.ebicep.warlords.database.repositories.timings.pojos;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTimingTest {

    private static final Instant LAST_WEEK = Instant.parse("2026-12-07T10:00:00Z");
    private static final Instant THIS_WEEK = Instant.parse("2026-12-14T10:00:00Z");

    @Test
    void owedOnlyWhileTheStatsAreBehindTheLastReset() {
        DatabaseTiming timing = new DatabaseTiming("Weekly Stats", LAST_WEEK, Timing.WEEKLY);
        assertFalse(timing.isPlayerStatsResetOwed());
        timing.resetTo(THIS_WEEK);
        assertTrue(timing.isPlayerStatsResetOwed());
        timing.markPlayerStatsReset(THIS_WEEK);
        assertFalse(timing.isPlayerStatsResetOwed());
    }

    @Test
    void aTimingWithoutTheFieldIsUpToDateUntilItResets() {
        DatabaseTiming timing = new DatabaseTiming();
        timing.setLastReset(LAST_WEEK);
        assertFalse(timing.isPlayerStatsResetOwed());
        timing.resetTo(THIS_WEEK);
        assertTrue(timing.isPlayerStatsResetOwed());
    }
}
