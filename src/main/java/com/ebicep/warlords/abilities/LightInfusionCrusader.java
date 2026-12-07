package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractLightInfusion;
import com.ebicep.warlords.abilities.internal.CanReduceCooldowns;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.paladin.crusader.LightInfusionBranchCrusader;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Color;
import org.bukkit.Particle;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;

public class LightInfusionCrusader extends AbstractLightInfusion implements CanReduceCooldowns {

    private FloatModifiable masterAllyRadius;
    private FloatModifiable masterAllyEnergyPercent;
    private FloatModifiable master2AllyRadius;
    private FloatModifiable master2CooldownReductionSeconds;
    private FloatModifiable master2AllyEnergyPercent;

    public LightInfusionCrusader() {
        super(AbstractAbilityBuilder.create("lightInfusionCrusader").descriptionFallback("lightInfusion").pvp());
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        wp.addEnergy(wp, name, energyGiven);
        Utils.playGlobalSound(wp.getLocation(), "paladin.infusionoflight.activation", 2, 1);
        wp.addSpeedModifier(wp, name, speedBuff, tickDuration);
        wp.getCooldownManager().addRegularCooldown(name, "INF", LightInfusionCrusader.class, null, wp, CooldownTypes.ABILITY, cooldownManager -> {
                }, cooldownManager -> {
            wp.getSpeed().removeModifier(name);
                }, tickDuration, Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 4 == 0) {
                        EffectUtils.displayParticle(Particle.EFFECT, wp.getLocation().add(0, 1.2, 0), 2, 0.3, 0.1, 0.3, 0.2);
                    }
                })
        );
        if (pveMasterUpgrade) {
            for (WarlordsEntity infusionTarget : PlayerFilter.entitiesAround(wp, masterAllyRadius.getCalculatedValue()).aliveTeammatesOfExcludingSelf(wp)) {
                infusionTarget.addSpeedModifier(wp, name, speedBuff, tickDuration);
                infusionTarget.addEnergy(wp, name, energyGiven * masterAllyEnergyPercent.getCalculatedValue() / 100);
                infusionTarget.getCooldownManager().addRegularCooldown(name, "INF", LightInfusionCrusader.class, null, wp, CooldownTypes.ABILITY, cooldownManager -> {
                        }, cooldownManager -> {
                    infusionTarget.getSpeed().removeModifier(name);
                        }, tickDuration, Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                            if (ticksElapsed % 4 == 0) {
                                EffectUtils.displayParticle(Particle.EFFECT, wp.getLocation().add(0, 1.2, 0), 2, 0.3, 0.1, 0.3, 0.2, new Particle.Spell(Color.fromRGB(140, 25, 240), 1));
                            }
                        })
                );
            }
        } else if (pveMasterUpgrade2) {
            for (WarlordsEntity infusionTarget : PlayerFilter.entitiesAround(wp, master2AllyRadius.getCalculatedValue()).aliveTeammatesOfExcludingSelf(wp)) {
                playCastEffect(infusionTarget);
                infusionTarget.getSpec().decreaseAllCooldownTimersBy(master2CooldownReductionSeconds.getCalculatedValue());
                infusionTarget.addEnergy(wp, name, energyGiven * master2AllyEnergyPercent.getCalculatedValue() / 100);
            }
        }
        playCastEffect(wp);
        return true;
    }

    @Override
    public boolean canReduceCooldowns() {
        return pveMasterUpgrade2;
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.masterAllyRadius = loadUpgradeValue("master.allyRadius");
        this.masterAllyEnergyPercent = loadUpgradeValue("master.allyEnergyPercent");
        this.master2AllyRadius = loadUpgradeValue("master2.allyRadius");
        this.master2CooldownReductionSeconds = loadUpgradeValue("master2.cooldownReductionSeconds");
        this.master2AllyEnergyPercent = loadUpgradeValue("master2.allyEnergyPercent");
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("duration"), masterAllyEnergyPercent);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("duration"), master2CooldownReductionSeconds, master2AllyEnergyPercent);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new LightInfusionBranchCrusader(abilityTree, this);
    }

    public FloatModifiable getMasterAllyRadius() {
        return masterAllyRadius;
    }

    public FloatModifiable getMasterAllyEnergyPercent() {
        return masterAllyEnergyPercent;
    }

    public FloatModifiable getMaster2AllyRadius() {
        return master2AllyRadius;
    }

    public FloatModifiable getMaster2CooldownReductionSeconds() {
        return master2CooldownReductionSeconds;
    }

    public FloatModifiable getMaster2AllyEnergyPercent() {
        return master2AllyEnergyPercent;
    }
}
