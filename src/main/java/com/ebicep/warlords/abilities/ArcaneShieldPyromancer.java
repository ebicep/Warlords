package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractArcaneShield;
import com.ebicep.warlords.abilities.internal.Shield;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.mage.pyromancer.ArcaneShieldBranchPyromancer;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class ArcaneShieldPyromancer extends AbstractArcaneShield {

    private FloatModifiable masterStunTicks;
    private FloatModifiable masterRadius;
    private FloatModifiable masterArcDurationTicks;
    private FloatModifiable masterEnergyReductionPercent;
    private FloatModifiable master2BladeCount;
    private Value.RangedValue master2Damage;
    private FloatModifiable master2DamagePerHitPercent;
    private FloatModifiable master2MaxDamagePercent;

    public ArcaneShieldPyromancer() {
        super(AbstractAbilityBuilder.create("arcaneShieldPyromancer").descriptionFallback("arcaneShield").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.masterStunTicks = loadUpgradeValue("master.stunTicks");
        this.masterRadius = loadUpgradeValue("master.radius");
        this.masterArcDurationTicks = loadUpgradeValue("master.arcDurationTicks");
        this.masterEnergyReductionPercent = loadUpgradeValue("master.energyReductionPercent");
        this.master2BladeCount = loadUpgradeValue("master2.bladeCount");
        this.master2Damage = loadUpgradeRange("master2.damage");
        this.master2DamagePerHitPercent = loadUpgradeValue("master2.damagePerHitPercent");
        this.master2MaxDamagePercent = loadUpgradeValue("master2.maxDamagePercent");
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterStunTicks.getRoundedValue(),
                masterRadius,
                masterArcDurationTicks.getRoundedValue(),
                masterEnergyReductionPercent
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(
                master2Stat("duration"),
                master2BladeCount,
                master2Damage,
                master2DamagePerHitPercent,
                master2MaxDamagePercent
        );
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        final AtomicInteger hits = new AtomicInteger();
        Utils.playGlobalSound(wp.getLocation(), "mage.arcaneshield.activation", 2, 1);
        Shield shield = new Shield(name, getMaxShieldHealth());
        wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                name,
                "ARCA",
                Shield.class,
                shield,
                wp,
                CooldownTypes.ABILITY,
                cooldownManager -> {
                    if (pveMasterUpgrade) {
                        List<AbstractAbility> abilities = wp.getAbilities();
                        if (abilities.isEmpty()) {
                            return;
                        }
                        Utils.playGlobalSound(wp.getLocation(), "mage.arcaneshield.activation", 2, 0.5f);
                        EffectUtils.strikeLightning(wp.getLocation(), false);
                        for (WarlordsEntity we : PlayerFilter
                                .entitiesAround(wp, masterRadius.getCalculatedValue())
                                .aliveEnemiesOf(wp)
                                .closestFirst(wp)
                        ) {
                            we.setStunTicks(masterStunTicks.getRoundedValue());
                        }
                        AbstractAbility rightClick = abilities.getFirst();
                        FloatModifiable.FloatModifier modifier = rightClick.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                                "Arcane Energy", -masterEnergyReductionPercent.getCalculatedValue() / 100
                        );
                        wp.updateItem(rightClick);
                        wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                                "Arcane Energy",
                                "ARC",
                                ArcaneShield.class,
                                new ArcaneShield(),
                                wp,
                                CooldownTypes.ABILITY,
                                cooldownManager2 -> {
                                    modifier.forceEnd();
                                    wp.updateItem(rightClick);
                                },
                                masterArcDurationTicks.getRoundedValue(),
                                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                                    if (ticksElapsed % 3 == 0) {
                                        EffectUtils.displayParticle(Particle.ELECTRIC_SPARK, wp.getLocation().add(0, 1, 0), 10, .4, .4, .4, 0);
                                    }
                                })
                        ));
                    }
                },
                cooldownManager -> {
                    if (shield.isBroken()) {
                        Bukkit.getPluginManager().callEvent(new ArcaneShield.WarlordsArcaneShieldBrokenEvent(wp));
                        getAbilityStats().timesBroken++;
                    }
                    getAbilityStats().totalAbsorbed += shield.getMaxShieldHealth() - Math.max(0, shield.getShieldHealth());
                },
                getTickDuration(),
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 3 == 0) {
                        Location location = wp.getLocation();
                        location.add(0, 1.5, 0);
                        EffectUtils.displayParticle(Particle.CLOUD, location, 2, 0.15, 0.3, 0.15, 0.01);
                        EffectUtils.displayParticle(Particle.FIREWORK, location, 1, 0.3, 0.3, 0.3, 0.0001);
                        EffectUtils.displayParticle(Particle.WITCH, location, 1, 0.3, 0.3, 0.3, 0);
                    }
                    if (pveMasterUpgrade2) {
                        spawnSawBlades(ticksElapsed, wp, hits);
                    }
                })
        ) {
            @Override
            public PlayerNameData addPrefixFromOther() {
                return PlayerNameData.shieldHealth(shield, we -> we.isTeammate(wp), NamedTextColor.YELLOW);
            }
        });
        return true;
    }

    private void spawnSawBlades(int ticksElapsed, WarlordsEntity wp, AtomicInteger hits) {
        final int bladeCount = master2BladeCount.getRoundedValue();
        final int orbitRadius = 5;
        final double angularSpeed = 36;
        final Location center = wp.getLocation().clone().add(0, 1, 0);
        final double baseAngle = ticksElapsed * angularSpeed;

        for (int i = 0; i < bladeCount; i++) {
            double theta = baseAngle + (Math.PI * 2.0 * i / bladeCount);
            double x = Math.cos(theta) * orbitRadius;
            double z = Math.sin(theta) * orbitRadius;
            Location bladeLoc = center.clone().add(x, 0, z);
            EffectUtils.displayParticle(Particle.FLAME, bladeLoc, 3, 0.05, 0.05, 0.05, 0);

            double cross = 6;
            final Location bladeLocA = bladeLoc.clone().add(Math.cos(theta + Math.PI / 2) * cross, 0, Math.sin(theta + Math.PI / 2) * cross);
            EffectUtils.displayParticle(Particle.FLAME, bladeLocA, 1, 0, 0, 0, 0);
            // increase damage by 3% per enemy hit.
            float multiplier = 1 + Math.min(master2MaxDamagePercent.getCalculatedValue(), master2DamagePerHitPercent.getCalculatedValue() * hits.get()) / 100;
            PlayerFilter.entitiesAround(bladeLocA, 2, 2.25, 2)
                        .aliveEnemiesOf(wp)
                        .forEach(enemy -> {
                            hits.getAndIncrement();
                            enemy.addInstance(InstanceBuilder
                                    .damage()
                                    .cause("Blazing Saws")
                                    .min(master2Damage.getMinValue() * multiplier)
                                    .max(master2Damage.getMaxValue() * multiplier)
                                    .critChance(15)
                                    .critMultiplier(125)
                                    .source(wp)
                            );
                        });
        }
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new ArcaneShieldBranchPyromancer(abilityTree, this);
    }

    public FloatModifiable getMasterStunTicks() {
        return masterStunTicks;
    }

    public FloatModifiable getMasterRadius() {
        return masterRadius;
    }

    public FloatModifiable getMasterArcDurationTicks() {
        return masterArcDurationTicks;
    }

    public FloatModifiable getMasterEnergyReductionPercent() {
        return masterEnergyReductionPercent;
    }

    public FloatModifiable getMaster2BladeCount() {
        return master2BladeCount;
    }

    public Value.RangedValue getMaster2Damage() {
        return master2Damage;
    }

    public FloatModifiable getMaster2DamagePerHitPercent() {
        return master2DamagePerHitPercent;
    }

    public FloatModifiable getMaster2MaxDamagePercent() {
        return master2MaxDamagePercent;
    }
}
