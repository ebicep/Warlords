package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.RedAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.effects.FallingBlockWaveEffect;
import com.ebicep.warlords.game.option.marker.FlagHolder;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.shaman.earthwarden.BoulderBranch;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class Boulder extends AbstractAbility implements RedAbilityIcon, Splash,  Damages<Boulder.DamageValues>, AbilityStats<Boulder, Boulder.BoulderStats> {

    private final double boulderGravity = -0.0059;
    private final BoulderStats stats = new BoulderStats();
    private final DamageValues damageValues = new DamageValues();
    private double boulderSpeed = 0.290;
    private FloatModifiable splash = new FloatModifiable(5.5f);
    private double velocity = 1.15;
    private FloatModifiable master2EarthquakeRadius;

    public Boulder() {
        super(AbstractAbilityBuilder.create("boulder").pvp());
    }

    public Boulder(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.boulderSpeed = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("boulderSpeed"), float.class);
        this.splash = new FloatModifiable(ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("hitbox"), float.class));
        this.velocity = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("velocity"), float.class);
        this.master2EarthquakeRadius = loadUpgradeValue("master2.earthquakeRadius");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), "shaman.boulder.activation", 2, 1);
        Location location = wp.getLocation();
        Vector speed = calculateSpeed(wp);
        Location initialCastLocation = wp.getLocation();
        Utils.spawnThrowableProjectile(wp.getGame(),
                Utils.spawnArmorStand(location, armorStand -> {
                            armorStand.getEquipment().setHelmet(new ItemStack(Material.TALL_GRASS));
                            armorStand.customName(Component.text("Boulder"));
                            armorStand.setCustomNameVisible(false);
                        }
                ),
                speed,
                boulderGravity,
                boulderSpeed,
                (newLoc, integer) -> EffectUtils.displayParticle(Particle.CRIT, newLoc.clone().add(0, -1, 0), 6, 0.3F, 0.3F, 0.3F, 0.1F),
                newLoc -> PlayerFilter.entitiesAroundRectangle(newLoc, 1, 2, 1).aliveEnemiesOf(wp).findFirstOrNull(),
                (newLoc, directHit) -> {
                    Utils.playGlobalSound(newLoc, "shaman.boulder.impact", 2, 1);
                    // this was previously delayed by a tick idk why, if something breaks, you know why
                    float hitbox = splash.getCalculatedValue();
                    for (WarlordsEntity p : PlayerFilter.entitiesAround(newLoc, hitbox, hitbox, hitbox)
                            .aliveEnemiesOf(wp)
                    ) {
                        stats.targetsHit++;
                        if (p.hasFlag()) {
                            stats.carrierHit++;
                        }
                        if (p.getCooldownManager().hasCooldownExtends(AbstractTimeWarp.class) && FlagHolder.playerNearFlag(p)) {
                            stats.warpsKnockbacked++;
                        }
                        p.addInstance(InstanceBuilder
                                .damage()
                                .ability(this)
                                .source(wp)
                                .value(damageValues.boulderDamage)
                        ).ifPresent(finalEvent -> {
                            Vector v;
                            if (p == directHit) {
                                v = initialCastLocation.toVector().subtract(p.getLocation().toVector()).normalize().multiply(-velocity).setY(0.2);
                            } else {
                                v = p.getLocation().toVector().subtract(newLoc.toVector()).normalize().multiply(velocity).setY(0.2);
                            }
                            new GameRunnable(wp.getGame()) {
                                @Override
                                public void run() {
                                    p.setVelocity(name, v, false);
                                }
                            }.runTaskLater(1);
                        });
                    }
                    newLoc.setPitch(-12);
                    Location impactLocation = newLoc.clone().subtract(speed);
                    Utils.spawnFallingBlocks(impactLocation, 3, 7);
                    new GameRunnable(wp.getGame()) {

                        @Override
                        public void run() {
                            Utils.spawnFallingBlocks(impactLocation, 3.5, 15);
                        }
                    }.runTaskLater(1);
                    if (pveMasterUpgrade2) {
                        FallingBlockWaveEffect.create(impactLocation.clone().add(0, 1, 0), 4, 5, Material.COARSE_DIRT);
                        Utils.playGlobalSound(impactLocation, "arcanist.beacon.impact", 2, .1f);
                        Utils.playGlobalSound(impactLocation, "arcanist.beacon.impact", 2, .1f);
                        Utils.playGlobalSound(impactLocation, "arcanist.beacon.impact", 2, .1f);
                        for (WarlordsEntity enemy : PlayerFilter.entitiesAround(impactLocation, master2EarthquakeRadius.getCalculatedValue()).aliveEnemiesOf(wp)) {
                            enemy.addInstance(InstanceBuilder.damage().ability(this).source(wp).value(damageValues.earthquakeDamage));
                        }
                    }
                }
        );
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(damageValues.boulderDamage);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("boulderDamage"), masterStat("splash"), masterStat("cooldown"));
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("boulderDamage"), master2EarthquakeRadius, damageValues.earthquakeDamage);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new BoulderBranch(abilityTree, this);
    }

    protected Vector calculateSpeed(WarlordsEntity we) {
        Vector speed;
        if (pveMasterUpgrade) {
            speed = we.getLocation().getDirection().add(new Vector(0, 0.5, 0).multiply(boulderSpeed));
        } else {
            speed = we.getLocation().getDirection().multiply(boulderSpeed);
        }
        return speed;
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public BoulderStats getAbilityStats() {
        return stats;
    }

    public double getVelocity() {
        return velocity;
    }

    public void setVelocity(double velocity) {
        this.velocity = velocity;
    }

    public double getBoulderSpeed() {
        return boulderSpeed;
    }

    public void setBoulderSpeed(double boulderSpeed) {
        this.boulderSpeed = boulderSpeed;
    }

    @Override
    public FloatModifiable getSplashRadius() {
        return splash;
    }

    public FloatModifiable getMaster2EarthquakeRadius() {
        return master2EarthquakeRadius;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable boulderDamage = new Value.RangedValueCritable(509, 686, 15, 175);

        private Value.RangedValue earthquakeDamage = new Value.RangedValue(450, 630);

        private List<Value> values = List.of(boulderDamage, earthquakeDamage);

        public Value.RangedValue getEarthquakeDamage() {
            return earthquakeDamage;
        }

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.boulderDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("boulderDamage"), Value.RangedValueCritable.class);
            this.earthquakeDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("earthquakeDamage"), Value.RangedValue.class);
            this.values = List.of(boulderDamage, earthquakeDamage);
        }

        public Value.RangedValueCritable getBoulderDamage() {
            return boulderDamage;
        }

    }

    public static class BoulderStats extends AbstractAbilityStats<Boulder, BoulderStats> {

        @Field("targets_hit")
        private int targetsHit = 0;

        @Field("carrier_hit")
        private int carrierHit = 0;

        @Field("warps_knockbacked")
        private int warpsKnockbacked = 0;

        @Override
        public Class<BoulderStats> getClazz() {
            return BoulderStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Targets Hit", targetsHit));
            statsDisplay.add(new AbilityStatDisplay("Carriers Hit", carrierHit));
            statsDisplay.add(new AbilityStatDisplay("Warps Knockbacked", warpsKnockbacked));
            return statsDisplay;
        }

        @Override
        public BoulderStats merge(BoulderStats other, int multiplier) {
            BoulderStats stats = super.merge(other, multiplier);
            stats.targetsHit = this.targetsHit + other.targetsHit * multiplier;
            stats.carrierHit = this.carrierHit + other.carrierHit * multiplier;
            stats.warpsKnockbacked = this.warpsKnockbacked + other.warpsKnockbacked * multiplier;
            return stats;
        }

        @Override
        public BoulderStats create() {
            return new BoulderStats();
        }

    }

}
