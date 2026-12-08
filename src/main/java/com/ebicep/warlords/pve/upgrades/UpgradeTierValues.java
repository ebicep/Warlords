package com.ebicep.warlords.pve.upgrades;

import org.bson.Document;

import javax.annotation.Nullable;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Reads the per-tier totals of an UPGRADE_TREES tier entry.
 */
public final class UpgradeTierValues {

    public static final String ADD = "add";
    public static final String ADD_PERCENT = "addPercent";
    private static final int TIERS = 4;

    private UpgradeTierValues() {
    }

    /**
     * @return the tier's operation, "add" or "addPercent", or null if it has neither or both
     */
    @Nullable
    public static String getOperation(Document tier) {
        if (tier.containsKey(ADD) == tier.containsKey(ADD_PERCENT)) {
            return null;
        }
        return tier.containsKey(ADD) ? ADD : ADD_PERCENT;
    }

    /**
     * 5                         -> 5, 10, 15, 20 on tiers 1-4
     * [25, 50, 100, 150]        -> explicit total per tier
     * {"tier3": 5, "tier4": 10} -> explicit totals on the listed tiers only
     *
     * @param amount the operation's value
     */
    public static SortedMap<Integer, Float> getTierTotals(@Nullable Object amount) {
        SortedMap<Integer, Float> totals = new TreeMap<>();
        for (int level = 1; level <= TIERS; level++) {
            if (getTierTotal(amount, level) instanceof Number total) {
                totals.put(level, total.floatValue());
            }
        }
        return totals;
    }

    @Nullable
    private static Object getTierTotal(@Nullable Object amount, int level) {
        return switch (amount) {
            case Number perTier -> perTier.floatValue() * level;
            case List<?> list when level <= list.size() -> list.get(level - 1);
            case Document tiers -> tiers.get("tier" + level);
            case null, default -> null;
        };
    }

    /**
     * "unscaled": 2    -> 2 of every tier's total is not scaled by upgrade effectiveness bonuses
     * "unscaled": true -> none of the total is scaled
     *
     * @return the part of the total that bonuses don't scale
     */
    public static float getUnscaled(Document tier, float total) {
        Object unscaled = tier.get("unscaled");
        if (unscaled instanceof Number number) {
            return number.floatValue();
        }
        return Boolean.TRUE.equals(unscaled) ? total : 0;
    }

}
