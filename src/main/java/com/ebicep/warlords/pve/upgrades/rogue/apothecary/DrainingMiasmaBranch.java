package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.DrainingMiasma;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class DrainingMiasmaBranch extends AbstractUpgradeBranch<DrainingMiasma> {

    public DrainingMiasmaBranch(AbilityTree abilityTree, DrainingMiasma ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("miasmaDamage", ability.getDamageValues().getMiasmaDamage());
        intStatSlot("maxHealthDamage", () -> (int) ability.getMaxHealthDamage(), ability::setMaxHealthDamage);
        intStatSlot("leechDurationTicks", ability::getLeechTickDuration, ability::setLeechTickDuration);
        addSlot("radius", ability.getRadius());
    }
}
