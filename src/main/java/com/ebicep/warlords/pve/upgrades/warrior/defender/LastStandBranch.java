package com.ebicep.warlords.pve.upgrades.warrior.defender;

import com.ebicep.warlords.abilities.LastStand;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.UpgradeCategory;
import com.ebicep.warlords.pve.upgrades.UpgradeSlot;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

/**
 * Trees and master upgrades come from the UPGRADE_TREES config ("lastStand").
 */
public class LastStandBranch extends AbstractUpgradeBranch<LastStand> {

    public LastStandBranch(AbilityTree abilityTree, LastStand ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("selfDamageReduction", () -> UpgradeSlot.modifier(
                UpgradeCategory.SHIELD,
                "+{v}% Damage Reduction",
                ability.getSelfDamageReduction(),
                FloatModifiable.ModifierType.ADDITIVE,
                1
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
}
