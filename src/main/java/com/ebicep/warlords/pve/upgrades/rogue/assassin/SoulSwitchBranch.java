package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.SoulSwitch;
import com.ebicep.warlords.pve.upgrades.*;

public class SoulSwitchBranch extends AbstractUpgradeBranch<SoulSwitch> {

    @Override
    public void runOnce() {
        ability.getCooldown().setBaseValue(22);
        ability.getEnergyCost().setBaseValue(30);
    }

    public SoulSwitchBranch(AbilityTree abilityTree, SoulSwitch ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setBlindnessTicks(ability.getBlindnessTicks() + 30);
            ability.setDecoyMaxTicksLived(ability.getDecoyMaxTicksLived() + 40);
        });
    }

    @Override
    protected void registerSlots() {
        healingSlot("switchHealing", ability.getHealValues().getSwitchHealing());
        tickDurationSlot("invisibility", UpgradeCategory.DURATION, "+{v}s Invisibility", ability::getInvisTicks, ability::setInvisTicks);
    }
}
