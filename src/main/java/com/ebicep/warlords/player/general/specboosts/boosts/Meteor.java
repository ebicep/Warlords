package com.ebicep.warlords.player.general.specboosts.boosts;

import com.ebicep.warlords.abilities.Fireball;
import com.ebicep.warlords.player.general.specboosts.SpecBoostManager;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.List;

public class Meteor implements SpecBoostManager.SpecBoost<Meteor> {

    private float damageIncrease;

    @Override
    public void init() {
        this.damageIncrease = getValue("damageIncreasePercent", float.class);
    }

    @Override
    public String getConfigFieldName() {
        return "meteor";
    }

    @Override
    public List<Object> getVariables() {
        return List.of(damageIncrease);
    }

    @Override
    public SpecBoostManager.Boost create() {
        return new Boost();
    }

    @Override
    public Meteor get() {
        return this;
    }

    public class Boost implements SpecBoostManager.Boost {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.getAbilitiesMatching(Fireball.class).forEach(fireball ->
                    fireball.getDamageValues()
                            .getFireballDamage()
                            .forEachValue(floatModifiable -> floatModifiable.addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                                    "Spec Boost", damageIncrease / 100
                            ))
            );
        }

    }

}
