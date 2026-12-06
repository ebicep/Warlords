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
        slot("spikeSpeed", () -> UpgradeSlot.percentStat(UpgradeCategory.SPEED, "+{v}% Spike Speed", ability::getSpeed, ability::setSpeed));
        statSlot("spikeHitbox", () -> (float) ability.getSpikeHitbox(), value -> ability.setSpikeHitbox(value));
        variable("ruptureDamage", () -> ability.getDamageValues().getSpikeDamage());
    }
}
