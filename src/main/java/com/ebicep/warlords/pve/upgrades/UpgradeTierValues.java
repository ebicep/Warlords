package com.ebicep.warlords.pve.upgrades;

import org.bson.Document;

import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Reads the per-tier totals of an UPGRADE_TREES tier entry.
 */
public final class UpgradeTierValues {

    private UpgradeTierValues() {
    }

    /**
     * A bare number is short for {"value": number}.
     */
    public static Document toTier(Object value) {
        return value instanceof Document tier ? tier : new Document("value", value);
    }

    /**
     * "value": 5                  -> 5, 10, 15, 20 on tiers 1-4
     * "value": 50, "levels": [4]  -> 50 on tier 4 (scaled from the first listed level)
     * "values": [25, 50, 100, 150] -> explicit total per tier
     * "values": {"4": 2}          -> explicit totals on the listed tiers only
     */
    public static SortedMap<Integer, Float> getTierTotals(Document tier) {
        SortedMap<Integer, Float> totals = new TreeMap<>();
        Object values = tier.get("values");
        if (values instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i) instanceof Number total) {
                    totals.put(i + 1, total.floatValue());
                }
            }
        } else if (values instanceof Document map) {
            map.forEach((level, total) -> totals.put(Integer.parseInt(level), ((Number) total).floatValue()));
        } else if (tier.get("value") instanceof Number value) {
            List<Integer> levels = tier.getList("levels", Number.class, List.of(1, 2, 3, 4)).stream().map(Number::intValue).toList();
            int first = levels.stream().min(Integer::compareTo).orElse(1);
            for (int level : levels) {
                totals.put(level, value.floatValue() * (level - first + 1));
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
