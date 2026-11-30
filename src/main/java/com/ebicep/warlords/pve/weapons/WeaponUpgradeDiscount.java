package com.ebicep.warlords.pve.weapons;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Temporary percentage discount on weapon upgrade costs (base weapon upgrades and legendary title upgrades).
 * The discount is applied where the costs are calculated, so what is displayed is what is charged.
 * Not persisted: resets to 0 on server restart.
 */
public final class WeaponUpgradeDiscount {

    private static volatile int discountPercent = 0;

    private WeaponUpgradeDiscount() {
    }

    public static int getDiscountPercent() {
        return discountPercent;
    }

    /**
     * @param percent discount percentage, clamped to 0-100. 0 disables the discount.
     */
    public static void setDiscountPercent(int percent) {
        discountPercent = Math.max(0, Math.min(100, percent));
    }

    public static void clearDiscount() {
        discountPercent = 0;
    }

    public static boolean isActive() {
        return discountPercent > 0;
    }

    /**
     * Applies the active discount in place to every cost entry, rounding to the nearest whole amount and never going below 0.
     *
     * @return the same map, for chaining (null stays null)
     */
    public static <K> LinkedHashMap<K, Long> apply(LinkedHashMap<K, Long> cost) {
        int percent = discountPercent;
        if (cost == null || percent <= 0) {
            return cost;
        }
        for (Map.Entry<K, Long> entry : cost.entrySet()) {
            long value = entry.getValue() == null ? 0 : entry.getValue();
            entry.setValue(Math.max(0, Math.round(value * (100 - percent) / 100.0)));
        }
        return cost;
    }

    /**
     * @return the "X% OFF MATERIALS!" line, or null when no discount is active
     */
    public static Component getDiscountLore() {
        int percent = discountPercent;
        if (percent <= 0) {
            return null;
        }
        return Component.text(percent + "% OFF MATERIALS!", NamedTextColor.RED);
    }

}
