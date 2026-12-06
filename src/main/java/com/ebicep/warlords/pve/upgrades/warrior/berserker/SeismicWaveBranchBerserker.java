package com.ebicep.warlords.pve.upgrades.warrior.berserker;

import com.ebicep.warlords.abilities.internal.AbstractSeismicWave;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.warrior.AbstractSeismicWaveBranch;

public class SeismicWaveBranchBerserker extends AbstractSeismicWaveBranch {

    public SeismicWaveBranchBerserker(AbilityTree abilityTree, AbstractSeismicWave ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.setWaveLength((int) (ability.getWaveLength() * 2.5f));
            ability.setWaveWidth((int) (ability.getWaveWidth() * 2.5f));
            ability.setVelocity(ability.getVelocity() * 0.6f);
        });
    }
}
