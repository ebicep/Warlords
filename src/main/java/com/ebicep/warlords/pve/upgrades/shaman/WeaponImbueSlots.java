package com.ebicep.warlords.pve.upgrades.shaman;

import com.ebicep.warlords.pve.upgrades.UpgradeCategory;
import com.ebicep.warlords.pve.upgrades.UpgradeSlot;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Slots shared by the weapon imbue branches (Windfury, Earthliving): weaponDamage, procChance, maxHits.
 */
public final class WeaponImbueSlots {

    private WeaponImbueSlots() {
    }

    public static void register(
            BiConsumer<String, Supplier<UpgradeSlot>> slot,
            Supplier<Float> weaponDamage,
            Consumer<Float> setWeaponDamage,
            String damageName
    ) {
        slot.accept("weaponDamage", () -> UpgradeSlot.stat(UpgradeCategory.DAMAGE, "+{v}% " + damageName, weaponDamage, setWeaponDamage));
    }

    public static void registerProcs(
            BiConsumer<String, Supplier<UpgradeSlot>> slot,
            Supplier<Float> procChance,
            Consumer<Float> setProcChance,
            Supplier<Integer> maxHits,
            Consumer<Integer> setMaxHits,
            String hitName
    ) {
        slot.accept("procChance", () -> UpgradeSlot.stat(UpgradeCategory.LUCK, "+{v}% Proc Chance", procChance, setProcChance));
        slot.accept("maxHits", () -> UpgradeSlot.intStat(UpgradeCategory.LUCK, "+{v} " + hitName, maxHits, setMaxHits));
    }

}
