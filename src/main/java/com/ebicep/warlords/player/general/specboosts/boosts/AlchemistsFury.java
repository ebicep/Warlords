package com.ebicep.warlords.player.general.specboosts.boosts;

import com.ebicep.warlords.abilities.SoothingElixir;
import com.ebicep.warlords.abilities.VolatileBrew;
import com.ebicep.warlords.player.general.specboosts.SpecBoostManager;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.List;

public class AlchemistsFury implements SpecBoostManager.SpecBoost<AlchemistsFury> {

    private float soothingElixirCooldownReductionSeconds;
    private float soothingElixirDamageIncreasePercent;
    private float soothingElixirProjectileSpeedIncreasePercent;

    @Override
    public void init() {
        this.soothingElixirCooldownReductionSeconds = getValue("soothingElixirCooldownReductionSeconds", float.class);
        this.soothingElixirDamageIncreasePercent = getValue("soothingElixirDamageIncreasePercent", float.class);
        this.soothingElixirProjectileSpeedIncreasePercent = getValue("soothingElixirProjectileSpeedIncreasePercent", float.class);
    }

    @Override
    public String getConfigFieldName() {
        return "alchemistsFury";
    }

    @Override
    public List<Object> getVariables() {
        return List.of(
                soothingElixirCooldownReductionSeconds,
                soothingElixirDamageIncreasePercent,
                soothingElixirProjectileSpeedIncreasePercent
        );
    }

    @Override
    public SpecBoostManager.Boost create() {
        return new Boost();
    }

    @Override
    public AlchemistsFury get() {
        return this;
    }

    public class Boost implements SpecBoostManager.Boost {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.getAbilitiesMatching(SoothingElixir.class).forEach(soothingElixir -> {
                soothingElixir.getCooldown().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Spec Boost", -soothingElixirCooldownReductionSeconds);
                float projectileSpeedMultiplier = 1 + soothingElixirProjectileSpeedIncreasePercent / 100;
                soothingElixir.setSpeed(soothingElixir.getSpeed() * projectileSpeedMultiplier);
                soothingElixir.setGravity(soothingElixir.getGravity() * projectileSpeedMultiplier);
                soothingElixir.getDamageValues().getElixirDamage().forEachValue(floatModifiable ->
                        floatModifiable.addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Spec Boost", soothingElixirDamageIncreasePercent / 100)
                );
                soothingElixir.getHealValues().getElixirDOTHealing().forEachValue(floatModifiable ->
                        floatModifiable.addModifier(FloatModifiable.ModifierType.OVERRIDING, "Spec Boost", 0)
                );
            });
            warlordsPlayer.getAbilitiesMatching(VolatileBrew.class).forEach(volatileBrew -> {
                volatileBrew.setEarlyActivationEffectivenessReduction(0);
            });
        }

    }

}
