package com.ebicep.warlords.pve.upgrades.warrior.defender;

import com.ebicep.warlords.abilities.Intervene;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;

public class InterveneBranch extends AbstractUpgradeBranch<Intervene> {

    float maxDamagePrevented = ability.getMaxDamagePrevented();

    @Override
    public void runOnce() {
        ability.setMaxTargets(2);
    }

    public InterveneBranch(AbilityTree abilityTree, Intervene ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            ability.setDamageReduction(ability.getDamageReduction() - 35);
            ability.setMaxDamagePrevented(10000000);
            ability.setRadius(300);
            ability.setBreakRadius(300);
            ability.setMaxTargets(ability.getMaxTargets() + 2);
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.setMaxDamagePrevented(10000000);
            ability.setRadius(300);
            ability.setBreakRadius(300);
            ability.setMaxTargets(ability.getMaxTargets() + 1);
        });
    }
}
