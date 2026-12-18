package com.ebicep.warlords.pve.newitems.setbonus.sets;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractPiercingProjectile;
import com.ebicep.warlords.abilities.internal.HitBox;
import com.ebicep.warlords.abilities.internal.Splash;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.newitems.setbonus.BaseSet;
import com.ebicep.warlords.pve.newitems.setbonus.SetBonus;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.List;

public class Focus extends BaseSet {

    private int maxEnergyReductionPercent;
    private int abilityRangeIncreasePercent;

    @Override
    public void init() {
        super.init();
        this.maxEnergyReductionPercent = getValue("maxEnergyReductionPercent", int.class);
        this.abilityRangeIncreasePercent = getValue("abilityRangeIncreasePercent", int.class);
    }

    @Override
    public String getConfigFieldName() {
        return "focus";
    }

    @Override
    public Bonus create() {
        return new Bonus();
    }

    @Override
    public List<Object> getVariables() {
        return List.of(maxEnergyReductionPercent, abilityRangeIncreasePercent);
    }

    public class Bonus implements SetBonus.Bonus {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            multiply(warlordsPlayer.getEnergy(), 1 - maxEnergyReductionPercent / 100f);
            float rangeMultiplier = 1 + abilityRangeIncreasePercent / 100f;
            for (AbstractAbility ability : warlordsPlayer.getAbilities()) {
                if (ability instanceof AbstractPiercingProjectile<?, ?> projectile) {
                    multiply(projectile.getMaxDistance(), rangeMultiplier);
                }
                if (ability instanceof HitBox hitBox) {
                    multiply(hitBox.getHitBoxRadius(), rangeMultiplier);
                }
                if (ability instanceof Splash splash) {
                    multiply(splash.getSplashRadius(), rangeMultiplier);
                }
            }
        }

        private void multiply(FloatModifiable value, float multiplier) {
            value.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getName(), multiplier);
        }

    }

}
