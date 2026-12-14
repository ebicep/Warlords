package com.ebicep.warlords.player.ingame.clicks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Turns client packets into left and right clicks, timed in client ticks.
 * All times are in milliseconds and only need to be monotonic.
 */
public class ClickTracker {

    public enum UseType {
        INTERACT_AT,
        INTERACT,
        USE_ITEM,
        USE_ITEM_ON
    }

    public record Side(int clicks, int peak, double sustained, double activeCps, OptionalDouble variation) {
    }

    public record Stats(Side left, Side right, boolean lowAccuracy) {
    }

    private static final int TICK_MILLIS = 50;
    private static final int STALL_MILLIS = 2000;
    private static final int HOLD_GAP = 4;
    private static final int MIN_HOLD_GAPS = 3;
    private static final int PEAK_WINDOW = 20;
    private static final int SUSTAINED_WINDOW = 100;
    private static final int MAX_RUN_GAP = 20;
    private static final int MIN_RUN_TICKS = 20;
    private static final int MIN_VARIATION_GAPS = 5;

    private final List<Integer> leftClicks = new ArrayList<>();
    private final List<Integer> rightClicks = new ArrayList<>();
    private final int[] usesThisTick = new int[UseType.values().length];
    private int rightClicksThisTick;
    private boolean ignoreNextSwing;
    private boolean receivedTickEnd;
    private boolean started;
    private long startTime;
    private long lastPacketTime;
    private int tick;

    public synchronized void tickEnd(long now) {
        // set first, so the wall clock doesn't also advance this tick
        receivedTickEnd = true;
        advance(now);
        tick++;
        resetTick();
    }

    public synchronized void swing(long now) {
        advance(now);
        if (ignoreNextSwing) {
            ignoreNextSwing = false;
            return;
        }
        leftClicks.add(tick);
    }

    public synchronized void use(UseType type, boolean mainHand, long now) {
        advance(now);
        ignoreNextSwing = true;
        // one press can send several types, so only the most repeated type counts
        if (mainHand && ++usesThisTick[type.ordinal()] > rightClicksThisTick) {
            rightClicksThisTick++;
            rightClicks.add(tick);
        }
    }

    public synchronized void drop(long now) {
        advance(now);
        ignoreNextSwing = true;
    }

    public synchronized Stats getStats() {
        int holdJitter = receivedTickEnd ? 0 : 1;
        return new Stats(
                toSide(leftClicks),
                toSide(removeHolds(rightClicks, holdJitter)),
                !receivedTickEnd
        );
    }

    private void advance(long now) {
        if (!started) {
            started = true;
            startTime = now;
        } else if (receivedTickEnd) {
            if (now - lastPacketTime > STALL_MILLIS) {
                tick += (int) ((now - lastPacketTime) / TICK_MILLIS);
                resetTick();
            }
        } else {
            int wallTick = (int) ((now - startTime) / TICK_MILLIS);
            if (wallTick > tick) {
                tick = wallTick;
                resetTick();
            }
        }
        lastPacketTime = now;
    }

    private void resetTick() {
        Arrays.fill(usesThisTick, 0);
        rightClicksThisTick = 0;
        ignoreNextSwing = false;
    }

    /**
     * Holding right click repeats every 4 ticks, so such a run is only the one press that started it.
     */
    private static List<Integer> removeHolds(List<Integer> clicks, int jitter) {
        List<Integer> presses = new ArrayList<>();
        int i = 0;
        while (i < clicks.size()) {
            int end = i;
            while (end + 1 < clicks.size() && Math.abs(clicks.get(end + 1) - clicks.get(end) - HOLD_GAP) <= jitter) {
                end++;
            }
            presses.add(clicks.get(i));
            i = end - i >= MIN_HOLD_GAPS ? end + 1 : i + 1;
        }
        return presses;
    }

    private static Side toSide(List<Integer> clicks) {
        return new Side(
                clicks.size(),
                mostInWindow(clicks, PEAK_WINDOW),
                mostInWindow(clicks, SUSTAINED_WINDOW) / (SUSTAINED_WINDOW * TICK_MILLIS / 1000d),
                activeCps(clicks),
                variation(clicks)
        );
    }

    private static int mostInWindow(List<Integer> clicks, int window) {
        int most = 0;
        for (int start = 0, end = 0; end < clicks.size(); end++) {
            while (clicks.get(end) - clicks.get(start) >= window) {
                start++;
            }
            most = Math.max(most, end - start + 1);
        }
        return most;
    }

    // clicks / time in runs, a run lasting from its first to its last click inclusive but at least 1 second
    private static double activeCps(List<Integer> clicks) {
        if (clicks.isEmpty()) {
            return 0;
        }
        int ticks = 0;
        int runStart = 0;
        for (int i = 1; i <= clicks.size(); i++) {
            if (i == clicks.size() || clicks.get(i) - clicks.get(i - 1) > MAX_RUN_GAP) {
                ticks += Math.max(MIN_RUN_TICKS, clicks.get(i - 1) - clicks.get(runStart) + 1);
                runStart = i;
            }
        }
        return clicks.size() / (ticks * TICK_MILLIS / 1000d);
    }

    private static OptionalDouble variation(List<Integer> clicks) {
        List<Integer> gaps = new ArrayList<>();
        for (int i = 1; i < clicks.size(); i++) {
            int gap = clicks.get(i) - clicks.get(i - 1);
            if (gap <= MAX_RUN_GAP) {
                gaps.add(gap);
            }
        }
        if (gaps.size() < MIN_VARIATION_GAPS) {
            return OptionalDouble.empty();
        }
        double mean = gaps.stream().mapToInt(Integer::intValue).average().orElse(0);
        double variance = gaps.stream().mapToDouble(gap -> (gap - mean) * (gap - mean)).average().orElse(0);
        return OptionalDouble.of(Math.sqrt(variance));
    }

}
