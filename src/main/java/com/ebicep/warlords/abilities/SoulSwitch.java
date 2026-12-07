package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.BlueAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsPlayerSwapEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.flags.BossLike;
import com.ebicep.warlords.pve.mobs.flags.DynamicFlags;
import com.ebicep.warlords.pve.mobs.flags.Unswappable;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.rogue.assassin.SoulSwitchBranch;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SoulSwitch extends AbstractAbility implements BlueAbilityIcon, HitBox, Heals<SoulSwitch.HealingValues>, AbilityStats<SoulSwitch, SoulSwitch.SoulSwitchStats> {

    private final SoulSwitchStats stats = new SoulSwitchStats();
    private final HealingValues healingValues = new HealingValues();
    private FloatModifiable radius = new FloatModifiable(13);
    private FloatModifiable radiusFlag = new FloatModifiable(3.5f);
    private float verticalLimit;
    private float verticalLimitFlag;
    private int blindnessTicks = 30;
    private int damageReduction;
    private int damageReductionTickDuration;
    // pve
    private int invisTicks = 30;
    private int decoyMaxTicksLived = 60;

    private boolean canSwitchToCarrier = false;
    private FloatModifiable masterDamageReductionPercent;
    private FloatModifiable masterInvisibilityTicks;
    private FloatModifiable masterSpeedPercent;
    private FloatModifiable masterSpeedRadius;
    private FloatModifiable masterSpeedTicks;
    private Value.RangedValue master2Damage;
    private FloatModifiable master2ExplosionRadius;
    private FloatModifiable master2CritChance;
    private FloatModifiable master2CritChanceTicks;

    public SoulSwitch() {
        super(AbstractAbilityBuilder.create("soulSwitch").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.radius = new FloatModifiable(ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("radius"), float.class));
        this.radiusFlag = new FloatModifiable(ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("radiusFlag"), float.class));
        this.verticalLimit = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("verticalLimit"), float.class);
        this.verticalLimitFlag = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("verticalLimitFlag"), float.class);
        this.blindnessTicks = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("blindnessTicks"), int.class);
        this.decoyMaxTicksLived = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("decoyMaxTicksLived"), int.class);
        this.invisTicks = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("invisTicks"), int.class);
        this.damageReduction = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageReduction"), int.class);
        this.damageReductionTickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageReductionTickDuration"), int.class);
        this.masterDamageReductionPercent = loadUpgradeValue("master.damageReductionPercent");
        this.masterInvisibilityTicks = loadUpgradeValue("master.invisibilityTicks");
        this.masterSpeedPercent = loadUpgradeValue("master.speedPercent");
        this.masterSpeedRadius = loadUpgradeValue("master.speedRadius");
        this.masterSpeedTicks = loadUpgradeValue("master.speedTicks");
        this.master2Damage = loadUpgradeRange("master2.damage");
        this.master2ExplosionRadius = loadUpgradeValue("master2.explosionRadius");
        this.master2CritChance = loadUpgradeValue("master2.critChance");
        this.master2CritChanceTicks = loadUpgradeValue("master2.critChanceTicks");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        float maxHorizontal = wp.hasFlag() ? radiusFlag.getCalculatedValue() : radius.getCalculatedValue();
        float maxVertical = wp.hasFlag() ? verticalLimitFlag : verticalLimit;
        for (WarlordsEntity swapTarget : PlayerFilter
                .entitiesAround(wp.getLocation(), maxHorizontal, maxVertical, maxHorizontal)
                .aliveEnemiesOf(wp)
                .requireLineOfSight(wp)
                .lookingAtFirst(wp)
        ) {
            if (!canSwitchToCarrier && swapTarget.getCarriedFlag() != null) {
                wp.sendMessage(Component.text(" You cannot Soul Switch with a player holding the flag!", NamedTextColor.RED));
                continue;
            }
            if (swapTarget instanceof WarlordsNPC warlordsNPC) {
                AbstractMob mob = warlordsNPC.getMob();
                if (mob instanceof Unswappable || mob.getDynamicFlags().contains(DynamicFlags.UNSWAPPABLE) || mob instanceof BossLike) {
                    wp.sendMessage(Component.text("You cannot Soul Switch with that mob!", NamedTextColor.RED));
                    continue;
                }
            }

            Location swapLocation = swapTarget.getLocation();
            Location ownLocation = wp.getLocation();
            Location start = new Location(wp.getWorld(), ownLocation.getX(), ownLocation.getY(), ownLocation.getZ(), swapLocation.getYaw(), swapLocation.getPitch());
            Location end = new Location(swapLocation.getWorld(), swapLocation.getX(), swapLocation.getY(), swapLocation.getZ(), ownLocation.getYaw(), ownLocation.getPitch());
            WarlordsPlayerSwapEvent playerSwapEvent = new WarlordsPlayerSwapEvent(wp, swapTarget, start, end);
            Bukkit.getPluginManager().callEvent(playerSwapEvent);
            if (playerSwapEvent.isCancelled()) {
                return true;
            }

            // effects
            Utils.playGlobalSound(wp.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 2, 1.5f);
            EffectUtils.playCylinderAnimation(swapLocation, 1.05, Particle.CLOUD, 1);
            EffectUtils.playCylinderAnimation(ownLocation, 1.05, Particle.CLOUD, 1);

            // teleporting
            swapTarget.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, blindnessTicks, 0, true, false));
            swapTarget.sendMessage(WarlordsEntity.RECEIVE_ARROW_RED
                    .append(Component.text(" You've been Soul Swapped by ", NamedTextColor.GRAY))
                    .append(Component.text(wp.getName(), NamedTextColor.YELLOW))
                    .append(Component.text("!", NamedTextColor.GRAY)));
            swapTarget.teleport(start);
            wp.sendMessage(WarlordsEntity.GIVE_ARROW_GREEN
                    .append(Component.text(" You swapped with ", NamedTextColor.GRAY))
                    .append(Component.text(swapTarget.getName(), NamedTextColor.YELLOW))
                    .append(Component.text("!", NamedTextColor.GRAY)));
            wp.teleport(end);

            wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                    "Soul Switch Res",
                    "SWITCH",
                    SoulSwitch.class,
                    null,
                    wp,
                    CooldownTypes.BUFF,
                    cooldownManager -> {},
                    damageReductionTickDuration
            ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, convertToDivisionDecimal(damageReduction));
                    }
            ));
            if (swapTarget instanceof WarlordsNPC npc) {
                PveOption pveOption = wp.getGame().getOption(PveOption.class).stream().findFirst().orElse(null);
                if (pveOption != null) {
                    wp.addInstance(InstanceBuilder
                            .healing()
                            .ability(this)
                            .source(wp)
                            .value(healingValues.switchHealing)
                    );
                    wp.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 30, 0, true, false));
                    npc.die(npc, WarlordsDeathEvent.DeathInfoBuilder.create().setForced(true));

                    if (pveMasterUpgrade2) {
                        EffectUtils.displayParticle(Particle.EXPLOSION, swapTarget.getLocation(), 2);
                        Utils.playGlobalSound(swapTarget.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 2, 0.8f);
                        PlayerFilter.entitiesAround(swapLocation, master2ExplosionRadius.getCalculatedValue())
                                    .aliveEnemiesOf(wp)
                                    .forEach(enemy -> enemy.addInstance(InstanceBuilder
                                            .damage()
                                            .cause("Soul Burst")
                                            .source(wp)
                                            .min(master2Damage.getMinValue())
                                            .max(master2Damage.getMaxValue())
                                            .flags(InstanceFlags.TRUE_DAMAGE)
                                    ));
                        wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                                "Soul Burst",
                                "SOUL",
                                SoulSwitch.class,
                                null,
                                wp,
                                CooldownTypes.ABILITY,
                                cooldownManager -> {},
                                master2CritChanceTicks.getRoundedValue(),
                                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {

                                })
                        ).addModifier(Modifier.MODIFY_OUTGOING_CRIT_CHANCE, (event, currentCritChance) -> {
                            currentCritChance.addModifier(FloatModifiable.ModifierType.ADDITIVE, "Tricky Switch", master2CritChance.getCalculatedValue());
                                }
                        ));
                    }
                }
            }

            if (pveMasterUpgrade) {
                wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                        "Tricky Switch",
                        "SOUL",
                        SoulSwitch.class,
                        null,
                        wp,
                        CooldownTypes.BUFF,
                        cooldownManager -> {},
                        cooldownManager -> wp.removePotionEffect(PotionEffectType.INVISIBILITY),
                        masterInvisibilityTicks.getRoundedValue(),
                        Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                            if (ticksElapsed % 3 == 0) {
                                wp.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, ticksLeft, 0, true, false));
                            }
                        })
                ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, 1 - masterDamageReductionPercent.getCalculatedValue() / 100);
                        }
                ));

                PlayerFilter.entitiesAround(swapLocation, masterSpeedRadius.getCalculatedValue())
                            .aliveTeammatesOf(wp)
                            .forEach(warlordsEntity -> warlordsEntity.addSpeedModifier(wp, "Shadow Burst", masterSpeedPercent.getCalculatedValue(), masterSpeedTicks.getRoundedValue()));

                PlayerFilter.entitiesAround(ownLocation, masterSpeedRadius.getCalculatedValue())
                            .aliveTeammatesOf(wp)
                            .forEach(warlordsEntity -> warlordsEntity.addSpeedModifier(wp, "Shadow Burst", masterSpeedPercent.getCalculatedValue(), masterSpeedTicks.getRoundedValue()));
            }

            return true;
        }

        return false;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(blindnessTicks, damageReduction, damageReductionTickDuration, radius);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterDamageReductionPercent,
                masterInvisibilityTicks.getRoundedValue(),
                masterSpeedPercent,
                masterSpeedRadius,
                masterSpeedTicks.getRoundedValue()
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Damage, master2CritChance, master2CritChanceTicks.getRoundedValue());
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new SoulSwitchBranch(abilityTree, this);
    }

    @Override
    public FloatModifiable getHitBoxRadius() {
        return radius;
    }

    @Override
    public HealingValues getHealValues() {
        return healingValues;
    }

    @Override
    public SoulSwitchStats getAbilityStats() {
        return stats;
    }

    public void setCanSwitchToCarrier(boolean canSwitchToCarrier) {
        this.canSwitchToCarrier = canSwitchToCarrier;
    }

    public int getDamageReduction() {
        return damageReduction;
    }

    public void setDamageReduction(int damageReduction) {
        this.damageReduction = damageReduction;
    }

    public float getVerticalLimit() {
        return verticalLimit;
    }

    public void setVerticalLimit(float verticalLimit) {
        this.verticalLimit = verticalLimit;
    }

    public int getBlindnessTicks() {
        return blindnessTicks;
    }

    public void setBlindnessTicks(int blindnessTicks) {
        this.blindnessTicks = blindnessTicks;
    }

    public int getDecoyMaxTicksLived() {
        return decoyMaxTicksLived;
    }

    public void setDecoyMaxTicksLived(int decoyMaxTicksLived) {
        this.decoyMaxTicksLived = decoyMaxTicksLived;
    }

    public int getInvisTicks() {
        return invisTicks;
    }

    public void setInvisTicks(int invisTicks) {
        this.invisTicks = invisTicks;
    }

    public FloatModifiable getMasterDamageReductionPercent() {
        return masterDamageReductionPercent;
    }

    public FloatModifiable getMasterInvisibilityTicks() {
        return masterInvisibilityTicks;
    }

    public FloatModifiable getMasterSpeedPercent() {
        return masterSpeedPercent;
    }

    public FloatModifiable getMasterSpeedRadius() {
        return masterSpeedRadius;
    }

    public FloatModifiable getMasterSpeedTicks() {
        return masterSpeedTicks;
    }

    public Value.RangedValue getMaster2Damage() {
        return master2Damage;
    }

    public FloatModifiable getMaster2ExplosionRadius() {
        return master2ExplosionRadius;
    }

    public FloatModifiable getMaster2CritChance() {
        return master2CritChance;
    }

    public FloatModifiable getMaster2CritChanceTicks() {
        return master2CritChanceTicks;
    }

    public static class HealingValues implements Value.ValueHolder {

        private Value.RangedValueCritable switchHealing = new Value.RangedValueCritable(300, 500, 15, 175);

        private List<Value> values = List.of(switchHealing);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.switchHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(),
                    builder.getAppendedFieldNameHealing("switchHealing"),
                    Value.RangedValueCritable.class
            );
            this.values = List.of(switchHealing);
        }

        public Value.RangedValueCritable getSwitchHealing() {
            return switchHealing;
        }

    }

    public static class SoulSwitchStats extends AbstractAbilityStats<SoulSwitch, SoulSwitchStats> {

        @Override
        public Class<SoulSwitchStats> getClazz() {
            return SoulSwitchStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            return statsDisplay;
        }

        @Override
        public SoulSwitchStats merge(SoulSwitchStats other, int multiplier) {
            SoulSwitchStats stats = super.merge(other, multiplier);
            return stats;
        }

        @Override
        public SoulSwitchStats create() {
            return new SoulSwitchStats();
        }

    }

}
