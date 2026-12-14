package com.ebicep.warlords.player.ingame.clicks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClickTrackerTest {

    private final ClickTracker tracker = new ClickTracker();
    private long now = 0;

    private void tick() {
        now += 50;
        tracker.tickEnd(now);
    }

    private void ticks(int amount) {
        for (int i = 0; i < amount; i++) {
            tick();
        }
    }

    private void press() {
        tracker.use(ClickTracker.UseType.USE_ITEM, true, now);
    }

    private void leftClickEvery(int gap, int amount) {
        for (int i = 0; i < amount; i++) {
            tracker.swing(now);
            ticks(gap);
        }
    }

    private void rightClickEvery(int gap, int amount) {
        for (int i = 0; i < amount; i++) {
            press();
            ticks(gap);
        }
    }

    @Test
    void plainLeftClicksAreCounted() {
        leftClickEvery(2, 10);

        ClickTracker.Stats stats = tracker.getStats();

        assertEquals(10, stats.left().clicks());
        assertEquals(0, stats.right().clicks());
        assertFalse(stats.lowAccuracy());
        assertEquals(0, stats.left().variation().orElseThrow());
    }

    @Test
    void swingCausedByUseIsIgnored() {
        press();
        tracker.swing(now);

        assertEquals(0, tracker.getStats().left().clicks());
        assertEquals(1, tracker.getStats().right().clicks());
    }

    @Test
    void offHandUseAlsoCausesAnIgnoredSwing() {
        tracker.use(ClickTracker.UseType.USE_ITEM, false, now);
        tracker.swing(now);

        assertEquals(0, tracker.getStats().left().clicks());
        assertEquals(0, tracker.getStats().right().clicks());
    }

    @Test
    void leftClickBeforeUseInTheSameTickIsCounted() {
        tracker.swing(now);
        press();
        tracker.swing(now);

        assertEquals(1, tracker.getStats().left().clicks());
    }

    @Test
    void ignoredSwingDoesNotCarryIntoTheNextTick() {
        press();
        tick();
        tracker.swing(now);

        assertEquals(1, tracker.getStats().left().clicks());
    }

    @Test
    void swingCausedByDropIsIgnoredOnce() {
        tracker.drop(now);
        tracker.swing(now);
        tracker.swing(now);

        assertEquals(1, tracker.getStats().left().clicks());
    }

    @Test
    void oneEntityPressIsCountedOnce() {
        for (boolean mainHand : new boolean[]{true, false}) {
            tracker.use(ClickTracker.UseType.INTERACT_AT, mainHand, now);
            tracker.use(ClickTracker.UseType.INTERACT, mainHand, now);
            tracker.use(ClickTracker.UseType.USE_ITEM, mainHand, now);
        }

        assertEquals(1, tracker.getStats().right().clicks());
    }

    @Test
    void twoPressesInOneTickAreCountedTwice() {
        press();
        press();

        assertEquals(2, tracker.getStats().right().clicks());
    }

    @Test
    void heldRightClickIsOneClick() {
        rightClickEvery(4, 20);

        assertEquals(1, tracker.getStats().right().clicks());
    }

    @Test
    void twoGapsOfFourTicksAreNotAHold() {
        rightClickEvery(4, 3);

        assertEquals(3, tracker.getStats().right().clicks());
    }

    @Test
    void fastRightClickingIsNotAHold() {
        rightClickEvery(2, 20);

        assertEquals(20, tracker.getStats().right().clicks());
    }

    @Test
    void burstAfterALongIdleShowsInPeakAndSustained() {
        ticks(2000);
        leftClickEvery(1, 40);

        ClickTracker.Side left = tracker.getStats().left();

        assertEquals(20, left.peak());
        assertEquals(8, left.sustained());
        assertEquals(20, left.activeCps());
        assertTrue(ClickReport.isFlagged(left));
    }

    @Test
    void longPauseIsNotPartOfActiveCps() {
        leftClickEvery(2, 20);
        ticks(1000);
        leftClickEvery(2, 20);

        // two runs of 39 ticks each
        assertEquals(40 / (78 / 20d), tracker.getStats().left().activeCps(), 1e-9);
    }

    @Test
    void singleClickIsNotInflated() {
        tracker.swing(now);

        ClickTracker.Side left = tracker.getStats().left();

        assertEquals(1, left.activeCps());
        assertTrue(left.variation().isEmpty());
    }

    @Test
    void wallClockStallSeparatesClicks() {
        tick();
        for (int i = 0; i < 10; i++) {
            tracker.swing(now);
        }
        now += 10_000;
        for (int i = 0; i < 10; i++) {
            tracker.swing(now);
        }

        assertEquals(10, tracker.getStats().left().peak());
    }

    @Test
    void withoutTickEndsWallClockIsUsed() {
        for (int i = 0; i < 10; i++) {
            tracker.swing(i * 100);
        }

        ClickTracker.Stats stats = tracker.getStats();

        assertTrue(stats.lowAccuracy());
        assertEquals(10, stats.left().peak());
    }

    @Test
    void withoutTickEndsJitteryHoldIsOneClick() {
        long[] times = {0, 200, 350, 600, 800, 950, 1200};
        for (long time : times) {
            tracker.use(ClickTracker.UseType.USE_ITEM, true, time);
        }

        assertEquals(1, tracker.getStats().right().clicks());
    }

}
