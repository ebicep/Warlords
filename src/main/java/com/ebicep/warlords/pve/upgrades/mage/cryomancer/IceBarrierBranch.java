package com.ebicep.warlords.pve.upgrades.mage.cryomancer;

import com.ebicep.warlords.abilities.IceBarrier;
import com.ebicep.warlords.pve.upgrades.*;

public class IceBarrierBranch extends AbstractUpgradeBranch<IceBarrier> {

    public IceBarrierBranch(AbilityTree abilityTree, IceBarrier ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("damageReduction", () -> UpgradeSlot.stat(UpgradeCategory.SHIELD, "+{v}% Damage Reduction", ability::getDamageReductionPercent, ability::setDamageReductionPercent));
        slot("slownessOnMeleeHit", () -> UpgradeSlot.stat(UpgradeCategory.SPEED, "+{v}% Movement Speed Reduction", ability::getSlownessOnMeleeHit, ability::setSlownessOnMeleeHit));
    }
}
