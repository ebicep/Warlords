package com.ebicep.warlords.pve.upgrades.paladin.protector;

import com.ebicep.warlords.abilities.HolyRadianceProtector;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class HolyRadianceBranchProtector extends AbstractUpgradeBranch<HolyRadianceProtector> {

    float markHealing = ability.getMarkBonusHealing();

    public HolyRadianceBranchProtector(AbilityTree abilityTree, HolyRadianceProtector ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setMarkDuration(ability.getMarkDuration() + 2);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getMarkRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 12);
        });
    }

    @Override
    protected void registerSlots() {
        healingSlot("radianceHealing", ability.getRadianceHealing());
        slot("markHealing", () -> UpgradeSlot.stat(UpgradeCategory.DAMAGE, "+{v}% Mark Healing Bonus", ability::getMarkBonusHealing, ability::setMarkBonusHealing));
    }
}
