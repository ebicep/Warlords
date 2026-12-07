package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.WeaponAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.shaman.thunderlord.LightningBoltBranch;
import com.ebicep.warlords.util.bukkit.EntitiesUtils;
import com.ebicep.warlords.util.bukkit.LocationBuilder;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LightningBolt extends AbstractPiercingProjectile<LightningBolt, LightningBolt.LightningBoltStats> implements Splash, WeaponAbilityIcon,
        Damages<LightningBolt.DamageValues> {

    private final LightningBoltStats stats = new LightningBoltStats();
    private final DamageValues damageValues = new DamageValues();
    private FloatModifiable splash = new FloatModifiable(3);
    private float cooldownReduction = 2;
    private FloatModifiable master2FirstHitDamagePercent;
    private FloatModifiable master2DamagePerHitPercent;

    public LightningBolt() {
        super(AbstractAbilityBuilder.create("lightningBolt").pvp());
    }

    public LightningBolt(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.splash = new FloatModifiable(ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("splash"), float.class));
        this.cooldownReduction = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("cooldownReduction"), float.class);
        this.master2FirstHitDamagePercent = loadUpgradeValue("master2.firstHitDamagePercent");
        this.master2DamagePerHitPercent = loadUpgradeValue("master2.damagePerHitPercent");
    }

    @Override
    public void runEveryTick(@Nullable WarlordsEntity warlordsEntity) {
        this.splash.tick();
        super.runEveryTick(warlordsEntity);
    }

    @Override
    protected void onSpawn(@Nonnull InternalProjectile projectile) {
        super.onSpawn(projectile);
        Location startingLocation = projectile.getStartingLocation();
        LocationBuilder location = new LocationBuilder(startingLocation).pitch(0).yaw(startingLocation.getYaw() - 90);
        ItemDisplay display = startingLocation.getWorld().spawn(location, ItemDisplay.class, itemDisplay -> {
                    itemDisplay.setItemStack(new ItemStack(Material.JUNGLE_SAPLING));
                    itemDisplay.setTeleportDuration(1);
            itemDisplay.setBrightness(EntitiesUtils.MAX_BRIGHTNESS);
                    itemDisplay.setTransformation(new Transformation(new Vector3f(),
                            new AxisAngle4f((float) Math.toRadians(startingLocation.getPitch()), 0, 0, 1),
                            new Vector3f(2f),
                            new AxisAngle4f()
                    ));
                }
        );
        projectile.addTask(new InternalProjectileTask() {

            @Override
            public void run(AbstractPiercingProjectile<?, ?>.InternalProjectile projectile) {
                Location currentLocation = projectile.getCurrentLocation();
                LocationBuilder location = new LocationBuilder(currentLocation).pitch(0).yaw(currentLocation.getYaw() - 90);
                display.teleport(location);
            }

            @Override
            public void onDestroy(AbstractPiercingProjectile<?, ?>.InternalProjectile projectile) {
                display.remove();
            }
        });
    }

    @Override
    protected String getActivationSound() {
        return "shaman.lightningbolt.activation";
    }

    @Override
    protected float getSoundVolume() {
        return 2;
    }

    @Override
    protected float getSoundPitch() {
        return 1;
    }

    @Override
    protected void playEffect(@Nonnull InternalProjectile projectile) {
        super.playEffect(projectile);
    }

    @Override
    @Deprecated
    protected void playEffect(@Nonnull Location currentLocation, int ticksLived) {
    }

    @Override
    protected int onHit(@Nonnull InternalProjectile projectile, WarlordsEntity hit) {
        WarlordsEntity wp = projectile.getShooter();
        Location currentLocation = projectile.getCurrentLocation();
        Utils.playGlobalSound(currentLocation, "shaman.lightningbolt.impact", 2, 1);
        return explode(projectile, wp);
    }

    @Override
    public FloatModifiable getSplashRadius() {
        return splash;
    }

    private Optional<WarlordsDamageHealingFinalEvent> hit(@Nonnull WarlordsEntity hit, WarlordsEntity wp, InternalProjectile projectile) {
        int playersHit = projectile.getHit().size();
        float damageMultiplier = 1;
        if (pveMasterUpgrade2) {
            if (playersHit == 1) {
                damageMultiplier = 1 + master2FirstHitDamagePercent.getCalculatedValue() / 100;
            } else {
                // soft cap of 100 consecutive hits
                damageMultiplier = 1 + (master2FirstHitDamagePercent.getCalculatedValue() + Math.clamp(playersHit, 0, 100) * master2DamagePerHitPercent.getCalculatedValue()) / 100;
            }
            EffectUtils.displayParticle(Particle.ENCHANTED_HIT, hit.getLocation().add(0, 1.2, 0), 5, .25, .25, .25, 0);
        }

        return hit.addInstance(InstanceBuilder
                .damage()
                .ability(this)
                .source(wp)
                .min(damageValues.boltDamage.getMinValue() * damageMultiplier)
                .max(damageValues.boltDamage.getMaxValue() * damageMultiplier)
                .crit(damageValues.boltDamage)
        );
    }

    @Override
    protected boolean shouldEndProjectileOnHit(@Nonnull InternalProjectile projectile, WarlordsEntity wp) {
        return false;
    }

    @Override
    protected boolean shouldEndProjectileOnHit(@Nonnull InternalProjectile projectile, Block block) {
        return true;
    }

    @Override
    protected void onNonCancellingHit(@Nonnull InternalProjectile projectile, @Nonnull WarlordsEntity hit, @Nonnull Location impactLocation) {
        WarlordsEntity wp = projectile.getShooter();
        if (!projectile.getHit().contains(hit)) {
            getProjectiles(projectile).forEach(p -> p.getHit().add(hit));
            stats.addPlayersHit();
            if (hit.onHorse()) {
                stats.addNumberOfDismounts();
            }
            Utils.playGlobalSound(impactLocation, "shaman.lightningbolt.impact", 2, 1);
            hit(hit, wp, projectile);

            //reducing chain cooldown
            if (!(wp.isInPve() && projectile.getHit().size() > 2)) {
                for (ChainLightning chainLightning : wp.getAbilitiesMatching(ChainLightning.class)) {
                    chainLightning.subtractCurrentCooldown(2);
                }
            }
        }
    }

    @Override
    protected Location modifyProjectileStartingLocation(WarlordsEntity shooter, Location startingLocation) {
        return new LocationBuilder(startingLocation.clone()).addY(-.1);
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(damageValues.boltDamage, cooldownReduction, maxDistance);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("energy"), masterStat("shotsFired"));
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("energyCost"), master2FirstHitDamagePercent, master2DamagePerHitPercent);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new LightningBoltBranch(abilityTree, this);
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public LightningBoltStats getAbilityStats() {
        return stats;
    }

    public float getCooldownReduction() {
        return cooldownReduction;
    }

    public void setCooldownReduction(float cooldownReduction) {
        this.cooldownReduction = cooldownReduction;
    }

    public int explode(@Nonnull InternalProjectile projectile, WarlordsEntity wp) {
        Location currentLocation = projectile.getCurrentLocation();
        EffectUtils.displayParticle(Particle.EXPLOSION, currentLocation, 1, 0, 0, 0, 0);
        int playersHit = 0;
        float hitbox = this.splash.getCalculatedValue();
        for (WarlordsEntity enemy : PlayerFilter.entitiesAround(currentLocation, hitbox, hitbox, hitbox).aliveEnemiesOf(wp).excluding(projectile.getHit())) {
            getProjectiles(projectile).forEach(p -> p.getHit().add(enemy));
            playersHit++;
            if (enemy.onHorse()) {
                stats.addNumberOfDismounts();
            }
            Utils.playGlobalSound(enemy.getLocation(), "shaman.lightningbolt.impact", 2, 1);
            //hitting player
            hit(enemy, wp, projectile);
            //reducing chain cooldown
            if (!(wp.isInPve() && projectile.getHit().size() > 2)) {
                for (ChainLightning chainLightning : wp.getAbilitiesMatching(ChainLightning.class)) {
                    chainLightning.subtractCurrentCooldown(cooldownReduction);
                }
            }
        }
        return playersHit;
    }

    public FloatModifiable getMaster2FirstHitDamagePercent() {
        return master2FirstHitDamagePercent;
    }

    public FloatModifiable getMaster2DamagePerHitPercent() {
        return master2DamagePerHitPercent;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable boltDamage = new Value.RangedValueCritable(252, 340, 25, 180);

        private List<Value> values = List.of(boltDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.boltDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("boltDamage"), Value.RangedValueCritable.class);
            this.values = List.of(boltDamage);
        }

        public Value.RangedValueCritable getBoltDamage() {
            return boltDamage;
        }

    }

    public static class LightningBoltStats extends AbstractPiercingProjectileStats<LightningBolt, LightningBoltStats> {

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.removeIf(abilityStatDisplay -> abilityStatDisplay.name().equals("Direct Hits"));
            return statsDisplay;
        }

        @Override
        public LightningBoltStats merge(LightningBoltStats other, int multiplier) {
            LightningBoltStats stats = super.merge(other, multiplier);
            return stats;
        }

        @Override
        public Class<LightningBoltStats> getClazz() {
            return LightningBoltStats.class;
        }

        @Override
        public LightningBoltStats create() {
            return new LightningBoltStats();
        }

    }

}
