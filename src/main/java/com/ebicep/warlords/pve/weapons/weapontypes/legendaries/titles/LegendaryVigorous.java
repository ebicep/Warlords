package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.springframework.data.annotation.Transient;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.UUID;

public class LegendaryVigorous extends AbstractLegendaryWeapon {

    @Transient
    private int energyPerSecondGain;
    @Transient
    private int energyPerSecondGainPerLevel;
    @Transient
    private int durationSeconds;
    @Transient
    private int durationSecondsPerLevel;

    @Transient
    private LegendaryVigorousAbility ability;

    public LegendaryVigorous() {
    }

    public LegendaryVigorous(UUID uuid) {
        super(uuid);
    }

    public LegendaryVigorous(AbstractLegendaryWeapon legendaryWeapon) {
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
        energyPerSecondGain = getValue("energyPerSecondGain", int.class);
        energyPerSecondGainPerLevel = getValue("energyPerSecondGainPerLevel", int.class);
        durationSeconds = getValue("durationSeconds", int.class);
        durationSecondsPerLevel = getValue("durationSecondsPerLevel", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                energyPerSecondGain + energyPerSecondGainPerLevel * titleLevel,
                durationSeconds + durationSecondsPerLevel * titleLevel,
                ConfigManager.ABILITIES_CONFIG.getValue(List.of("weapon"), "vigorous.cooldown", float.class)
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.VIGOROUS;
    }

    @Override
    public void resetAbility() {
        ability = new LegendaryVigorousAbility(energyPerSecondGain + energyPerSecondGainPerLevel * getTitleLevel(), durationSeconds + durationSecondsPerLevel * getTitleLevel());
    }

    @Override
    public LegendaryVigorousAbility getAbility() {
        return ability;
    }

    static class LegendaryVigorousAbility extends AbstractAbility {

        private final float energyPerSecond;
        private final int duration;

        public LegendaryVigorousAbility(float energyPerSecond, int duration) {
            super(AbstractAbilityBuilder.create("vigorous").weapon());
            this.energyPerSecond = energyPerSecond;
            this.duration = duration;
        }

        @Override
        protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
            wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                    name,
                    "VIGOR",
                    LegendaryVigorous.class,
                    null,
                    wp,
                    CooldownTypes.ABILITY,
                    cooldownManager -> {
                    },
                    duration * 20
            ).addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> energyGainPerTick.addModifier(FloatModifiable.ModifierType.ADDITIVE, name, energyPerSecond / 20f)));
            return true;
        }

        @Override
        public List<Object> getDescriptionVariables() {
            return List.of(energyPerSecond, (float) duration);
        }
    }
}

