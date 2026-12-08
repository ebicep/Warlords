package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.EarthenSpike;
import com.ebicep.warlords.pve.upgrades.*;

public class EarthenSpikeBranch extends AbstractUpgradeBranch<EarthenSpike> {

    public EarthenSpikeBranch(AbilityTree abilityTree, EarthenSpike ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("spikeDamage", ability.getDamageValues().getSpikeDamage());
        slot("spikeSpeed", UpgradeCategory.SPEED, "{v}% Spike Speed", () -> UpgradeSlot.percentStat(ability::getSpeed, ability::setSpeed));
        statSlot("spikeHitboxRadius", () -> (float) ability.getSpikeHitbox(), value -> ability.setSpikeHitbox(value));
    }
}
