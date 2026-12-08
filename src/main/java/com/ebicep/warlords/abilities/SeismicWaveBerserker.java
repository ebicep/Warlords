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
import org.bukkit.Location;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SeismicWaveBerserker extends AbstractSeismicWave implements Damages<SeismicWaveBerserker.DamageValues> {

    private final DamageValues damageValues = new DamageValues();

    public SeismicWaveBerserker() {
        super(AbstractAbilityBuilder.create("seismicWaveBerserker").descriptionFallback("seismicWave").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterPercent("waveSize"),
                masterValue("maxDamageMultiplier"),
                masterValue("maxDamageBlocks"),
                masterValue("woundingPercent"),
                masterInt("woundingTicks")
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Percent("waveSize"), -master2Percent("waveKnockback"), master2Range("damage"), master2Int("durationTicks"));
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
                                    .min(master2Value("damage.min"))
                                    .max(master2Value("damage.max"))
                                    .crit(damageValues.waveDamage)
                                    .uuid(uuid)
                            );
                        }
                    }
                }
                secondsElapsed++;
                if (secondsElapsed * 20 >= master2Int("durationTicks")) {
                    this.cancel();
                }
            }
        }.runTaskTimer(20, 20);
    }

    @Override
    protected void onHit(@Nonnull WarlordsEntity wp, UUID abilityUUID, int i, WarlordsEntity waveTarget) {
        float multiplier = 1;
        if (pveMasterUpgrade) {
            multiplier = (masterValue("maxDamageMultiplier") - 1) * Math.min(i + 1, masterValue("maxDamageBlocks")) / masterValue("maxDamageBlocks") + 1;
            WoundingCooldown.addWoundingCooldown(
                    waveTarget,
                    name,
                    wp,
                    masterInt("woundingPercent"),
                    masterInt("woundingTicks")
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
