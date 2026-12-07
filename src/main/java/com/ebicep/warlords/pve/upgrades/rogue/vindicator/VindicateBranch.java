package com.ebicep.warlords.pve.upgrades.rogue.vindicator;

import com.ebicep.warlords.abilities.Vindicate;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class VindicateBranch extends AbstractUpgradeBranch<Vindicate> {

    public VindicateBranch(AbilityTree abilityTree, Vindicate ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("damageReduction", () -> UpgradeSlot.stat(UpgradeCategory.SHIELD, "+{v}% Damage Reduction", ability::getVindicateDamageReduction, ability::setVindicateDamageReduction));
        tickDurationSlot("damageReductionDuration", UpgradeCategory.DURATION, "+{v}s Damage Reduction Duration", ability::getDamageReductionTickDuration, ability::setDamageReductionTickDuration);
        slot("vindDuration", () -> UpgradeSlot.modifier(null, null, ability.getTickDuration(), FloatModifiable.ModifierType.ADDITIVE, 20));
    }
}
