package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.util.bukkit.WordWrap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import javax.annotation.Nullable;

import java.util.List;

public class Upgrade {

    private String name;
    private String subName;
    private String description;
    /**
     * Colored description built from a config template, used instead of {@link #description} when set
     */
    @Nullable
    private TextComponent descriptionComponent;
    private int currencyCost;
    private Runnable onUpgrade;
    private boolean isUnlocked = false;

    /**
     * @param name name of the upgrade.
     * @param description description of the upgrade.
     * @param currencyCost how much does the upgrade cost to unlock.
     * @param onUpgrade runnable to execute when the upgrade is unlocked.
     */
    public Upgrade(String name, String description, int currencyCost, Runnable onUpgrade) {
        this.name = name;
        this.description = description;
        this.currencyCost = currencyCost;
        this.onUpgrade = onUpgrade;
    }

    /**
     * @param name name of the master upgrade.
     * @param subName sub name of the master upgrade (e.g. old ability name) should always include "Master Upgrade"
     * @param description description of the upgrade.
     * @param currencyCost how much does the upgrade cost to unlock.
     * @param onUpgrade runnable to execute when the upgrade is unlocked.
     */
    public Upgrade(String name, String subName, String description, int currencyCost, Runnable onUpgrade) {
        this.name = name;
        this.subName = subName;
        this.description = description;
        this.currencyCost = currencyCost;
        this.onUpgrade = onUpgrade;
    }

    /**
     * @param description description built from a config template, keeps its placeholder colors
     */
    public Upgrade(String name, String subName, TextComponent description, int currencyCost, Runnable onUpgrade) {
        this(name, subName, PlainTextComponentSerializer.plainText().serialize(description), currencyCost, onUpgrade);
        this.descriptionComponent = description;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Component> getDescription() {
        return getDescription(NamedTextColor.GRAY);
    }

    public List<Component> getDescription(NamedTextColor textColor) {
        if (descriptionComponent != null) {
            return WordWrap.wrap(descriptionComponent.color(textColor), 150);
        }
        return WordWrap.wrap(Component.text(description, textColor), 150);
    }

    public String getDescriptionRaw() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionComponent = null;
    }

    public boolean isUnlocked() {
        return isUnlocked;
    }

    public void setUnlocked(boolean unlocked) {
        isUnlocked = unlocked;
    }

    public int getCurrencyCost() {
        return currencyCost;
    }

    public void setCurrencyCost(int currencyCost) {
        this.currencyCost = currencyCost;
    }

    public String getSubName() {
        return subName;
    }

    public void setSubName(String subName) {
        this.subName = subName;
    }

    public Runnable getOnUpgrade() {
        return onUpgrade;
    }

    public void setOnUpgrade(Runnable onUpgrade) {
        this.onUpgrade = onUpgrade;
    }
}
