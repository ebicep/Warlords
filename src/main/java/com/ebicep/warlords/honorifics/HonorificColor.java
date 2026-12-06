package com.ebicep.warlords.honorifics;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;

import javax.annotation.Nullable;

public enum HonorificColor {

    AQUA("Aqua", TextColor.color(85, 255, 255), Material.BLUE_BANNER, false),
    YELLOW("Yellow", TextColor.color(255, 255, 50), Material.YELLOW_BANNER, false),
    RED("Red", TextColor.color(255, 85, 85), Material.RED_BANNER, false),
    GREEN("Green", TextColor.color(85, 255, 85), Material.GREEN_BANNER, false),
    BLUE("Blue", TextColor.color(85, 85, 255), Material.LIGHT_BLUE_BANNER, false),
    LIGHT_PURPLE("Light Purple", TextColor.color(255, 85, 255), Material.PURPLE_BANNER, false),
    WHITE("White", TextColor.color(255, 255, 255), Material.WHITE_BANNER, false),
    DARK_PURPLE("Dark Purple", TextColor.color(150, 0, 170), Material.CRYING_OBSIDIAN, true),
    GOLD("Gold", TextColor.color(255, 170, 0), Material.GOLD_INGOT, true),
    DARK_RED("Dark Red", TextColor.color(125, 35, 35), Material.NETHER_WART_BLOCK, true),
    BLACK("Black", TextColor.color(25, 25, 25), Material.OBSIDIAN, true),
    GRAY("Gray", TextColor.color(170, 170, 170), Material.GRAY_BANNER, true),
    PINK("Pink", TextColor.color(255, 160, 200), Material.PINK_BANNER, true),
    SILVER_FADE("Silver Fade", TextColor.color(255, 255, 255), TextColor.color(85, 85, 85), Material.LIGHT_GRAY_BANNER, true),
    RED_FADE("Red Fade", TextColor.color(255, 85, 85), TextColor.color(110, 0, 0), Material.REDSTONE, true),
    BLUE_FADE("Blue Fade", TextColor.color(85, 200, 255), TextColor.color(0, 0, 140), Material.LAPIS_LAZULI, true)

    ;

    public static final HonorificColor[] VALUES = values();

    private final String displayName;
    private final TextColor textColor;
    /**
     * Non-null for gradient colors: text fades from {@link #textColor} (left) to this (right).
     */
    @Nullable
    private final TextColor endColor;
    private final Material icon;
    private final boolean patreonExclusive;

    HonorificColor(String displayName, TextColor textColor, Material icon, boolean patreonExclusive) {
        this(displayName, textColor, null, icon, patreonExclusive);
    }

    HonorificColor(String displayName, TextColor textColor, @Nullable TextColor endColor, Material icon, boolean patreonExclusive) {
        this.displayName = displayName;
        this.textColor = textColor;
        this.endColor = endColor;
        this.icon = icon;
        this.patreonExclusive = patreonExclusive;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * For gradient colors this is the starting (leftmost) color.
     */
    public TextColor getTextColor() {
        return textColor;
    }

    public boolean isGradient() {
        return endColor != null;
    }

    /**
     * Color of the character at {@code index} in text of {@code length} characters.
     */
    public TextColor colorAt(int index, int length) {
        if (endColor == null || length <= 1) {
            return textColor;
        }
        return TextColor.lerp((float) index / (length - 1), textColor, endColor);
    }

    /**
     * Renders text in this color with no font styling.
     */
    public Component render(String text) {
        return HonorificFont.STANDARD.createComponent(text, this);
    }

    public Material getIcon() {
        return icon;
    }

    public boolean isPatreonExclusive() {
        return patreonExclusive;
    }

    public HonorificCost getCost() {
        return HonorificShopCosts.getColorCost(this);
    }
}
