package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.springframework.data.annotation.Transient;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.UUID;

public class LegendaryGale extends AbstractLegendaryWeapon {

    @Transient
    private float speedPercent;
    @Transient
    private int speedDurationTicks;
    @Transient
    private float knockbackResistancePercent;

    @Transient
    private int energyCostDecrease;
    @Transient
    private float energyCostDecreasePerLevel;
    @Transient
    private int durationSeconds;
    @Transient
    private int durationSecondsPerLevel;

    @Transient
    private LegendaryGaleAbility ability;

    public LegendaryGale() {
    }

    public LegendaryGale(UUID uuid) {
        super(uuid);
    }

    public LegendaryGale(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void cleanup() {
        super.cleanup();
        ability = null;
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        energyCostDecrease = getValue("energyCostDecrease", int.class);
        energyCostDecreasePerLevel = getValue("energyCostDecreasePerLevel", float.class);
        durationSeconds = getValue("durationSeconds", int.class);
        durationSecondsPerLevel = getValue("durationSecondsPerLevel", int.class);
        speedPercent = getValue("speedPercent", float.class);
        speedDurationTicks = getValue("speedDurationTicks", int.class);
        knockbackResistancePercent = getValue("knockbackResistancePercent", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                speedPercent,
                energyCostDecrease + energyCostDecreasePerLevel * titleLevel,
                knockbackResistancePercent,
                durationSeconds + durationSecondsPerLevel * titleLevel,
                ConfigManager.ABILITIES_CONFIG.getValue(List.of("weapon"), "gale.cooldown", float.class)
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.GALE;
    }

    @Override
    public LegendaryGaleAbility getAbility() {
        return ability;
    }

    @Override
    public void resetAbility() {
        ability = new LegendaryGaleAbility(
                energyCostDecrease + energyCostDecreasePerLevel * getTitleLevel(),
                knockbackResistancePercent,
                durationSeconds + durationSecondsPerLevel * getTitleLevel(),
                speedPercent,
                speedDurationTicks
        );
    }

    static class LegendaryGaleAbility extends AbstractAbility {

        private final float abilityEnergyDecrease;
        private final float knockbackResistance;
        private final int duration;
        private final float speed;
        private final int speedTickDuration;

        public LegendaryGaleAbility(float abilityEnergyDecrease, float knockbackResistance, int duration, float speed, int speedTickDuration) {
            super(AbstractAbilityBuilder.create("gale").weapon());
            this.abilityEnergyDecrease = abilityEnergyDecrease;
            this.knockbackResistance = knockbackResistance;
            this.duration = duration;
            this.speed = speed;
            this.speedTickDuration = speedTickDuration;
        }

        @Override
        protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
            wp.addSpeedModifier(wp, name, speed, speedTickDuration);
            List<FloatModifiable.FloatModifier> modifiers = wp
                    .getAbilities()
                    .stream()
                    .map(a -> a.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Gale", -abilityEnergyDecrease))
                    .toList();
            RegularCooldown<LegendaryGale> galeCooldown = new RegularCooldown<>(
                    name,
                    "GALE",
                    LegendaryGale.class,
                    new LegendaryGale(),
                    wp,
                    CooldownTypes.WEAPON,
                    cooldownManager -> {
                    },
                    cooldownManager -> {
                        modifiers.forEach(FloatModifiable.FloatModifier::forceEnd);
                        wp.getSpeed().removeModifier(name);
                    },
                    duration * 20
            );
            wp.addKnockbackModifier(wp, "Gale", -knockbackResistance, galeCooldown);
            wp.getCooldownManager().addCooldown(galeCooldown);
            return true;
        }

        @Override
        public List<Object> getDescriptionVariables() {
            return List.of(speed, abilityEnergyDecrease, knockbackResistance, (float) duration);
        }
    }
}
