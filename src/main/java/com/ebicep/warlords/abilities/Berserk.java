package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.OrangeAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.effects.FallingBlockWaveEffect;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.warrior.berserker.BerserkBranch;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class Berserk extends AbstractAbility implements OrangeAbilityIcon, Duration, AbilityStats<Berserk, Berserk.BerserkStats> {

    private final BerserkStats stats = new BerserkStats();
    private int tickDuration = 360;
    private int speedBuff = 30;
    private float damageIncreasePercent = 30;
    private FloatModifiable masterCritPerHitPercent;
    private FloatModifiable masterMaxCritPercent;
    private FloatModifiable master2MaxDamage;
    private FloatModifiable master2EnergyPercent;
    private FloatModifiable master2ShockwaveDamagePercent;
    private FloatModifiable master2ShockwaveRadius;
    private FloatModifiable master2RecastCooldownSeconds;

    public Berserk() {
        super(AbstractAbilityBuilder.create("berserk").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.tickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("tickDuration"), int.class);
        this.speedBuff = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedBuff"), int.class);
        this.damageIncreasePercent = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageIncreasePercent"), float.class);
        this.masterCritPerHitPercent = loadUpgradeValue("master.critPerHitPercent");
        this.masterMaxCritPercent = loadUpgradeValue("master.maxCritPercent");
        this.master2MaxDamage = loadUpgradeValue("master2.maxDamage");
        this.master2EnergyPercent = loadUpgradeValue("master2.energyPercent");
        this.master2ShockwaveDamagePercent = loadUpgradeValue("master2.shockwaveDamagePercent");
        this.master2ShockwaveRadius = loadUpgradeValue("master2.shockwaveRadius");
        this.master2RecastCooldownSeconds = loadUpgradeValue("master2.recastCooldownSeconds");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), "warrior.berserk.activation", 2, 1);
        wp.addSpeedModifier(wp, name, speedBuff, tickDuration);
        wp.getCooldownManager().removeCooldown(Berserk.class, false);
        AtomicInteger multiplier = new AtomicInteger();
        AtomicInteger absorbedDamage = new AtomicInteger();
        AtomicInteger masterCooldown = new AtomicInteger();
        RegularCooldown<Berserk> berserkCooldown = new RegularCooldown<>(
                name, "BERS",
                Berserk.class,
                null,
                wp,
                CooldownTypes.ABILITY,
                cooldownManager -> {
                },
                cooldownManager -> {
                    wp.getSpeed().removeModifier(name);
                },
                tickDuration,
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 3 == 0) {
                        EffectUtils.displayParticle(Particle.ANGRY_VILLAGER, wp.getLocation().add(0, 1.75, 0), 1, 0, 0, 0, 0.1F);
                    }
                })
        );
        berserkCooldown.addModifier(
                Modifier.MODIFY_OUTGOING_CRIT_CHANCE,
                (event, currentCritChance) -> {
                    if (pveMasterUpgrade) {
                        if (event.getCause().isEmpty() || event.getCause().equals("Time Warp")) {
                            return;
                        }
                        float critBoost = masterCritPerHitPercent.getCalculatedValue() * multiplier.get();
                        currentCritChance.addModifier(FloatModifiable.ModifierType.ADDITIVE, name, Math.min(masterMaxCritPercent.getCalculatedValue(), critBoost));
                    }
                }
        );
        berserkCooldown.addModifier(
                Modifier.MODIFY_OUTGOING_CRIT_MULTIPLIER,
                (event, currentCritMultiplier) -> {
                    if (pveMasterUpgrade) {
                        if (event.getCause().isEmpty() || event.getCause().equals("Time Warp")) {
                            return;
                        }
                        float critBoost = masterCritPerHitPercent.getCalculatedValue() * multiplier.get();
                        currentCritMultiplier.addModifier(FloatModifiable.ModifierType.ADDITIVE, name, Math.min(masterMaxCritPercent.getCalculatedValue(), critBoost));

                    }
                }
        );
        berserkCooldown.addModifier(
                Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE,
                (event, currentDamageValue) -> {
                    stats.hitsDoneAmplified++;
                    multiplier.getAndIncrement();
                    absorbedDamage.addAndGet((int) currentDamageValue.getCalculatedValue());
                    currentDamageValue.addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, name, damageIncreasePercent / 100);
                }
        );
        wp.getCooldownManager().addCooldown(berserkCooldown);
        if (pveMasterUpgrade2) {
            new GameRunnable(wp.getGame()) {
                @Override
                public void run() {
                    masterCooldown.getAndDecrement();
                    if (!wp.getCooldownManager().hasCooldown(berserkCooldown)) {
                        this.cancel();
                    }
                }
            }.runTaskTimer(0, 20);
            addSecondaryAbility(1, () -> {
                if (masterCooldown.get() > 0) {
                    wp.sendMessage(Component.text("This ability is still on cooldown!", NamedTextColor.RED));
                    return;
                }

                float finalValue = Math.min(master2MaxDamage.getCalculatedValue(), absorbedDamage.get());
                wp.addEnergy(wp, "Berserk Master Upgrade", finalValue * master2EnergyPercent.getCalculatedValue() / 100);

                FallingBlockWaveEffect.create(wp.getLocation().clone().add(0, 1, 0), master2ShockwaveRadius.getCalculatedValue(), 10, Material.AMETHYST_CLUSTER);
                Utils.playGlobalSound(wp.getLocation(), "warrior.mortalstrike.impact", 2, 0.5f);
                EffectUtils.strikeLightning(wp.getLocation(), false);

                for (WarlordsEntity enemy : PlayerFilter
                        .entitiesAround(wp, master2ShockwaveRadius.getCalculatedValue())
                        .aliveEnemiesOf(wp)
                ) {
                    enemy.addInstance(InstanceBuilder
                            .damage()
                            .cause("Berserk Unleashed")
                            .source(wp)
                            .value(finalValue * master2ShockwaveDamagePercent.getCalculatedValue() / 100)
                            .flags(InstanceFlags.IGNORE_SOURCE_DAMAGE_BOOST, InstanceFlags.NO_LUST_HEALING)
                    );
                }

                masterCooldown.set(master2RecastCooldownSeconds.getRoundedValue());
                absorbedDamage.set(0);
            },
                    true,
                    secondaryAbility -> !wp.getCooldownManager().hasCooldown(berserkCooldown)
            );
        }
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(damageIncreasePercent, speedBuff, tickDuration);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("damageIncrease"), masterCritPerHitPercent, masterMaxCritPercent);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2MaxDamage, master2EnergyPercent, master2ShockwaveDamagePercent);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new BerserkBranch(abilityTree, this);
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
    public BerserkStats getAbilityStats() {
        return stats;
    }

    public float getDamageIncreasePercent() {
        return damageIncreasePercent;
    }

    public void setDamageIncreasePercent(float damageIncreasePercent) {
        this.damageIncreasePercent = damageIncreasePercent;
    }

    public int getSpeedBuff() {
        return speedBuff;
    }

    public void setSpeedBuff(int speedBuff) {
        this.speedBuff = speedBuff;
    }

    public FloatModifiable getMasterCritPerHitPercent() {
        return masterCritPerHitPercent;
    }

    public FloatModifiable getMasterMaxCritPercent() {
        return masterMaxCritPercent;
    }

    public FloatModifiable getMaster2MaxDamage() {
        return master2MaxDamage;
    }

    public FloatModifiable getMaster2EnergyPercent() {
        return master2EnergyPercent;
    }

    public FloatModifiable getMaster2ShockwaveDamagePercent() {
        return master2ShockwaveDamagePercent;
    }

    public FloatModifiable getMaster2ShockwaveRadius() {
        return master2ShockwaveRadius;
    }

    public FloatModifiable getMaster2RecastCooldownSeconds() {
        return master2RecastCooldownSeconds;
    }

    public static class BerserkStats extends AbstractAbilityStats<Berserk, BerserkStats> {

        @Field("hits_done_amplified")
        private int hitsDoneAmplified = 0;

        @Field("hits_taken_amplified")
        private int hitsTakenAmplified = 0;

        @Override
        public Class<BerserkStats> getClazz() {
            return BerserkStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Hits Done Amplified", hitsDoneAmplified));
            statsDisplay.add(new AbilityStatDisplay("Hits Taken Amplified", hitsTakenAmplified));
            return statsDisplay;
        }

        @Override
        public BerserkStats merge(BerserkStats other, int multiplier) {
            BerserkStats stats = super.merge(other, multiplier);
            stats.hitsDoneAmplified = this.hitsDoneAmplified + other.hitsDoneAmplified * multiplier;
            stats.hitsTakenAmplified = this.hitsTakenAmplified + other.hitsTakenAmplified * multiplier;
            return stats;
        }

        @Override
        public BerserkStats create() {
            return new BerserkStats();
        }

    }

}
