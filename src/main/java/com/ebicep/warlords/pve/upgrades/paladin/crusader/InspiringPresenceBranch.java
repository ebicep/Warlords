package com.ebicep.warlords.pve.upgrades.paladin.crusader;

import com.ebicep.warlords.abilities.InspiringPresence;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public class InspiringPresenceBranch extends AbstractUpgradeBranch<InspiringPresence> {

    int energyPerSecond = ability.getEnergyPerSecond();

    public InspiringPresenceBranch(AbilityTree abilityTree, InspiringPresence ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Transcendent Presence", 0.9f);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Resilient Presence", 0.8f);
            ability.setSpeedBuff(ability.getSpeedBuff() + 25);
            abilityTree.getWarlordsPlayer().getSpec().setDamageResistance(abilityTree.getWarlordsPlayer().getSpec().getDamageResistance() + 10);
        });
    }

    @Override
    protected void registerSlots() {
        slot("energyPerSecond", () -> UpgradeSlot.intStat(UpgradeCategory.ENERGIZE, "+{v} Energy per Second", ability::getEnergyPerSecond, ability::setEnergyPerSecond));
    }
}
