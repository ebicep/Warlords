package com.ebicep.warlords.abilities;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.abilities.internal.AbilityStats;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractAbilityStats;
import com.ebicep.warlords.abilities.internal.AbstractBeaconAbility;
import com.ebicep.warlords.abilities.internal.icon.BlueAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.effects.circle.CircleEffect;
import com.ebicep.warlords.effects.circle.LineEffect;
import com.ebicep.warlords.game.Team;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.mobs.bosses.bossabilities.ChasingOrbsAbility;
import com.ebicep.warlords.pve.mobs.flags.BossLike;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.arcanist.luminary.SanctifiedBeaconBranch;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.*;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SanctifiedBeacon extends AbstractBeaconAbility<SanctifiedBeacon, SanctifiedBeacon.SanctifiedBeaconData> implements BlueAbilityIcon, AbilityStats<SanctifiedBeacon, SanctifiedBeacon.SanctifiedBeaconStats> {

    private final SanctifiedBeaconStats stats = new SanctifiedBeaconStats();
    private int maxAllies = 2;
    private int critMultiplierReducedBy = 25;
    private int hexIntervalTicks = 60;
    private int stacksGranted = 1;
    private float damageReductionPve = 25;

    private ChasingOrbsAbility chasingItemDamage;
    private ChasingOrbsAbility chasingItemHealing;
    private FloatModifiable masterProjectileCount;
    private FloatModifiable masterProjectileHealing;
    private FloatModifiable masterProjectileDamage;
    private FloatModifiable masterDamageIntervalTicks;
    private FloatModifiable masterHealIntervalTicks;
    private FloatModifiable master2CritMultiplier;
    private FloatModifiable master2KnockbackReductionPercent;
    private FloatModifiable master2SlowPercent;

    public SanctifiedBeacon() {
        super(AbstractAbilityBuilder.create("sanctifiedBeacon").pvp());
    }

    public SanctifiedBeacon(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.maxAllies = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("maxAllies"), int.class);
        this.critMultiplierReducedBy = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("critMultiplierReducedBy"), int.class);
        this.hexIntervalTicks = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("hexIntervalTicks"), int.class);
        this.stacksGranted = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("stacksGranted"), int.class);
        this.damageReductionPve = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageReductionPve"), float.class);
        this.masterProjectileCount = loadUpgradeValue("master.projectileCount");
        this.masterProjectileHealing = loadUpgradeValue("master.projectileHealing");
        this.masterProjectileDamage = loadUpgradeValue("master.projectileDamage");
        this.masterDamageIntervalTicks = loadUpgradeValue("master.damageIntervalTicks");
        this.masterHealIntervalTicks = loadUpgradeValue("master.healIntervalTicks");
        this.master2CritMultiplier = loadUpgradeValue("master2.critMultiplier");
        this.master2KnockbackReductionPercent = loadUpgradeValue("master2.knockbackReductionPercent");
        this.master2SlowPercent = loadUpgradeValue("master2.slowPercent");
    }

    @Override
    public List<Object> getDescriptionVariables() {
        String stackSuffix = stacksGranted != 1 ? "s" : "";
        if (inPve) {
            return List.of(
                    tickDuration,
                    radius,
                    damageReductionPve,
                    maxAllies,
                    stacksGranted,
                    stackSuffix,
                    hexIntervalTicks,
                    getMaxBeaconsAtATime()
            );
        }
        return List.of(
                tickDuration,
                radius,
                critMultiplierReducedBy,
                maxAllies,
                stacksGranted,
                stackSuffix,
                hexIntervalTicks,
                getMaxBeaconsAtATime()
        );
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterStat("hitbox"),
                masterProjectileCount,
                masterProjectileHealing,
                masterProjectileDamage,
                masterStat("hexInterval")
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(
                master2Stat("hitbox"),
                master2CritMultiplier,
                master2KnockbackReductionPercent,
                master2Stat("damageReductionPve"),
                master2SlowPercent
        );
    }

    @Override
    public Class<SanctifiedBeaconData> getDataClass() {
        return SanctifiedBeaconData.class;
    }

    @Override
    public LineEffect getLineEffect(Location target) {
        return new LineEffect(target.clone().add(0, 0.5, 0), Particle.DUST, new Particle.DustOptions(Color.fromRGB(150, 8, 80), 1));
    }

    @Override
    public SanctifiedBeaconData getDataObject(WarlordsEntity wp, ItemDisplay beacon, Location groundLocation, CircleEffect effect, float radius) {
        ItemStack allyItem = new ItemStack(pveMasterUpgrade ? Material.NETHERITE_SWORD : Material.LIME_STAINED_GLASS);
        ItemDisplay allyCrystal = spawnBeaconDisplay(groundLocation.clone().add(0, 2, 0), allyItem);
        ItemDisplay enemyCrystal = spawnBeaconDisplay(groundLocation.clone().add(0, 2, 0), new ItemStack(Material.BROWN_STAINED_GLASS_PANE));
        SanctifiedBeaconData data = new SanctifiedBeaconData(beacon, groundLocation, effect, radius, allyCrystal, enemyCrystal, wp.getTeam());
        data.refreshCrystalVisibility(wp);
        return data;
    }

    @Override
    public String getAbbreviation() {
        return "BEACON";
    }

    @Override
    protected void onRemove(SanctifiedBeaconData data) {
        data.getAllyCrystal().remove();
        data.getEnemyCrystal().remove();
    }

    @Override
    public void whileActive(@Nonnull WarlordsEntity wp, RegularCooldown<SanctifiedBeaconData> cooldown, Integer ticksLeft, Integer ticksElapsed) {
        SanctifiedBeaconData beacon = cooldown.getCooldownObject();
        float rad = beacon.getRadius().getCalculatedValue();
        if (ticksElapsed % 5 == 0) {
            for (WarlordsEntity nearBy : PlayerFilter.entitiesAroundInGame(wp.getGame(), beacon.getGroundLocation(), rad, rad, rad)) {
                if (nearBy.isTeammate(wp)) {
                    if (!pveMasterUpgrade2) {
                        continue;
                    }
                    Optional<RegularCooldown> existing = new CooldownFilter<>(nearBy, RegularCooldown.class)
                            .filterCooldownObject(beacon.getM2Object())
                            .findFirst();
                    if (existing.isPresent()) {
                        existing.get().setTicksLeft(6);
                    } else {
                        RegularCooldown<Object> shadowGardenCooldown = new RegularCooldown<>(
                                "Shadow Garden",
                                null,
                                Object.class,
                                beacon.getM2Object(),
                                wp,
                                CooldownTypes.ABILITY,
                                cooldownManager -> {
                                },
                                // a little longer to make sure there's no gaps in the effect
                                6
                        );
                        shadowGardenCooldown.addModifier(Modifier.MODIFY_OUTGOING_CRIT_MULTIPLIER, (event, currentCritMultiplier) -> {
                            currentCritMultiplier.addModifier(FloatModifiable.ModifierType.ADDITIVE, "Shadow Garden", master2CritMultiplier.getCalculatedValue());
                                }
                        );
                        nearBy.addKnockbackModifier(wp, "Shadow Garden", -master2KnockbackReductionPercent.getCalculatedValue(), shadowGardenCooldown);
                        nearBy.getCooldownManager().addCooldown(shadowGardenCooldown);
                    }
                } else {
                    Optional<RegularCooldown> existing = new CooldownFilter<>(nearBy, RegularCooldown.class)
                            .filterCooldownObject(beacon)
                            .findFirst();
                    if (existing.isPresent()) {
                        existing.get().setTicksLeft(6);
                    } else {
                        boolean[] crit = {false};
                        RegularCooldown<SanctifiedBeaconData> enemyCooldown = new RegularCooldown<>(
                                name,
                                null,
                                SanctifiedBeaconData.class,
                                beacon,
                                wp,
                                CooldownTypes.ABILITY,
                                cooldownManager -> {},
                                6 // a little longer to make sure there's no gaps in the effect
                        );
                        enemyCooldown.addModifier(Modifier.MODIFY_OUTGOING_CRIT_MULTIPLIER_POST_CALC, (event, currentDamageValue, isCrit, critChance, critMultiplier) -> {
                            crit[0] = isCrit;
                            if (isCrit) {
                                stats.critsReduced++;
                            }
                                }
                        );
                        String modifierName = name + " " + Integer.toHexString(enemyCooldown.hashCode());
                        enemyCooldown.addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                                    if (crit[0]) { // TODO unscuff
                                        currentDamageValue.addModifier(
                                                FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, modifierName,
                                                -critMultiplierReducedBy / 100f,
                                                contribution -> stats.critDamageReduced += Math.abs(contribution)
                                        );
                                    }
                                    if (wp.isInPve()) {
                                        currentDamageValue.addModifier(
                                                FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, modifierName,
                                                convertToDivisionDecimal(damageReductionPve)
                                        );
                                    }
                                }
                        );
                        nearBy.getCooldownManager().addCooldown(enemyCooldown);
                        if (pveMasterUpgrade2) {
                            if (nearBy instanceof WarlordsNPC npc && npc.getMob() instanceof BossLike) {
                                return;
                            }
                            nearBy.getSpeed().removeModifier(name);
                            nearBy.addSpeedModifier(wp, name, -master2SlowPercent.getCalculatedValue(), 9999);
                        }
                    }
                }
            }
        }
        ItemDisplay crystal = beacon.getAllyCrystal();
        Location orbitLocation = crystal.getLocation().clone().add(0, -4, 0);
        chasingItemDamage = new ChasingOrbsAbility(wp, Math.min(masterProjectileCount.getRoundedValue(), wp.getGame().playersCount()), 40, 0.6, 3, masterProjectileDamage.getRoundedValue(), 0, Material.AMETHYST_SHARD, 0.7f, false, orbitLocation);
        chasingItemHealing = new ChasingOrbsAbility(wp, masterProjectileCount.getRoundedValue(), 40, 0.6, 3, masterProjectileHealing.getRoundedValue(), 0, Material.LIME_STAINED_GLASS, 0.7f, true, orbitLocation);
        if (ticksElapsed % 2 == 0) {
            Location crystalLocation = crystal.getLocation();
            crystalLocation.setYaw(crystalLocation.getYaw() + 10);
            crystal.teleport(crystalLocation);
            Location enemyCrystalLocation = beacon.getEnemyCrystal().getLocation();
            enemyCrystalLocation.setYaw(crystalLocation.getYaw());
            beacon.getEnemyCrystal().teleport(enemyCrystalLocation);
        }
        if (ticksElapsed % 20 == 0) {
            beacon.refreshCrystalVisibility(wp);
        }
        if (ticksElapsed % hexIntervalTicks == 0) {
            for (WarlordsEntity ally : PlayerFilter.entitiesAroundInGame(wp.getGame(), beacon.getGroundLocation(), rad, rad, rad)
                                                   .aliveTeammatesOf(wp)
                                                   .closestFirst(beacon.getGroundLocation())
                                                   .limit(maxAllies)) {
                EffectUtils.playParticleLinkAnimation(crystal.getLocation().clone().add(0, .5, 0), ally.getLocation(), 20, 200, 20, 2);
                for (int i = 0; i < stacksGranted; i++) {
                    MercifulHex.giveMercifulHex(wp, ally);
                }
                stats.hexesGiven++;

            }
            Utils.playGlobalSound(crystal.getLocation(), Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 1, 2);
            EffectUtils.playCircularEffectAround(wp.getGame(), crystal.getLocation(), Particle.TOTEM_OF_UNDYING, 3, 1, 0.15, 4, 1, 4);
            EffectUtils.playCircularEffectAround(wp.getGame(), crystal.getLocation(), Particle.HAPPY_VILLAGER, 1, 1, 0.1, 8, 1, 3);
        }
        if (pveMasterUpgrade) {
            if (ticksElapsed % Math.max(1, masterDamageIntervalTicks.getRoundedValue()) == 0) {
                chasingItemDamage.start(wp.getGame());
            } else if (ticksElapsed % Math.max(1, masterHealIntervalTicks.getRoundedValue()) == 0) {
                chasingItemHealing.start(wp.getGame());
            }
        }
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new SanctifiedBeaconBranch(abilityTree, this);
    }

    @Override
    public SanctifiedBeaconStats getAbilityStats() {
        return stats;
    }

    public int getCritMultiplierReducedBy() {
        return critMultiplierReducedBy;
    }

    public void setCritMultiplierReducedBy(int critMultiplierReducedBy) {
        this.critMultiplierReducedBy = critMultiplierReducedBy;
    }

    public int getHexIntervalTicks() {
        return hexIntervalTicks;
    }

    public void setHexIntervalTicks(int hexIntervalTicks) {
        this.hexIntervalTicks = hexIntervalTicks;
    }

    public float getDamageReductionPve() {
        return damageReductionPve;
    }

    public void setDamageReductionPve(float damageReductionPve) {
        this.damageReductionPve = damageReductionPve;
    }

    public int getStacksGranted() {
        return stacksGranted;
    }

    public void setStacksGranted(int stacksGranted) {
        this.stacksGranted = stacksGranted;
    }

    public FloatModifiable getMasterProjectileCount() {
        return masterProjectileCount;
    }

    public FloatModifiable getMasterProjectileHealing() {
        return masterProjectileHealing;
    }

    public FloatModifiable getMasterProjectileDamage() {
        return masterProjectileDamage;
    }

    public FloatModifiable getMasterDamageIntervalTicks() {
        return masterDamageIntervalTicks;
    }

    public FloatModifiable getMasterHealIntervalTicks() {
        return masterHealIntervalTicks;
    }

    public FloatModifiable getMaster2CritMultiplier() {
        return master2CritMultiplier;
    }

    public FloatModifiable getMaster2KnockbackReductionPercent() {
        return master2KnockbackReductionPercent;
    }

    public FloatModifiable getMaster2SlowPercent() {
        return master2SlowPercent;
    }

    public static class SanctifiedBeaconData extends AbstractBeaconAbility.BeaconData {

        private final ItemDisplay allyCrystal;
        private final ItemDisplay enemyCrystal;
        private final Team ownerTeam;

        private final Object m2Object = new Object();

        public SanctifiedBeaconData(
                ItemDisplay beacon,
                Location groundLocation,
                CircleEffect effect,
                float radius,
                ItemDisplay allyCrystal,
                ItemDisplay enemyCrystal,
                Team ownerTeam
        ) {
            super(beacon, groundLocation, effect, radius);
            this.allyCrystal = allyCrystal;
            this.enemyCrystal = enemyCrystal;
            this.ownerTeam = ownerTeam;
        }

        public void refreshCrystalVisibility(WarlordsEntity owner) {
            owner.getGame().forEachOnlinePlayerWithoutSpectators((player, team) -> {
                if (team == ownerTeam) {
                    if (!player.canSee(allyCrystal)) {
                        player.showEntity(Warlords.getInstance(), allyCrystal);
                    }
                    if (player.canSee(enemyCrystal)) {
                        player.hideEntity(Warlords.getInstance(), enemyCrystal);
                    }
                } else {
                    if (player.canSee(allyCrystal)) {
                        player.hideEntity(Warlords.getInstance(), allyCrystal);
                    }
                    if (!player.canSee(enemyCrystal)) {
                        player.showEntity(Warlords.getInstance(), enemyCrystal);
                    }
                }
            });
        }

        public ItemDisplay getAllyCrystal() {
            return allyCrystal;
        }

        public ItemDisplay getEnemyCrystal() {
            return enemyCrystal;
        }

        public Object getM2Object() {
            return m2Object;
        }

    }

    public static class SanctifiedBeaconStats extends AbstractAbilityStats<SanctifiedBeacon, SanctifiedBeaconStats> {

        @Field("hexes_given")
        private int hexesGiven = 0;

        @Field("crits_reduced")
        private int critsReduced = 0;

        @Field("crit_damage_reduced")
        private float critDamageReduced = 0;

        @Override
        public Class<SanctifiedBeaconStats> getClazz() {
            return SanctifiedBeaconStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Hexes Given", hexesGiven));
            statsDisplay.add(new AbilityStatDisplay("Crits Reduced", critsReduced));
            statsDisplay.add(new AbilityStatDisplay("Crit Damage Reduced", critDamageReduced));
            return statsDisplay;
        }

        @Override
        public SanctifiedBeaconStats merge(SanctifiedBeaconStats other, int multiplier) {
            SanctifiedBeaconStats stats = super.merge(other, multiplier);
            stats.hexesGiven = this.hexesGiven + other.hexesGiven * multiplier;
            stats.critsReduced = this.critsReduced + other.critsReduced * multiplier;
            stats.critDamageReduced = this.critDamageReduced + other.critDamageReduced * multiplier;
            return stats;
        }

        @Override
        public SanctifiedBeaconStats create() {
            return new SanctifiedBeaconStats();
        }

    }

}
