package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractStrike;
import com.ebicep.warlords.abilities.internal.Damages;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFlag;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.rogue.vindicator.RighteousStrikeBranch;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class RighteousStrike extends AbstractStrike<RighteousStrike, RighteousStrike.RighteousStrikeStats> implements Damages<RighteousStrike.DamageValues> {

    protected int targetsStruck = 0;
    private final RighteousStrikeStats stats = new RighteousStrikeStats();
    private final DamageValues damageValues = new DamageValues();
    private int abilityReductionInTicks = 16;
    private int additionalReductionInTicks = 4;
    private float prismGuardCooldownReduction = 0.5f;
    private FloatModifiable masterAdditionalTargets;
    private FloatModifiable masterAdditionalTargetRadius;
    private FloatModifiable masterSilenceTicks;
    private FloatModifiable masterAdditionalSilenceTicks;
    private FloatModifiable master2AdditionalTargets;
    private FloatModifiable master2AdditionalTargetRadius;
    private FloatModifiable master2HitsPerReduction;
    private FloatModifiable master2CooldownReductionSeconds;

    public RighteousStrike() {
        super(AbstractAbilityBuilder.create("righteousStrike").pvp());
    }

    public RighteousStrike(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.abilityReductionInTicks = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("abilityReductionInTicks"), int.class);
        this.additionalReductionInTicks = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("additionalReductionInTicks"), int.class);
        this.prismGuardCooldownReduction = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("prismGuardCooldownReduction"), float.class);
        this.masterAdditionalTargets = loadUpgradeValue("master.additionalTargets");
        this.masterAdditionalTargetRadius = loadUpgradeValue("master.additionalTargetRadius");
        this.masterSilenceTicks = loadUpgradeValue("master.silenceTicks");
        this.masterAdditionalSilenceTicks = loadUpgradeValue("master.additionalSilenceTicks");
        this.master2AdditionalTargets = loadUpgradeValue("master2.additionalTargets");
        this.master2AdditionalTargetRadius = loadUpgradeValue("master2.additionalTargetRadius");
        this.master2HitsPerReduction = loadUpgradeValue("master2.hitsPerReduction");
        this.master2CooldownReductionSeconds = loadUpgradeValue("master2.cooldownReductionSeconds");
    }

    @Override
    protected void playSoundAndEffect(Location location) {
        Utils.playGlobalSound(location, "rogue.vindicatorstrike.activation", 2, 0.7f);
        Utils.playGlobalSound(location, "shaman.earthenspike.impact", 2, 2);
        randomHitEffect(location, 7, 255, 255, 255);
    }

    @Override
    protected boolean onHit(@Nonnull WarlordsEntity wp, @Nonnull WarlordsEntity nearPlayer) {
        targetsStruck++;
        nearPlayer.addInstance(InstanceBuilder.damage().ability(this).source(wp).value(damageValues.strikeDamage));
        boolean silenced = nearPlayer.getCooldownManager().hasCooldown(SoulShackle.class);
        new CooldownFilter<>(nearPlayer, RegularCooldown.class)
                .filter(regularCooldown -> regularCooldown.getCooldownType() == CooldownTypes.ABILITY)
                .filter(regularCooldown -> !regularCooldown.getFlags().contains(CooldownFlag.CANNOT_BE_REDUCED) &&
                        !regularCooldown.getFlags().contains(CooldownFlag.CANNOT_BE_REDUCED_VIND)
                )
                .forEach(regularCooldown -> {
                    String cooldownName = regularCooldown.getName();
                    if (cooldownName.equals("Ice Barrier") || cooldownName.equals("Ice Block") || cooldownName.equals("Lustrous Crown")) {
                        regularCooldown.subtractTime(8);
                    } else if (cooldownName.equals("Last Stand")) {
                        regularCooldown.subtractTime(8);
                    } else {
                        regularCooldown.subtractTime(abilityReductionInTicks + (silenced ? additionalReductionInTicks : 0));
                    }
                });
        if (silenced) {
            stats.silencedTargetStruck++;
            for (PrismGuard prismGuard : wp.getAbilitiesMatching(PrismGuard.class)) {
                prismGuard.subtractCurrentCooldown(prismGuardCooldownReduction);
            }
        }
        if (pveMasterUpgrade || pveMasterUpgrade2) {
            if (pveMasterUpgrade) {
                SoulShackle.shacklePlayer(wp, nearPlayer, masterSilenceTicks.getRoundedValue());
            }
            for (WarlordsEntity we : PlayerFilter
                    .entitiesAround(nearPlayer, (pveMasterUpgrade ? masterAdditionalTargetRadius : master2AdditionalTargetRadius).getCalculatedValue())
                    .aliveEnemiesOf(wp)
                    .closestFirst(nearPlayer)
                    .excluding(nearPlayer)
                    .limit((pveMasterUpgrade ? masterAdditionalTargets : master2AdditionalTargets).getRoundedValue())
            ) {
                targetsStruck++;
                if (pveMasterUpgrade) {
                    SoulShackle.shacklePlayer(wp, we, masterAdditionalSilenceTicks.getRoundedValue());
                }
                we.addInstance(InstanceBuilder.damage().ability(this).source(wp).value(damageValues.strikeDamage));
                if (pveMasterUpgrade2 && targetsStruck % Math.max(1, master2HitsPerReduction.getRoundedValue()) == 0) {
                    wp.getAbilitiesMatching(SoulShackle.class).forEach(soulShackle -> soulShackle.subtractCurrentCooldown(master2CooldownReductionSeconds.getCalculatedValue()));
                    playCooldownReductionEffect(we);
                }
            }
        }
        return true;
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public RighteousStrikeStats getAbilityStats() {
        return stats;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(
                damageValues.strikeDamage,
                abilityReductionInTicks,
                prismGuardCooldownReduction,
                (abilityReductionInTicks + additionalReductionInTicks)
        );
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterAdditionalTargets,
                masterSilenceTicks.getRoundedValue(),
                masterAdditionalSilenceTicks.getRoundedValue()
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(
                master2Stat("energy"),
                master2AdditionalTargets,
                master2HitsPerReduction,
                master2CooldownReductionSeconds
        );
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new RighteousStrikeBranch(abilityTree, this);
    }

    public FloatModifiable getMasterAdditionalTargets() {
        return masterAdditionalTargets;
    }

    public FloatModifiable getMasterAdditionalTargetRadius() {
        return masterAdditionalTargetRadius;
    }

    public FloatModifiable getMasterSilenceTicks() {
        return masterSilenceTicks;
    }

    public FloatModifiable getMasterAdditionalSilenceTicks() {
        return masterAdditionalSilenceTicks;
    }

    public FloatModifiable getMaster2AdditionalTargets() {
        return master2AdditionalTargets;
    }

    public FloatModifiable getMaster2AdditionalTargetRadius() {
        return master2AdditionalTargetRadius;
    }

    public FloatModifiable getMaster2HitsPerReduction() {
        return master2HitsPerReduction;
    }

    public FloatModifiable getMaster2CooldownReductionSeconds() {
        return master2CooldownReductionSeconds;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable strikeDamage = new Value.RangedValueCritable(334, 425, 20, 175);

        private List<Value> values = List.of(strikeDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.strikeDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("strikeDamage"), Value.RangedValueCritable.class);
            this.values = List.of(strikeDamage);
        }

        public Value.RangedValueCritable getStrikeDamage() {
            return strikeDamage;
        }

    }

    public static class RighteousStrikeStats extends AbstractStrikeStats<RighteousStrike, RighteousStrikeStats> {

        @Field("silenced_target_struck")
        private int silencedTargetStruck = 0;

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Times Silenced Target Struck", silencedTargetStruck));
            return statsDisplay;
        }

        @Override
        public RighteousStrikeStats merge(RighteousStrikeStats other, int multiplier) {
            RighteousStrikeStats stats = super.merge(other, multiplier);
            stats.silencedTargetStruck = this.silencedTargetStruck + other.silencedTargetStruck * multiplier;
            return stats;
        }

        @Override
        public Class<RighteousStrikeStats> getClazz() {
            return RighteousStrikeStats.class;
        }

        @Override
        public RighteousStrikeStats create() {
            return new RighteousStrikeStats();
        }

    }

}
