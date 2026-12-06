package com.ebicep.warlords.pve.upgrades.warrior;

import com.ebicep.warlords.abilities.internal.AbstractSeismicWave;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public abstract class AbstractSeismicWaveBranch extends AbstractUpgradeBranch<AbstractSeismicWave> {

    public AbstractSeismicWaveBranch(AbilityTree abilityTree, AbstractSeismicWave ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setWaveLength((int) (ability.getWaveLength() * 2.5f));
            ability.setWaveWidth((int) (ability.getWaveWidth() * 2.5f));
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("waveDamage", ability.getWaveDamage());
    }
}
