package com.ebicep.warlords.game.option.pve.anomaly;

import com.ebicep.warlords.pve.Currencies;
import com.ebicep.warlords.pve.newitems.setbonus.NewItemsSetBonus;
import com.ebicep.warlords.pve.newitems.tiers.NewItemTier;

import javax.annotation.Nullable;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class AnomalyRotation {

    private static final long ROTATION_SEED_SALT = 0x414E4F4D414C594CL;
    private static final long SECONDARY_CURRENCY_SALT = 0x4341434845435552L;
    private static final long FEATURED_SOVEREIGN_SALT = 0x534F564552454947L;
    private static final List<Currencies> SECONDARY_REWARD_CURRENCIES = List.of(
            Currencies.LEGEND_FRAGMENTS,
            Currencies.SYNTHETIC_SHARD,
            Currencies.ILLUSION_SHARD,
            Currencies.SUPPLY_DROP_TOKEN
    );
    private static final Map<Currencies, long[]> SECONDARY_REWARD_AMOUNTS = Map.of(
            Currencies.LEGEND_FRAGMENTS, new long[]{10, 20, 30},
            Currencies.SYNTHETIC_SHARD, new long[]{45, 60, 75},
            Currencies.SUPPLY_DROP_TOKEN, new long[]{1, 1, 2},
            Currencies.ILLUSION_SHARD, new long[]{1, 1, 2}
    );

    private static volatile Anomalies testAnomalyOverride;

    private AnomalyRotation() {
    }

    public static Instant getRotationStart() {
        return Instant.now().truncatedTo(ChronoUnit.HOURS);
    }

    public static Instant getNextRotation() {
        return getRotationStart().plus(1, ChronoUnit.HOURS);
    }

    public static Anomalies getCurrentAnomaly() {
        Anomalies override = testAnomalyOverride;
        if (override != null) {
            return override;
        }
        long hour = getRotationStart().getEpochSecond() / 3600;
        return Anomalies.ROTATING[(int) Math.floorMod(hour, Anomalies.ROTATING.length)];
    }

    public static void setTestAnomalyOverride(Anomalies anomaly) {
        testAnomalyOverride = anomaly;
    }

    public static void clearTestAnomalyOverride() {
        testAnomalyOverride = null;
    }

    @Nullable
    public static Anomalies getTestAnomalyOverride() {
        return testAnomalyOverride;
    }

    public static boolean hasTestAnomalyOverride() {
        return testAnomalyOverride != null;
    }

    public static Currencies getSecondaryRewardCurrency() {
        return getSecondaryRewardCurrency(getRotationStart().getEpochSecond());
    }

    public static Currencies getSecondaryRewardCurrency(long rotationStartEpochSecond) {
        Random random = new Random(rotationStartEpochSecond ^ SECONDARY_CURRENCY_SALT);
        return SECONDARY_REWARD_CURRENCIES.get(random.nextInt(SECONDARY_REWARD_CURRENCIES.size()));
    }

    public static long getSecondaryRewardAmount(Currencies currency, int cacheIndex) {
        long[] amounts = SECONDARY_REWARD_AMOUNTS.get(currency);
        if (amounts == null || amounts.length == 0) {
            throw new IllegalArgumentException("No anomaly cache amounts for " + currency);
        }
        return amounts[Math.clamp(cacheIndex, 0, amounts.length - 1)];
    }

    public static NewItemsSetBonus getGuaranteedLegendarySet() {
        List<NewItemsSetBonus> legendarySets = NewItemsSetBonus.BY_TIER.get(NewItemTier.LEGENDARY)
                .stream()
                .sorted(Comparator.comparingInt(NewItemsSetBonus::ordinal))
                .toList();
        if (legendarySets.isEmpty()) {
            throw new IllegalStateException("No Legendary NewItem sets are configured");
        }
        Random random = new Random(getRotationStart().getEpochSecond() ^ ROTATION_SEED_SALT);
        return legendarySets.get(random.nextInt(legendarySets.size()));
    }

    public static NewItemsSetBonus getFeaturedSovereignSet() {
        List<NewItemsSetBonus> sovereignSets = NewItemsSetBonus.BY_TIER.get(NewItemTier.SOVEREIGN)
                .stream()
                .filter(setBonus -> setBonus.getSlots() != null && !setBonus.getSlots().isEmpty())
                .sorted(Comparator.comparingInt(NewItemsSetBonus::ordinal))
                .toList();
        if (sovereignSets.isEmpty()) {
            throw new IllegalStateException("No Sovereign NewItem sets are configured");
        }
        Random random = new Random(getRotationStart().getEpochSecond() ^ FEATURED_SOVEREIGN_SALT);
        return sovereignSets.get(random.nextInt(sovereignSets.size()));
    }
}
