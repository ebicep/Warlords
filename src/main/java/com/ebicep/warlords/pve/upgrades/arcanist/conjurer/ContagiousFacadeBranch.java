package com.ebicep.warlords.pve.upgrades.arcanist.conjurer;

import com.ebicep.warlords.abilities.ContagiousFacade;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class ContagiousFacadeBranch extends AbstractUpgradeBranch<ContagiousFacade> {

    @Override
    public void runOnce() {
        ability.setStacksGranted(3);
    }
    public ContagiousFacadeBranch(AbilityTree abilityTree, ContagiousFacade ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Corrosive Facade", 0.8f);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Polluting Guise", 0.8f);
            ability.getDamageAbsorption().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Polluting Guise", 20f);
        });
    }

    @Override
    protected void registerSlots() {
        tickDurationSlot("shieldDuration", UpgradeCategory.DURATION, "+{v}s Shield Duration", ability::getShieldTickDuration, ability::setShieldTickDuration);
        slot("damageAbsorption", () -> UpgradeSlot.modifier(UpgradeCategory.DAMAGE, "+{v}% Absorb Damage", ability.getDamageAbsorption(), FloatModifiable.ModifierType.ADDITIVE, 1));
    }
}
