package com.ebicep.warlords.pve.upgrades.rogue.apothecary;

import com.ebicep.warlords.abilities.DrainingMiasma;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.Upgrade;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class DrainingMiasmaBranch extends AbstractUpgradeBranch<DrainingMiasma> {

    public DrainingMiasmaBranch(AbilityTree abilityTree, DrainingMiasma ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() * 4);
            ability.setLeechTickDuration(ability.getLeechTickDuration() * 4);
            ability.getRadius().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Master Upgrade Branch", 4f);

            ability.setMaxHealthDamage((int) (ability.getMaxHealthDamage() * 0.25f));
            Value.SetValue damage = ability.getDamageValues().getMiasmaDamage();
            damage.value().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", -.75f);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() * 4);
            ability.setLeechTickDuration(ability.getLeechTickDuration() * 4);
            ability.getRadius().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Master Upgrade Branch", 4f);

            ability.setMaxHealthDamage((int) (ability.getMaxHealthDamage() * 0.5f));
            Value.SetValue damage = ability.getDamageValues().getMiasmaDamage();
            damage.value().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", -.5f);
        });
    }
}
