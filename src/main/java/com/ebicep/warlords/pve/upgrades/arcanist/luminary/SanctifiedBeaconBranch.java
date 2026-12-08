package com.ebicep.warlords.pve.upgrades.arcanist.luminary;

import com.ebicep.warlords.abilities.SanctifiedBeacon;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class SanctifiedBeaconBranch extends AbstractUpgradeBranch<SanctifiedBeacon> {

    public SanctifiedBeaconBranch(AbilityTree abilityTree, SanctifiedBeacon ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        intStatSlot("hexIntervalTicks", ability::getHexIntervalTicks, ability::setHexIntervalTicks);
        statSlot("damageReductionPve", ability::getDamageReductionPve, ability::setDamageReductionPve);
    }
}
