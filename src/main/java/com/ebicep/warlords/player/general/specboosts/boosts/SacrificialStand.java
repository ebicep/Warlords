package com.ebicep.warlords.player.general.specboosts.boosts;

import com.ebicep.warlords.abilities.LastStand;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.player.general.specboosts.SpecBoostManager;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import net.kyori.adventure.text.TextComponent;

import java.util.List;

public class SacrificialStand implements SpecBoostManager.SpecBoost<SacrificialStand> {

    @Override
    public void init() {
    }

    @Override
    public String getConfigFieldName() {
        return "sacrificialStand";
    }

    @Override
    public TextComponent getDescription() {
        return appendAbility(getTextDescription(), new com.ebicep.warlords.abilities.SacrificialStand());
    }

    @Override
    public List<Object> getVariables() {
        return List.of();
    }

    @Override
    public SpecBoostManager.Boost create() {
        return new Boost();
    }

    @Override
    public SacrificialStand get() {
        return this;
    }

    public class Boost implements SpecBoostManager.Boost {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            List<AbstractAbility> abilities = warlordsPlayer.getAbilities();
            for (int i = 0; i < abilities.size(); i++) {
                AbstractAbility ability = abilities.get(i);
                if (ability instanceof LastStand) {
                    com.ebicep.warlords.abilities.SacrificialStand sacrificialStand = new com.ebicep.warlords.abilities.SacrificialStand();
                    sacrificialStand.init(sacrificialStand.getBuilder());
                    abilities.set(i, sacrificialStand);
                }
            }
            warlordsPlayer.resetAbilityTree();
        }

    }

}
