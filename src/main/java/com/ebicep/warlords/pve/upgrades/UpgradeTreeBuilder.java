package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.events.player.ingame.pve.WarlordsUpgradeTreeBuilderAddUpgradeEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.java.NumberFormat;
import com.ebicep.warlords.util.java.RomanNumber;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Bukkit;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Collects the slots of a tree's tiers and turns each tier into one {@link Upgrade}.
 */
public class UpgradeTreeBuilder {

    public static UpgradeTreeBuilder create(AbilityTree abilityTree, AbstractUpgradeBranch<?> upgradeBranch) {
        return new UpgradeTreeBuilder(abilityTree.getWarlordsPlayer(), upgradeBranch);
    }

    private final AbstractUpgradeBranch<?> upgradeBranch;
    private final WarlordsEntity warlordsEntity;
    private final SortedMap<Integer, List<TierEntry>> tiers = new TreeMap<>();

    public UpgradeTreeBuilder(WarlordsEntity warlordsEntity, AbstractUpgradeBranch<?> upgradeBranch) {
        this.upgradeBranch = upgradeBranch;
        this.warlordsEntity = warlordsEntity;
    }

    /**
     * @param category tier name, null to take it from the next slot in the same tier
     * @param line     tier description with {v}, {+v} or {-v} for the total, null to hide it
     * @param total    the total for that tier, so it is never scaled by level
     * @param flat     part of the total that upgrade effectiveness bonuses don't scale
     */
    public UpgradeTreeBuilder addTierUpgrade(UpgradeSlot slot, @Nullable UpgradeCategory category, @Nullable String line, float total, float flat, int tier) {
        FloatModifiable modifiable = new FloatModifiable(total - flat);
        if (warlordsEntity.getGame() != null) {
            Bukkit.getPluginManager().callEvent(new WarlordsUpgradeTreeBuilderAddUpgradeEvent(warlordsEntity, this, modifiable));
        }
        modifiable.refresh();
        tiers.computeIfAbsent(tier, k -> new ArrayList<>()).add(new TierEntry(slot, category, line, flat + modifiable.getCalculatedValue()));
        return this;
    }

    /**
     * Adds tiers in level order, whatever order they were added in.
     *
     * @param tierCost cost per tier: 5000 costs 5000, 10000, 15000, 20000
     */
    public void addTo(List<Upgrade> upgrades, int tierCost) {
        tiers.forEach((tier, entries) -> upgrades.add(new Upgrade(
                getTierName(tier, entries),
                String.join("\n", entries.stream().map(TierEntry::getDescription).filter(Objects::nonNull).toList()),
                tierCost * tier,
                () -> entries.forEach(entry -> entry.slot.applyTotal(entry.total))
        )));
    }

    private String getTierName(int tier, List<TierEntry> entries) {
        for (TierEntry entry : entries) {
            if (entry.category != null) {
                return entry.category.name + " - Tier " + RomanNumber.toRoman(tier);
            }
        }
        ChatUtils.MessageType.WARLORDS.sendErrorMessage("Upgrade tree " + upgradeBranch.getConfigKey() + ": no name for tier " + tier);
        return "ERROR";
    }

    public AbstractUpgradeBranch<?> getUpgradeBranch() {
        return upgradeBranch;
    }

    record TierEntry(UpgradeSlot slot, @Nullable UpgradeCategory category, @Nullable String line, float total) {
        @Nullable
        String getDescription() {
            return line == null ? null : line.replace("{v}", NumberFormat.formatOptionalHundredths(total))
                                             .replace("{+v}", formatSigned(total))
                                             .replace("{-v}", formatSigned(-total));
        }

        private static String formatSigned(float value) {
            return (value > 0 ? "+" : "") + NumberFormat.formatOptionalHundredths(value);
        }
    }
}
