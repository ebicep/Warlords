package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.OrangeAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.pve.WarlordsApplyBurnEffectEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.mobs.events.boltarobonanza.EventBoltaroShadow;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.mage.pyromancer.InfernoBranch;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.*;

public class Inferno extends AbstractAbility implements OrangeAbilityIcon, Duration, AbilityStats<Inferno, Inferno.InfernoStats> {

    private final InfernoStats stats = new InfernoStats();
    private int tickDuration = 360;
    private int critChanceIncrease = 30;
    private int critMultiplierIncrease = 30;
    private FloatModifiable masterFireballEnergyReduction;
    private FloatModifiable masterDamagePerHitPercent;
    private FloatModifiable masterMaxDamagePercent;
    private FloatModifiable masterBurnIntervalTicks;
    private FloatModifiable master2DamagePercent;
    private FloatModifiable master2IgniteDamageMultiplier;
    private FloatModifiable master2KillEnergy;
    private FloatModifiable master2ShadowKillEnergy;

    public Inferno() {
        super(AbstractAbilityBuilder.create("inferno").pvp());
    }

    public Inferno(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.tickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("tickDuration"), int.class);
        this.critChanceIncrease = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("critChanceIncrease"), int.class);
        this.critMultiplierIncrease = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("critMultiplierIncrease"), int.class);
        this.masterFireballEnergyReduction = loadUpgradeValue("master.fireballEnergyReduction");
        this.masterDamagePerHitPercent = loadUpgradeValue("master.damagePerHitPercent");
        this.masterMaxDamagePercent = loadUpgradeValue("master.maxDamagePercent");
        this.masterBurnIntervalTicks = loadUpgradeValue("master.burnIntervalTicks");
        this.master2DamagePercent = loadUpgradeValue("master2.damagePercent");
        this.master2IgniteDamageMultiplier = loadUpgradeValue("master2.igniteDamageMultiplier");
        this.master2KillEnergy = loadUpgradeValue("master2.killEnergy");
        this.master2ShadowKillEnergy = loadUpgradeValue("master2.shadowKillEnergy");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), "mage.inferno.activation", 2, 1);
        List<FloatModifiable.FloatModifier> modifiers;
        if (pveMasterUpgrade) {
            wp.getCooldownManager().removeCooldown(Inferno.class, false);
            modifiers = wp.getAbilitiesMatching(Fireball.class).stream().map(ability -> ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE,
                    name + " Master", -masterFireballEnergyReduction.getCalculatedValue()
            )).toList();
        } else {
            modifiers = Collections.emptyList();
        }
        final Map<WarlordsEntity, Integer> hitCount = new HashMap<>();
        wp.getCooldownManager().addCooldown(new RegularCooldown<>(name, "INFR", Inferno.class, null, wp, CooldownTypes.ABILITY, cooldownManager -> {
        }, cooldownManager -> {
            modifiers.forEach(FloatModifiable.FloatModifier::forceEnd);
        }, tickDuration, Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
            if (ticksElapsed % 3 == 0) {
                Location loc = wp.getLocation().add(0, 1.2, 0);
                EffectUtils.displayParticle(Particle.DRIPPING_LAVA, loc, 1, 0.5, 0.3, 0.5, 0.4);
                EffectUtils.displayParticle(Particle.FLAME, loc, 1, 0.5, 0.3, 0.5, 0.0001);
                EffectUtils.displayParticle(Particle.CRIT, loc, 1, 0.5, 0.3, 0.5, 0.0001);
            }
        })
        ) {

            @Override
            protected Listener getListener() {
                return new Listener() {

                    @EventHandler
                    public void onWarlordsApplyBurnEffect(WarlordsApplyBurnEffectEvent event) {
                        if (pveMasterUpgrade) {
                            event.setTickPeriod(Math.max(1, masterBurnIntervalTicks.getRoundedValue()));
                        }
                    }
                };
            }

            @Override
            public boolean distinct() {
                return true;
            }

        }.addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
            if (pveMasterUpgrade) {
                WarlordsEntity hit = event.getWarlordsEntity();
                int oldHitCount = hitCount.computeIfAbsent(hit, k -> 0);
                hitCount.put(hit, oldHitCount + 1);
                currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, convertToMultiplicationDecimal(Math.min(masterMaxDamagePercent.getCalculatedValue(), masterDamagePerHitPercent.getCalculatedValue() * oldHitCount)));
            } else if (pveMasterUpgrade2) {
                currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, 1 + master2DamagePercent.getCalculatedValue() / 100);
            }
                }
        ).addModifier(Modifier.MODIFY_OUTGOING_CRIT_CHANCE, (event, currentCritChance) -> {
                    if (event.getCause().isEmpty()) {
                        return;
                    }
                    stats.hitsAmplified++;
            currentCritChance.addModifier(FloatModifiable.ModifierType.ADDITIVE, name, critChanceIncrease);
                }
        ).addModifier(Modifier.MODIFY_OUTGOING_CRIT_MULTIPLIER, (event, currentCritMultiplier) -> {
                    if (event.getCause().isEmpty()) {
                        return;
                    }
                    stats.hitsAmplified++;
            currentCritMultiplier.addModifier(FloatModifiable.ModifierType.ADDITIVE, name, critMultiplierIncrease);
                }
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_VARIABLE_SET, event -> {
                    if (pveMasterUpgrade2 && event.getCause().equals("Ignite")) {
                        event.getMin().setBaseValue(event.getMin().getBaseValue() * master2IgniteDamageMultiplier.getCalculatedValue());
                        event.getMax().setBaseValue(event.getMax().getBaseValue() * master2IgniteDamageMultiplier.getCalculatedValue());
                    }
                }
        ).addModifier(Modifier.ON_ENEMY_DEATH, (event, currentDamageValue, isCrit, isKiller) -> {
                    if (pveMasterUpgrade2 && isKiller) {
                        wp.addEnergy(wp, "Inferno", event.getWarlordsEntity() instanceof WarlordsNPC warlordsNPC && warlordsNPC.getMob() instanceof EventBoltaroShadow ? master2ShadowKillEnergy.getCalculatedValue() : master2KillEnergy.getCalculatedValue());
                    }
                }
        ));
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(critChanceIncrease, critMultiplierIncrease, tickDuration);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterStat("duration"),
                masterFireballEnergyReduction,
                masterDamagePerHitPercent,
                masterMaxDamagePercent,
                masterBurnIntervalTicks.getRoundedValue()
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2DamagePercent, master2IgniteDamageMultiplier, master2KillEnergy);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new InfernoBranch(abilityTree, this);
    }

    @Override
    public int getTickDuration() {
        return tickDuration;
    }

    @Override
    public void setTickDuration(int tickDuration) {
        this.tickDuration = tickDuration;
    }

    @Override
    public InfernoStats getAbilityStats() {
        return stats;
    }

    public int getHitsAmplified() {
        return stats.hitsAmplified;
    }

    public int getCritChanceIncrease() {
        return critChanceIncrease;
    }

    public void setCritChanceIncrease(int critChanceIncrease) {
        this.critChanceIncrease = critChanceIncrease;
    }

    public int getCritMultiplierIncrease() {
        return critMultiplierIncrease;
    }

    public void setCritMultiplierIncrease(int critMultiplierIncrease) {
        this.critMultiplierIncrease = critMultiplierIncrease;
    }

    public FloatModifiable getMasterFireballEnergyReduction() {
        return masterFireballEnergyReduction;
    }

    public FloatModifiable getMasterDamagePerHitPercent() {
        return masterDamagePerHitPercent;
    }

    public FloatModifiable getMasterMaxDamagePercent() {
        return masterMaxDamagePercent;
    }

    public FloatModifiable getMasterBurnIntervalTicks() {
        return masterBurnIntervalTicks;
    }

    public FloatModifiable getMaster2DamagePercent() {
        return master2DamagePercent;
    }

    public FloatModifiable getMaster2IgniteDamageMultiplier() {
        return master2IgniteDamageMultiplier;
    }

    public FloatModifiable getMaster2KillEnergy() {
        return master2KillEnergy;
    }

    public FloatModifiable getMaster2ShadowKillEnergy() {
        return master2ShadowKillEnergy;
    }

    public static class InfernoStats extends AbstractAbilityStats<Inferno, InfernoStats> {

        @Field("hits_amplified")
        private int hitsAmplified = 0;

        @Override
        public Class<InfernoStats> getClazz() {
            return InfernoStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Hits Amplified", hitsAmplified));
            return statsDisplay;
        }

        @Override
        public InfernoStats merge(InfernoStats other, int multiplier) {
            InfernoStats stats = super.merge(other, multiplier);
            stats.hitsAmplified = this.hitsAmplified + other.hitsAmplified * multiplier;
            return stats;
        }

        @Override
        public InfernoStats create() {
            return new InfernoStats();
        }

    }

}
