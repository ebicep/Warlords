package com.ebicep.warlords.pve.upgrades;

import org.bson.Document;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Reads the per-tier totals of an UPGRADE_TREES tier entry.
 */
public final class UpgradeTierValues {

    private static final int TIERS = 4;

    private UpgradeTierValues() {
    }

    /**
     * A bare number is short for {"value": number} and a bare list for {"values": list}.
     */
    public static Document toTier(Object value) {
        if (value instanceof Document tier) {
            return tier;
        }
        return new Document(value instanceof List<?> ? "values" : "value", value);
    }

    /**
     * "value": 5                  -> 5, 10, 15, 20 on tiers 1-4
     * "values": [25, 50, 100, 150] -> explicit total per tier
     * "tier3": 5, "tier4": 10     -> explicit totals on the listed tiers only
     */
    public static SortedMap<Integer, Float> getTierTotals(Document tier) {
        SortedMap<Integer, Float> totals = new TreeMap<>();
        if (tier.get("values") instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i) instanceof Number total) {
                    totals.put(i + 1, total.floatValue());
                }
            }
        } else if (tier.get("value") instanceof Number value) {
            for (int level = 1; level <= TIERS; level++) {
                totals.put(level, value.floatValue() * level);
            }
        } else {
            for (int level = 1; level <= TIERS; level++) {
                if (tier.get("tier" + level) instanceof Number total) {
                    totals.put(level, total.floatValue());
                }
            }
        }
        return totals;
    }

    /**
     * "flat": 2    -> 2 of every tier's total is not scaled by upgrade effectiveness bonuses
     * "flat": true -> none of the total is scaled
     *
     * @return the part of the total that bonuses don't scale
     */
    public static float getFlat(Document tier, float total) {
        Object flat = tier.get("flat");
        if (flat instanceof Number number) {
            return number.floatValue();
        }
        return Boolean.TRUE.equals(flat) ? total : 0;
    }

}
