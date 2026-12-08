package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.SoulSwitch;
import com.ebicep.warlords.pve.upgrades.*;

public class SoulSwitchBranch extends AbstractUpgradeBranch<SoulSwitch> {

    public SoulSwitchBranch(AbilityTree abilityTree, SoulSwitch ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        healingSlot("switchHealing", ability.getHealValues().getSwitchHealing());
        tickDurationSlot("invisibilityDuration", UpgradeCategory.DURATION, "{v}s Invisibility", ability::getInvisTicks, ability::setInvisTicks);
        intStatSlot("blindnessTicks", ability::getBlindnessTicks, ability::setBlindnessTicks);
        intStatSlot("decoyTicks", ability::getDecoyMaxTicksLived, ability::setDecoyMaxTicksLived);
    }
}
