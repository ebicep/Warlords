package com.ebicep.warlords.database.repositories.timings;

import com.ebicep.warlords.database.repositories.timings.pojos.DatabaseTiming;
import com.ebicep.warlords.database.repositories.timings.pojos.Timing;
import com.ebicep.warlords.leaderboards.WeeklyExperienceAwards;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlayerStatsResetTest {

    private static final Instant LAST_WEEK = Instant.parse("2026-12-07T10:00:00Z");
    private static final Instant THIS_WEEK = Instant.parse("2026-12-14T10:00:00Z");

    private static DatabaseTiming owedTiming() {
        DatabaseTiming timing = new DatabaseTiming("Weekly Stats", LAST_WEEK, Timing.WEEKLY);
        timing.resetTo(THIS_WEEK);
        return timing;
    }

    private static final class FakeStore implements PlayerStatsReset.Store {

        private final List<String> steps = new ArrayList<>();
        private final DatabaseTiming timing = owedTiming();
        private boolean hasOldStats = true;
        private boolean ranks = true;
        private String failing;
        private Instant cutoff;

        private void step(String step) {
            steps.add(step);
            if (step.equals(failing)) {
                throw new IllegalStateException(step);
            }
        }

        @Override
        public DatabaseTiming findTiming() {
            return timing;
        }

        @Override
        public void saveTiming(DatabaseTiming timing) {
            step("save");
        }

        @Override
        public boolean hasStatsCreatedBefore(Instant instant) {
            cutoff = instant;
            return hasOldStats;
        }

        @Override
        public boolean rankWinners(Instant period) {
            step("rank");
            return ranks;
        }

        @Override
        public void archive() {
            step("archive");
            hasOldStats = false;
        }

        @Override
        public void createCollection() {
            step("create");
        }
    }

    private final FakeStore store = new FakeStore();
    private final PlayerStatsReset reset = new PlayerStatsReset(Timing.WEEKLY, store);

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

    @Test
    void theAwardIdIsTheMondayOfThePeriod() {
        assertEquals("2026-12-14", WeeklyExperienceAwards.awardId(THIS_WEEK));
    }

    @Test
    void stepsRunInOrder() {
        assertEquals(THIS_WEEK, reset.clear(false));
        assertEquals(List.of("rank", "archive", "create", "save"), store.steps);
        assertEquals(THIS_WEEK.minus(Timing.WEEKLY.resetAllowance()), store.cutoff);
        assertTrue(reset.takeCacheStale());
        assertFalse(reset.takeCacheStale());
        assertFalse(store.timing.isPlayerStatsResetOwed());

        store.steps.clear();
        assertNull(reset.clear(false));
        assertEquals(List.of(), store.steps);
    }

    @Test
    void anArchiveFromBeforeARestartIsNotReplaced() {
        store.hasOldStats = false;
        assertEquals(THIS_WEEK, reset.clear(false));
        assertEquals(List.of("create", "save"), store.steps);
        assertFalse(reset.takeCacheStale());
    }

    @Test
    void aFailedArchiveKeepsTheCacheAndTheDate() {
        store.failing = "archive";
        assertThrows(IllegalStateException.class, () -> reset.clear(false));
        assertEquals(List.of("rank", "archive"), store.steps);
        assertFalse(reset.takeCacheStale());
        assertTrue(store.timing.isPlayerStatsResetOwed());
    }

    @Test
    void anArchiveThatWentThroughDespiteFailingDropsTheCache() {
        store.failing = "archive";
        assertThrows(IllegalStateException.class, () -> reset.clear(false));
        store.failing = null;
        store.hasOldStats = false;
        assertEquals(THIS_WEEK, reset.clear(false));
        assertTrue(reset.takeCacheStale());
    }

    @Test
    void aFailureAfterTheArchiveDropsTheCacheAndDoesNotArchiveAgain() {
        for (String failing : List.of("create", "save")) {
            FakeStore store = new FakeStore();
            PlayerStatsReset reset = new PlayerStatsReset(Timing.WEEKLY, store);
            store.failing = failing;
            assertThrows(IllegalStateException.class, () -> reset.clear(false));
            assertTrue(reset.takeCacheStale(), failing);

            // even if something old has been written back since
            store.hasOldStats = true;
            store.failing = null;
            store.steps.clear();
            // the fake's timing was marked in memory even when its save failed, a real one is read again
            store.timing.markPlayerStatsReset(LAST_WEEK);
            assertEquals(THIS_WEEK, reset.clear(false));
            assertEquals(List.of("create", "save"), store.steps, failing);
            assertFalse(reset.takeCacheStale(), failing);
        }
    }

    @Test
    void aFailedRankingOnlyStopsTheArchiveBeforeTheLastAttempt() {
        store.ranks = false;
        for (int attempt = 1; attempt < PlayerStatsReset.MAX_ATTEMPTS; attempt++) {
            assertThrows(IllegalStateException.class, () -> reset.clear(false));
        }
        assertFalse(store.steps.contains("archive"));

        store.steps.clear();
        assertEquals(THIS_WEEK, reset.clear(true));
        assertEquals(List.of("rank", "archive", "create", "save"), store.steps);
        assertTrue(reset.isUnranked());
    }
}
