package com.ebicep.warlords.pve.upgrades;

/**
 * The tier name shown for an upgrade slot, e.g. "Impair - Tier II".
 */
public enum UpgradeCategory {

    ENERGY("Spark"),
    COOLDOWN("Zeal"),
    HITBOX("Scope"),
    SPLASH("Area"),
    DAMAGE("Impair"),
    HEALING("Alleviate"),
    DURATION("Chronos"),
    SHIELD("Fortify"),
    ENERGIZE("Energize"),
    SPEED("Agility"),
    LUCK("Fortune"),
    FORCE("Force"),
    DISARM("Disarm"),

    ;

    public final String name;

    UpgradeCategory(String name) {
        this.name = name;
    }

}
