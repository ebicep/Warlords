package com.ebicep.warlords.database.repositories.timings;

import com.ebicep.warlords.database.repositories.timings.pojos.Timing;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class TimingResetTest {

    // 2026-12-14 is a Monday
    private static final Instant LAST_DAY = at("2026-12-13T10:00:00Z");
    private static final Instant LAST_WEEK = at("2026-12-07T10:00:00Z");
    private static final Instant LAST_MONTH = at("2026-11-01T10:00:00Z");
    private static final Instant NEW_DAY = at("2026-12-14T10:00:00Z");

    private static Instant at(String instant) {
        return Instant.parse(instant);
    }

    @Test
    void resetsAfterTenButNotBeforeTheAllowance() {
        assertEquals(NEW_DAY, Timing.DAILY.dueReset(LAST_DAY, at("2026-12-14T10:00:05Z")));
        assertNull(Timing.DAILY.dueReset(LAST_DAY, at("2026-12-14T09:49:59Z")));
        assertNull(Timing.WEEKLY.dueReset(LAST_WEEK, at("2026-12-14T09:49:59Z")));
        assertNull(Timing.MONTHLY.dueReset(LAST_MONTH, at("2026-12-01T09:49:59Z")));
    }

    @Test
    void resetsInsideTheAllowanceIntoTheNewPeriod() {
        assertEquals(NEW_DAY, Timing.DAILY.dueReset(LAST_DAY, at("2026-12-14T09:50:00Z")));
        assertEquals(NEW_DAY, Timing.WEEKLY.dueReset(LAST_WEEK, at("2026-12-14T09:50:00Z")));
        assertEquals(at("2026-12-01T10:00:00Z"), Timing.MONTHLY.dueReset(LAST_MONTH, at("2026-12-01T09:55:00Z")));
    }

    @Test
    void dailyAndWeeklyAgreeOnAMonday() {
        for (Timing timing : new Timing[]{Timing.DAILY, Timing.WEEKLY}) {
            Instant lastReset = timing == Timing.DAILY ? LAST_DAY : LAST_WEEK;
            assertNull(timing.dueReset(lastReset, at("2026-12-14T09:49:59Z")), timing.name);
            assertEquals(NEW_DAY, timing.dueReset(lastReset, at("2026-12-14T09:50:00Z")), timing.name);
        }
    }

    @Test
    void tenExactlyIsTheNewPeriod() {
        assertEquals(NEW_DAY, Timing.DAILY.dueReset(LAST_DAY, NEW_DAY));
        assertEquals(NEW_DAY, Timing.WEEKLY.dueReset(LAST_WEEK, NEW_DAY));
        assertNull(Timing.DAILY.dueReset(NEW_DAY, NEW_DAY));
    }

    @Test
    void aSecondStartAfterAnEarlyResetDoesNotReset() {
        for (Timing timing : new Timing[]{Timing.DAILY, Timing.WEEKLY}) {
            Instant saved = timing.dueReset(LAST_WEEK, at("2026-12-14T09:55:00Z"));
            assertNull(timing.dueReset(saved, at("2026-12-14T09:58:00Z")));
            assertNull(timing.dueReset(saved, at("2026-12-14T10:05:00Z")));
            assertNull(timing.dueReset(saved, at("2026-12-14T23:00:00Z")));
        }
    }

    @Test
    void severalMissedPeriodsResetOnce() {
        Instant now = at("2026-12-31T12:00:00Z");
        Instant day = Timing.DAILY.dueReset(at("2026-12-01T10:00:00Z"), now);
        assertEquals(at("2026-12-31T10:00:00Z"), day);
        assertNull(Timing.DAILY.dueReset(day, now));
        Instant week = Timing.WEEKLY.dueReset(at("2026-11-02T10:00:00Z"), now);
        assertEquals(at("2026-12-28T10:00:00Z"), week);
        assertNull(Timing.WEEKLY.dueReset(week, now));
    }

    @Test
    void monthAndYearBoundaries() {
        assertEquals(at("2026-11-30T10:00:00Z"), Timing.DAILY.resetPeriodStart(at("2026-12-01T09:00:00Z")));
        assertEquals(at("2026-11-01T10:00:00Z"), Timing.MONTHLY.resetPeriodStart(at("2026-12-01T09:00:00Z")));
        assertEquals(at("2027-01-01T10:00:00Z"), Timing.MONTHLY.resetPeriodStart(at("2027-01-01T09:55:00Z")));
        assertEquals(at("2026-12-01T10:00:00Z"), Timing.MONTHLY.resetPeriodStart(at("2027-01-01T09:00:00Z")));
        assertEquals(at("2026-12-31T10:00:00Z"), Timing.DAILY.resetPeriodStart(at("2027-01-01T09:00:00Z")));
        // the week of Monday 2026-12-28 runs into 2027
        assertEquals(at("2026-12-28T10:00:00Z"), Timing.WEEKLY.resetPeriodStart(at("2027-01-01T12:00:00Z")));
        assertEquals(at("2027-01-04T10:00:00Z"), Timing.WEEKLY.resetPeriodStart(at("2027-01-04T09:50:00Z")));
    }

    @Test
    void aTimingCreatedJustBeforeTenIsForTheNewPeriod() {
        for (Timing timing : new Timing[]{Timing.DAILY, Timing.WEEKLY}) {
            Instant created = timing.resetPeriodStart(at("2026-12-14T09:55:00Z"));
            assertEquals(NEW_DAY, created);
            assertNull(timing.dueReset(created, at("2026-12-14T10:05:00Z")));
        }
        // created before the allowance, so it's the old period and the next start resets
        Instant early = Timing.DAILY.resetPeriodStart(at("2026-12-14T09:00:00Z"));
        assertEquals(NEW_DAY, Timing.DAILY.dueReset(early, at("2026-12-14T10:05:00Z")));
    }
}
