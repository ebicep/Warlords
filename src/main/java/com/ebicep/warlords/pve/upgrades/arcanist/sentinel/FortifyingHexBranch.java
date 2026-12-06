package com.ebicep.warlords.pve.upgrades.arcanist.sentinel;

import com.ebicep.warlords.abilities.FortifyingHex;
import com.ebicep.warlords.pve.upgrades.*;

public class FortifyingHexBranch extends AbstractUpgradeBranch<FortifyingHex> {

    public FortifyingHexBranch(AbilityTree abilityTree, FortifyingHex ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("hexDamage", ability.getDamageValues().getHexDamage());
        projectileSpeedSlot(ability.getProjectileSpeed());
        intStatSlot("maxEnemiesHit", ability::getMaxEnemiesHit, ability::setMaxEnemiesHit);
        intStatSlot("maxAlliesHit", ability::getMaxAlliesHit, ability::setMaxAlliesHit);
        addSlot("damageReduction", ability.getDamageReduction());
    }
}
