package com.ebicep.warlords.player.general.specboosts.boosts;

import com.ebicep.warlords.abilities.HealingRain;
import com.ebicep.warlords.abilities.WaterBolt;
import com.ebicep.warlords.abilities.WaterBreath;
import com.ebicep.warlords.player.general.specboosts.SpecBoostManager;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.List;

public class Downpour implements SpecBoostManager.SpecBoost<Downpour> {

    private float waterBoltSpeedIncreasePercent;
    private float waterBoltHitboxIncreaseBlocks;
    private float waterBreathKnockbackIncrease;
    private int healingRainMaxCharges;
    private float healingRainCooldownReductionPercent;
    private float healingRainDurationDecreasePercent;
    private float healingRainRadiusDecreaseBlocks;

    @Override
    public void init() {
        this.waterBoltSpeedIncreasePercent = getValue("waterBoltSpeedIncreasePercent", float.class);
        this.waterBoltHitboxIncreaseBlocks = getValue("waterBoltHitboxIncreaseBlocks", float.class);
        this.waterBreathKnockbackIncrease = getValue("waterBreathKnockbackIncreasePercent", float.class);
        this.healingRainMaxCharges = getValue("healingRainMaxCharges", int.class);
        this.healingRainCooldownReductionPercent = getValue("healingRainCooldownReductionPercent", float.class);
        this.healingRainDurationDecreasePercent = getValue("healingRainDurationDecreasePercent", float.class);
        this.healingRainRadiusDecreaseBlocks = getValue("healingRainRadiusDecreaseBlocks", float.class);
    }

    @Override
    public String getConfigFieldName() {
        return "downpour";
    }

    @Override
    public List<Object> getVariables() {
        return List.of(
                waterBoltSpeedIncreasePercent,
                waterBoltHitboxIncreaseBlocks,
                healingRainMaxCharges,
                healingRainCooldownReductionPercent,
                healingRainDurationDecreasePercent,
                healingRainRadiusDecreaseBlocks
        );
    }

    @Override
    public SpecBoostManager.Boost create() {
        return new Boost();
    }

    @Override
    public Downpour get() {
        return this;
    }

    public class Boost implements SpecBoostManager.Boost {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.getAbilitiesMatching(WaterBolt.class).forEach(waterBolt -> {
                waterBolt.getProjectileSpeed().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Spec Boost", (waterBoltSpeedIncreasePercent + 100) / 100);
                waterBolt.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Spec Boost", waterBoltHitboxIncreaseBlocks);
                waterBolt.setMaxFullDistance((int) waterBolt.getMaxDistance().getCalculatedValue());
            });
            warlordsPlayer.getAbilitiesMatching(WaterBreath.class).forEach(waterBreath -> {
                waterBreath.setVelocity(waterBreath.getVelocity() + waterBreathKnockbackIncrease);
            });
            warlordsPlayer.getAbilitiesMatching(HealingRain.class).forEach(healingRain -> {
                healingRain.setMaxCharges(healingRainMaxCharges);
                healingRain.setCurrentCharges(healingRainMaxCharges);
                healingRain.getCooldown().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "Spec Boost", -healingRainCooldownReductionPercent / 100);
                healingRain.getHealValues().getRainHealing().critChance().addModifier(FloatModifiable.ModifierType.OVERRIDING, "Spec Boost", 100);
                healingRain.getTickDuration().setBaseValue(Math.round(healingRain.getTickDuration().getBaseValue() * (1 - healingRainDurationDecreasePercent / 100)));
                healingRain.getHitBoxRadius().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Spec Boost", -healingRainRadiusDecreaseBlocks);
            });
        }

    }

}
