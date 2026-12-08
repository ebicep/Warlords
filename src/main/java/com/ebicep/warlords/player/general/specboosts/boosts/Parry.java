package com.ebicep.warlords.player.general.specboosts.boosts;

import com.ebicep.warlords.abilities.ConsecrateCrusader;
import com.ebicep.warlords.abilities.CrusadersStrike;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.player.general.specboosts.SpecBoostManager;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.TextComponent;

import java.util.List;

public class Parry implements SpecBoostManager.SpecBoost<Parry> {

    private int maxAbilityCharges;
    private int crusaderStrikeEnergyIncrease;

    @Override
    public void init() {
        this.maxAbilityCharges = getValue("maxAbilityCharges", int.class);
        this.crusaderStrikeEnergyIncrease = getValue("crusaderStrikeEnergyIncrease", int.class);
    }

    @Override
    public String getConfigFieldName() {
        return "parry";
    }

    @Override
    public TextComponent getDescription() {
        return appendAbility(getTextDescription(), new com.ebicep.warlords.abilities.Parry());
    }

    @Override
    public List<Object> getVariables() {
        return List.of(maxAbilityCharges, crusaderStrikeEnergyIncrease);
    }

    @Override
    public SpecBoostManager.Boost create() {
        return new Boost();
    }

    @Override
    public Parry get() {
        return this;
    }

    public class Boost implements SpecBoostManager.Boost {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.getAbilitiesMatching(CrusadersStrike.class).forEach(crusadersStrike -> {
                crusadersStrike.getEnergyGiven().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Spec Boost", crusaderStrikeEnergyIncrease);
            });
            List<AbstractAbility> abilities = warlordsPlayer.getAbilities();
            for (int i = 0; i < abilities.size(); i++) {
                AbstractAbility ability = abilities.get(i);
                if (ability instanceof ConsecrateCrusader) {
                    com.ebicep.warlords.abilities.Parry parry = new com.ebicep.warlords.abilities.Parry();
                    parry.setMaxCharges(maxAbilityCharges);
                    parry.init(parry.getBuilder());
                    parry.setCurrentCooldown(1);
                    abilities.set(i, parry);
                }
            }
            warlordsPlayer.resetAbilityTree();
        }

    }

}
