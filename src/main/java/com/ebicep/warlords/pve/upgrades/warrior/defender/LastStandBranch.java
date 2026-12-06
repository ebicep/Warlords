package com.ebicep.warlords.pve.upgrades.warrior.defender;

import com.ebicep.warlords.abilities.LastStand;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.UpgradeCategory;
import com.ebicep.warlords.pve.upgrades.UpgradeSlot;
import org.bson.Document;

import java.util.List;

/**
 * Trees and master upgrades come from the UPGRADE_TREES config ("lastStand").
 * The masters' cooldown, damage reduction and radius changes are config "stats".
 */
public class LastStandBranch extends AbstractUpgradeBranch<LastStand> {

    public LastStandBranch(AbilityTree abilityTree, LastStand ability) {
        super(abilityTree, ability);
    }

    @Override
    public void runOnce() {
        ability.setTeammateDamageReductionPercent(getConfigInt("runOnce.teammateDamageReductionPercent"));
    }

    @Override
    protected void registerSlots() {
        slot("selfDamageReduction", () -> UpgradeSlot.intStat(
                UpgradeCategory.SHIELD,
                "+{v}% Damage Reduction",
                ability::getSelfDamageReduction,
                ability::setSelfDamageReductionPercent
        ));
        slot("teammateDamageReduction", () -> UpgradeSlot.intStat(
                UpgradeCategory.SHIELD,
                "+{v}% Ally Damage Reduction",
                ability::getTeammateDamageReduction,
                ability::setTeammateDamageReductionPercent
        ));
        slot("radius", () -> UpgradeSlot.intStat(
                UpgradeCategory.HITBOX,
                "+{v} Block Radius",
                ability::getRadius,
                ability::setRadius
        ));
    }

    @Override
    protected List<Object> getMasterVariables(String key, Document master) {
        return switch (key) {
            case "master" -> List.of(
                    percentReduction(getMasterStat(master, "cooldown", "multiply")),
                    getMasterStat(master, "selfDamageReduction", "add"),
                    getConfigFloat("master.knockbackReductionPercent")
            );
            case "master2" -> List.of(
                    percentReduction(getMasterStat(master, "cooldown", "multiply")),
                    getMasterStat(master, "teammateDamageReduction", "add"),
                    percentReduction(getConfigFloat("master2.abilityCooldownMultiplier")),
                    getConfigFloat("master2.seismicWaveEnergyCost")
            );
            default -> List.of();
        };
    }

    private static float percentReduction(float multiplier) {
        return Math.round((1 - multiplier) * 1000) / 10f;
    }

    @Override
    protected void onMasterUpgrade(String key, Document master) {
        switch (key) {
            case "master" -> ability.setKnockbackReductionPercent(getConfigFloat("master.knockbackReductionPercent"));
            case "master2" -> {
                ability.setEnduringCooldownMultiplier(getConfigFloat("master2.abilityCooldownMultiplier"));
                ability.setEnduringSeismicWaveEnergyCost(getConfigFloat("master2.seismicWaveEnergyCost"));
            }
        }
    }
}
