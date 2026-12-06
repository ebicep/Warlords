package com.ebicep.warlords.honorifics;

import org.bukkit.Material;

/**
 * Emblems shown in the prestige prefix, unlocked every 10 prestige starting at P20.
 */
public enum PrestigeEmblem {

    NONE("None", 0, "", Material.BARRIER),
    SUN("Sun", 20, "☀", Material.SUNFLOWER),
    STAR_CIRCLE("Circled Star", 30, "⊛", Material.HEART_OF_THE_SEA),
    CROWN("Crown", 40, "♛", Material.GOLDEN_HELMET),
    FLOWER("Flower", 50, "❁", Material.POPPY),
    BURST("Burst", 60, "✷", Material.FIRE_CHARGE),
    STAR("Star", 70, "✭", Material.NETHER_STAR),
    SPARKLE("Sparkle", 80, "❂", Material.GLOWSTONE_DUST),
    BLOSSOM("Blossom", 90, "ꕥ", Material.CHERRY_LEAVES),
    LEGEND("Legend", 100, "꧂", Material.DRAGON_EGG);

    public static final PrestigeEmblem[] VALUES = values();

    private final String displayName;
    private final int milestone;
    private final String symbol;
    private final Material icon;

    PrestigeEmblem(String displayName, int milestone, String symbol, Material icon) {
        this.displayName = displayName;
        this.milestone = milestone;
        this.symbol = symbol;
        this.icon = icon;
    }

    /**
     * @return the highest emblem whose milestone has been reached at the given prestige
     */
    public static PrestigeEmblem bestFor(int prestige) {
        PrestigeEmblem best = NONE;
        for (PrestigeEmblem emblem : VALUES) {
            if (emblem.milestone <= prestige) {
                best = emblem;
            }
        }
        return best;
    }

    public boolean isUnlocked(int highestPrestige) {
        return milestone <= highestPrestige;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getMilestone() {
        return milestone;
    }

    public String getSymbol() {
        return symbol;
    }

    public Material getIcon() {
        return icon;
    }
}
