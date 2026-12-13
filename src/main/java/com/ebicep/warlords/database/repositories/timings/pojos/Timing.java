package com.ebicep.warlords.database.repositories.timings.pojos;

import com.ebicep.warlords.util.java.DateUtil;

import javax.annotation.Nullable;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public enum Timing {

    LIFETIME("Lifetime", 0, 0),
    MONTHLY("Monthly", 0, 0),
    WEEKLY("Weekly", 10080, 604800),
    DAILY("Daily", 1440, 86400),

    ;

    public static final Timing[] VALUES = values();
    public final String name;
    public final long minuteDuration;
    public final long secondDuration;

    Timing(String name, long minuteDuration, long secondDuration) {
        this.name = name;
        this.minuteDuration = minuteDuration;
        this.secondDuration = secondDuration;
    }

    /**
     * How long before 10 AM UTC the next period can already be reset into, as the server can restart a little early.
     */
    public Duration resetAllowance() {
        return Duration.ofMinutes(this == WEEKLY ? 30 : 10);
    }

    /**
     * @return the start of the period a server starting now is in, counting the next one once it's within the allowance
     */
    public Instant resetPeriodStart(Instant now) {
        ChronoUnit period = switch (this) {
            case MONTHLY -> ChronoUnit.MONTHS;
            case WEEKLY -> ChronoUnit.WEEKS;
            case DAILY -> ChronoUnit.DAYS;
            case LIFETIME -> throw new IllegalStateException("Lifetime never resets");
        };
        return DateUtil.getPeriodStart(now.plus(resetAllowance()), period);
    }

    /**
     * @return the start of the period to reset into, or null if the last reset was already for it
     */
    @Nullable
    public Instant dueReset(Instant lastReset, Instant now) {
        Instant periodStart = resetPeriodStart(now);
        return periodStart.isAfter(lastReset) ? periodStart : null;
    }

    public static long millisecondToSecond(long milliSeconds) {
        return milliSeconds / 1000;
    }

    public static long secondToMinute(long seconds) {
        return seconds / 60;
    }

    public static long millisecondToMinute(long milliSeconds) {
        return secondToMinute(millisecondToSecond(milliSeconds));
    }


}
