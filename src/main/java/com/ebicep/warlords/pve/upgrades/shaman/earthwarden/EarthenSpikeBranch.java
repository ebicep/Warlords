package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.EarthenSpike;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class EarthenSpikeBranch extends AbstractUpgradeBranch<EarthenSpike> {

    public EarthenSpikeBranch(AbilityTree abilityTree, EarthenSpike ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setSpikeHitbox(ability.getSpikeHitbox() + 1.5);
        });
        masterUpgrade2 = masterEffect(() -> {
            Value.RangedValueCritable damage = ability.getDamageValues().getSpikeDamage();
            damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 2);
            damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Master Upgrade Branch", 2);
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("spikeDamage", ability.getDamageValues().getSpikeDamage());
        slot("spikeSpeed", () -> UpgradeSlot.percentStat(UpgradeCategory.SPEED, "+{v}% Spike Speed", ability::getSpeed, ability::setSpeed));
    }
}
