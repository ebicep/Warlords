package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractLightInfusion;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.paladin.protector.LightInfusionBranchProtector;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Color;
import org.bukkit.Particle;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class LightInfusionProtector extends AbstractLightInfusion {

    private FloatModifiable masterDamageReductionPercent;
    private FloatModifiable masterKnockbackReductionPercent;
    private FloatModifiable masterDurationTicks;
    private FloatModifiable master2HealingReductionPercent;
    private FloatModifiable master2DamagePerStackPercent;
    private FloatModifiable master2MaxDamagePercent;
    private FloatModifiable master2DamageDurationTicks;

    public LightInfusionProtector() {
        super(AbstractAbilityBuilder.create("lightInfusionProtector").descriptionFallback("lightInfusion").pvp());
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        wp.addEnergy(wp, name, energyGiven);
        Utils.playGlobalSound(wp.getLocation(), "paladin.infusionoflight.activation", 2, 1);
        wp.addSpeedModifier(wp, name, speedBuff, tickDuration);
        wp.getCooldownManager().addRegularCooldown(
                name,
                "INF",
                LightInfusionProtector.class,
                null,
                wp,
                CooldownTypes.ABILITY,
                cooldownManager -> {},
                cooldownManager -> {
                    wp.getSpeed().removeModifier(name);
                },
                tickDuration,
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 4 == 0) {
                        EffectUtils.displayParticle(Particle.EFFECT, wp.getLocation().add(0, 1.2, 0), 2, 0.3, 0.1, 0.3, 0.2, new Particle.Spell(Color.fromRGB(140, 25, 240), 1));
                    }
                })
        );
        if (pveMasterUpgrade) {
            for (HolyRadianceProtector holyRadiance : wp.getAbilitiesMatching(HolyRadianceProtector.class)) {
                holyRadiance.setCurrentCooldown(0);
            }
            RegularCooldown<LightInfusionProtector> ornamentOfLightCooldown = new RegularCooldown<>(
                    "Ornament of Light",
                    "ORNA",
                    LightInfusionProtector.class,
                    null,
                    wp,
                    CooldownTypes.ABILITY,
                    cooldownManager -> {
                    },
                    masterDurationTicks.getRoundedValue(),
                    Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                        if (ticksElapsed % 2 == 0) {
                            wp.getSpeed().removeNegativeModifiers();
                            wp.getCooldownManager().removeDebuffCooldowns();
                        }
                    })
            );
            ornamentOfLightCooldown.addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, 1 - masterDamageReductionPercent.getCalculatedValue() / 100);
                    }
            );
            wp.addKnockbackModifier(wp, "Ornament of Light", -masterKnockbackReductionPercent.getCalculatedValue(), ornamentOfLightCooldown);
            wp.getCooldownManager().addCooldown(ornamentOfLightCooldown);
        }

        if (pveMasterUpgrade2) {
            Utils.playGlobalSound(wp.getLocation(), "paladin.infusionoflight.activation", 2, 0.7f);
            AtomicInteger multiplier = new AtomicInteger(0);
            RegularCooldown<LightInfusionProtector> ornamentOfDarknessCooldown = new RegularCooldown<>(
                    "Ornament of Darkness Init",
                    "DARK",
                    LightInfusionProtector.class,
                    null,
                    wp,
                    CooldownTypes.ABILITY,
                    cooldownManager -> {
                    },
                    tickDuration,
                    Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {

                    })
            );
            ornamentOfDarknessCooldown.addModifier(
                    Modifier.MODIFY_OUTGOING_HEALING,
                    (event, currentDamageValue) -> {
                        currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, 1 - master2HealingReductionPercent.getCalculatedValue() / 100);
                    }
            );
            ornamentOfDarknessCooldown.addModifier(
                    Modifier.MODIFY_INCOMING_HEALING,
                    (event, currentDamageValue) -> {
                        currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, 1 - master2HealingReductionPercent.getCalculatedValue() / 100);
                    }
            );
            ornamentOfDarknessCooldown.addModifier(
                    Modifier.ON_OUTGOING_DAMAGE,
                    (event, currentDamageValue, isCrit) -> {
                        if (event.getFlags().contains(InstanceFlags.DOT)) {
                            return;
                        }
                        multiplier.getAndAdd(master2DamagePerStackPercent.getRoundedValue());
                    }
            );
            wp.getCooldownManager().addCooldown(ornamentOfDarknessCooldown);

            addSecondaryAbility(20, () -> {
                        wp.getCooldownManager().removeCooldownByName("Ornament of Darkness Init");
                        wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                                "Ornament of Darkness ",
                                "CORRUPT " + Math.min(master2MaxDamagePercent.getRoundedValue(), multiplier.get()),
                                LightInfusionProtector.class,
                                null,
                                wp,
                                CooldownTypes.ABILITY,
                                cooldownManager -> {
                                },
                                master2DamageDurationTicks.getRoundedValue(),
                                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                                    if (ticksElapsed % 5 == 0) {
                                        EffectUtils.drawRing(wp.getLocation(), 4, 2, Particle.ANGRY_VILLAGER);
                                    }
                                })
                        ).addModifier(
                                Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE,
                                (event, currentDamageValue) -> {
                                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                                            "Ornament of Darkness",
                                            1 + Math.min(master2MaxDamagePercent.getRoundedValue(), multiplier.get()) / 100f
                                    );
                                }
                        ).addModifier(
                                Modifier.MODIFY_OUTGOING_HEALING,
                                (event, currentDamageValue) -> {
                                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Ornament of Darkness", 1 - master2HealingReductionPercent.getCalculatedValue() / 100);
                                }
                        ).addModifier(
                                Modifier.MODIFY_INCOMING_HEALING,
                                (event, currentDamageValue) -> {
                                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Ornament of Darkness", 1 - master2HealingReductionPercent.getCalculatedValue() / 100);
                                }
                        ));
                    },
                    false,
                    secondaryAbility -> !wp.getCooldownManager().hasCooldown(ornamentOfDarknessCooldown)
            );
        }

        playCastEffect(wp);
        return true;
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new LightInfusionBranchProtector(abilityTree, this);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.masterDamageReductionPercent = loadUpgradeValue("master.damageReductionPercent");
        this.masterKnockbackReductionPercent = loadUpgradeValue("master.knockbackReductionPercent");
        this.masterDurationTicks = loadUpgradeValue("master.durationTicks");
        this.master2HealingReductionPercent = loadUpgradeValue("master2.healingReductionPercent");
        this.master2DamagePerStackPercent = loadUpgradeValue("master2.damagePerStackPercent");
        this.master2MaxDamagePercent = loadUpgradeValue("master2.maxDamagePercent");
        this.master2DamageDurationTicks = loadUpgradeValue("master2.damageDurationTicks");
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterDamageReductionPercent, masterKnockbackReductionPercent, masterDurationTicks.getRoundedValue());
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(
                master2Stat("cooldown"),
                master2Stat("duration"),
                master2HealingReductionPercent,
                master2DamagePerStackPercent,
                master2MaxDamagePercent,
                master2DamageDurationTicks.getRoundedValue()
        );
    }

    public FloatModifiable getMasterDamageReductionPercent() {
        return masterDamageReductionPercent;
    }

    public FloatModifiable getMasterKnockbackReductionPercent() {
        return masterKnockbackReductionPercent;
    }

    public FloatModifiable getMasterDurationTicks() {
        return masterDurationTicks;
    }

    public FloatModifiable getMaster2HealingReductionPercent() {
        return master2HealingReductionPercent;
    }

    public FloatModifiable getMaster2DamagePerStackPercent() {
        return master2DamagePerStackPercent;
    }

    public FloatModifiable getMaster2MaxDamagePercent() {
        return master2MaxDamagePercent;
    }

    public FloatModifiable getMaster2DamageDurationTicks() {
        return master2DamageDurationTicks;
    }
}
