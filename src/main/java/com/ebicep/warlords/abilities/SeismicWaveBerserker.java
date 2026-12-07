package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.warrior.berserker.SeismicWaveBranchBerserker;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SeismicWaveBerserker extends AbstractSeismicWave implements Damages<SeismicWaveBerserker.DamageValues> {

    private final DamageValues damageValues = new DamageValues();
    private FloatModifiable masterMaxDamageMultiplier;
    private FloatModifiable masterMaxDamageBlocks;
    private FloatModifiable masterWoundingPercent;
    private FloatModifiable masterWoundingTicks;
    private Value.RangedValue master2Damage;
    private FloatModifiable master2DurationTicks;

    public SeismicWaveBerserker() {
        super(AbstractAbilityBuilder.create("seismicWaveBerserker").descriptionFallback("seismicWave").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.masterMaxDamageMultiplier = loadUpgradeValue("master.maxDamageMultiplier");
        this.masterMaxDamageBlocks = loadUpgradeValue("master.maxDamageBlocks");
        this.masterWoundingPercent = loadUpgradeValue("master.woundingPercent");
        this.masterWoundingTicks = loadUpgradeValue("master.woundingTicks");
        this.master2Damage = loadUpgradeRange("master2.damage");
        this.master2DurationTicks = loadUpgradeValue("master2.durationTicks");
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterStat("size"),
                masterMaxDamageMultiplier,
                masterMaxDamageBlocks,
                masterWoundingPercent,
                masterWoundingTicks.getRoundedValue()
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("size"), master2Stat("velocity"), master2Damage, master2DurationTicks.getRoundedValue());
    }

    @Override
    protected void doWaveDamage(@Nonnull WarlordsEntity wp, List<List<Location>> fallingBlockLocations, UUID abilityUUID) {
        super.doWaveDamage(wp, fallingBlockLocations, abilityUUID);
        if (!pveMasterUpgrade2) {
            return;
        }
        ArrayList<List<Location>> locations = new ArrayList<>(fallingBlockLocations);
        new GameRunnable(wp.getGame()) {

            int secondsElapsed = 0;

            @Override
            public void run() {
                UUID uuid = UUID.randomUUID();
                List<WarlordsEntity> playersHit = new ArrayList<>();
                for (List<Location> fallingBlockLocation : locations) {
                    for (Location loc : fallingBlockLocation) {
                        for (WarlordsEntity waveTarget : PlayerFilter
                                .entitiesAroundRectangle(loc, .6, 4, .6)
                                .aliveEnemiesOf(wp)
                                .excluding(playersHit)
                                .closestFirst(wp)
                        ) {
                            playersHit.add(waveTarget);
                            waveTarget.addInstance(InstanceBuilder
                                    .damage()
                                    .ability(SeismicWaveBerserker.this)
                                    .source(wp)
                                    .min(master2Damage.getMinValue())
                                    .max(master2Damage.getMaxValue())
                                    .crit(damageValues.waveDamage)
                                    .uuid(uuid)
                            );
                        }
                    }
                }
                secondsElapsed++;
                if (secondsElapsed * 20 >= master2DurationTicks.getRoundedValue()) {
                    this.cancel();
                }
            }
        }.runTaskTimer(20, 20);
    }

    @Override
    protected void onHit(@Nonnull WarlordsEntity wp, UUID abilityUUID, int i, WarlordsEntity waveTarget) {
        float multiplier = 1;
        if (pveMasterUpgrade) {
            multiplier = (masterMaxDamageMultiplier.getCalculatedValue() - 1) * Math.min(i + 1, masterMaxDamageBlocks.getCalculatedValue()) / masterMaxDamageBlocks.getCalculatedValue() + 1;
            WoundingCooldown.addWoundingCooldown(
                    waveTarget,
                    name,
                    wp,
                    masterWoundingPercent.getRoundedValue(),
                    masterWoundingTicks.getRoundedValue()
            );
        }
        if (pveMasterUpgrade2) {
            for (AbstractAbility ability : wp.getAbilities()) {
                if (ability instanceof LastStand) {
                    ability.setCurrentCooldown(Math.clamp(ability.getCurrentCooldown() - 0.25f, 0, 2));
                }
            }
        }
        waveTarget.addInstance(InstanceBuilder
                .damage()
                .ability(this)
                .source(wp)
                .min(damageValues.waveDamage.getMinValue() * multiplier)
                .max(damageValues.waveDamage.getMaxValue() * multiplier)
                .crit(damageValues.waveDamage)
                .uuid(abilityUUID)
        ).ifPresent(finalEvent -> {
            onHitFinalEvent(wp, waveTarget);
        });
    }

    @Override
    public Value.RangedValueCritable getWaveDamage() {
        return damageValues.waveDamage;
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new SeismicWaveBranchBerserker(abilityTree, this);
    }

    public FloatModifiable getMasterMaxDamageMultiplier() {
        return masterMaxDamageMultiplier;
    }

    public FloatModifiable getMasterMaxDamageBlocks() {
        return masterMaxDamageBlocks;
    }

    public FloatModifiable getMasterWoundingPercent() {
        return masterWoundingPercent;
    }

    public FloatModifiable getMasterWoundingTicks() {
        return masterWoundingTicks;
    }

    public Value.RangedValue getMaster2Damage() {
        return master2Damage;
    }

    public FloatModifiable getMaster2DurationTicks() {
        return master2DurationTicks;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable waveDamage = new Value.RangedValueCritable(557, 753, 25, 200);

        private List<Value> values = List.of(waveDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.waveDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("waveDamage"), Value.RangedValueCritable.class);
            this.values = List.of(waveDamage);
        }

        public Value.RangedValueCritable getWaveDamage() {
            return waveDamage;
        }

    }

}
