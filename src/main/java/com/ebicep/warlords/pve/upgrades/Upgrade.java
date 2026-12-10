package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.util.bukkit.WordWrap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import javax.annotation.Nullable;

import java.util.List;
import java.util.function.Supplier;

public class Upgrade {

    private String name;
    private String subName;
    private String description;
    /**
     * Builds the colored description from a config template each time it is shown, so its values include bought upgrades.
     * Used instead of {@link #description} when set
     */
    @Nullable
    private Supplier<TextComponent> descriptionSupplier;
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
     * @param description builds the description from a config template, keeps its placeholder colors
     */
    public Upgrade(String name, String subName, Supplier<TextComponent> description, int currencyCost, Runnable onUpgrade) {
        this(name, subName, "", currencyCost, onUpgrade);
        this.descriptionSupplier = description;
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
        if (descriptionSupplier != null) {
            // color each line after wrapping, WordWrap only keeps the style of the innermost components
            return WordWrap.wrap(descriptionSupplier.get(), 150).stream().map(line -> line.color(textColor)).toList();
        }
        return WordWrap.wrap(Component.text(description, textColor), 150);
    }

    public String getDescriptionRaw() {
        return descriptionSupplier == null ? description : PlainTextComponentSerializer.plainText().serialize(descriptionSupplier.get());
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionSupplier = null;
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
