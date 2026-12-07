package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.paladin.avenger.HolyRadianceBranchAvenger;
import com.ebicep.warlords.util.bukkit.LocationUtils;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.List;

public class HolyRadianceAvenger extends AbstractHolyRadiance implements Heals<HolyRadianceAvenger.HealingValues> {

    public static final ItemStack ITEM_STACK = new ItemStack(Material.PITCHER_PLANT);
    private final HealingValues healingValues = new HealingValues();
    private float markDurationSeconds = 8f;
    private int markRadius = 15;
    private float energyDrainPerSecond = 8;
    private FloatModifiable masterStrikeDamagePercent;
    private FloatModifiable masterDamageReductionPercent;
    private FloatModifiable masterMarkRadius;
    private FloatModifiable master2DamageTakenPercent;
    private FloatModifiable master2MarkRadius;

    public HolyRadianceAvenger() {
        super(AbstractAbilityBuilder.create("holyRadianceAvenger").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.markDurationSeconds = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("markDurationSeconds"), float.class);
        this.markRadius = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("markRadius"), int.class);
        this.energyDrainPerSecond = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("energyDrainPerSecond"), float.class);
        this.masterStrikeDamagePercent = loadUpgradeValue("master.strikeDamagePercent");
        this.masterDamageReductionPercent = loadUpgradeValue("master.damageReductionPercent");
        this.masterMarkRadius = loadUpgradeValue("master.markRadius");
        this.master2DamageTakenPercent = loadUpgradeValue("master2.damageTakenPercent");
        this.master2MarkRadius = loadUpgradeValue("master2.markRadius");
    }

    @Override
    public Value.RangedValueCritable getRadianceHealing() {
        return healingValues.radianceHealing;
    }

    @Override
    public List<WarlordsEntity> chain(WarlordsEntity wp) {
        if (pveMasterUpgrade || pveMasterUpgrade2) {
            List<WarlordsEntity> targets = PlayerFilter.entitiesAround(wp, (pveMasterUpgrade ? masterMarkRadius : master2MarkRadius).getCalculatedValue()).aliveEnemiesOf(wp).toList();
            for (WarlordsEntity markTarget : targets) {
                Utils.playGlobalSound(wp.getLocation(), "paladin.consecrate.activation", 2, 0.65f);
                EffectUtils.playParticleLinkAnimation(wp.getLocation(), markTarget.getLocation(), 255, 50, 0, 1);
                EffectUtils.playChainAnimation(wp, markTarget, ITEM_STACK, 8);
                aoeMark(wp, markTarget);
            }
            return targets;
        }
        for (WarlordsEntity markTarget : PlayerFilter.entitiesAround(wp, markRadius, markRadius, markRadius).aliveEnemiesOf(wp).lookingAtFirst(wp).limit(1)) {
            if (!LocationUtils.isLookingAtMark(wp, markTarget) || !LocationUtils.hasLineOfSight(wp, markTarget)) {
                wp.sendMessage(Component.text("Your mark was out of range or you did not target a player!", NamedTextColor.RED));
                continue;
            }
            Utils.playGlobalSound(wp.getLocation(), "paladin.consecrate.activation", 2, 0.65f);
            EffectUtils.playParticleLinkAnimation(wp.getLocation(), markTarget.getLocation(), 255, 50, 0, 1);
            EffectUtils.playChainAnimation(wp, markTarget, ITEM_STACK, 8);
            mark(wp, markTarget);
            return List.of(markTarget);
        }
        return Collections.emptyList();
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(healingValues.radianceHealing, markDurationSeconds, energyDrainPerSecond, markRadius);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStrikeDamagePercent, masterDamageReductionPercent);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2DamageTakenPercent);
    }

    private void mark(WarlordsEntity wp, WarlordsEntity markTarget) {
        wp.sendMessage(WarlordsEntity.GIVE_ARROW_GREEN.append(Component.text(" Your ", NamedTextColor.GRAY))
                                                      .append(Component.text("Avenger's Mark", NamedTextColor.YELLOW))
                                                      .append(Component.text(" marked " + markTarget.getName() + "!", NamedTextColor.GRAY)));
        markTarget.sendMessage(WarlordsEntity.RECEIVE_ARROW_RED.append(Component.text(" You have been cursed with ", NamedTextColor.GRAY))
                                                               .append(Component.text("Avenger's Mark", NamedTextColor.YELLOW))
                                                               .append(Component.text(" by " + wp.getName() + "!", NamedTextColor.GRAY)));
        RadianceData radianceData = new RadianceData();
        markTarget.getCooldownManager().removeCooldown(RadianceData.class, false);
        markTarget.getCooldownManager().addCooldown(new RegularCooldown<>(
                "Avenger's Mark",
                "AVE MARK",
                RadianceData.class,
                radianceData,
                wp,
                CooldownTypes.HIGH_LEVEL_DEBUFF,
                cooldownManager -> {
                },
                Math.round(markDurationSeconds * 20),
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 16 == 0) {
                        EffectUtils.playCylinderAnimation(markTarget.getLocation(), 1, 250, 25, 25, 6, 5, .4);
                    }
                })
        ).addModifier(Modifier.ENERGY_GAIN_PER_TICK,
                energyGainPerTick -> energyGainPerTick.addModifier(FloatModifiable.ModifierType.ADDITIVE, "Avenger's Mark", -energyDrainPerSecond / 20f)
        ));
    }

    private void aoeMark(WarlordsEntity giver, WarlordsEntity target) {
        RadianceData radianceData = new RadianceData();
        target.getCooldownManager().removeCooldownByName("Strike Priority");
        AbstractStrike.giveStrikePriority(giver, target, Math.round(markDurationSeconds * 20));
        target.getCooldownManager().removeCooldown(RadianceData.class, false);
        target.getCooldownManager().addCooldown(new RegularCooldown<>(
                "Avenger's Mark",
                "AVE MARK",
                RadianceData.class,
                radianceData,
                giver,
                CooldownTypes.LOW_LEVEL_DEBUFF,
                cooldownManager -> {
                },
                Math.round(markDurationSeconds * 20),
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % 16 == 0) {
                        EffectUtils.playCylinderAnimation(target.getLocation(), 1, 250, 25, 25, 8, 6, .3);
                    }
                })
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                    if (pveMasterUpgrade) {
                        currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, 1 - masterDamageReductionPercent.getCalculatedValue() / 100);
                    }
                }
        ).addModifier(Modifier.INCOMING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                    if (pveMasterUpgrade && event.getCause().equals("Avenger's Strike")) {
                        currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Avenger's Mark", 1 + masterStrikeDamagePercent.getCalculatedValue() / 100);
                    }
                    if (pveMasterUpgrade2) {
                        currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, "Avenger's Mark", 1 + master2DamageTakenPercent.getCalculatedValue() / 100);
                    }
                }
        ));
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new HolyRadianceBranchAvenger(abilityTree, this);
    }

    @Override
    public HealingValues getHealValues() {
        return healingValues;
    }

    public float getEnergyDrainPerSecond() {
        return energyDrainPerSecond;
    }

    public void setEnergyDrainPerSecond(float energyDrainPerSecond) {
        this.energyDrainPerSecond = energyDrainPerSecond;
    }

    public void setMarkDuration(float markDurationSeconds) {
        this.markDurationSeconds = markDurationSeconds;
    }

    public FloatModifiable getMasterStrikeDamagePercent() {
        return masterStrikeDamagePercent;
    }

    public FloatModifiable getMasterDamageReductionPercent() {
        return masterDamageReductionPercent;
    }

    public FloatModifiable getMasterMarkRadius() {
        return masterMarkRadius;
    }

    public FloatModifiable getMaster2DamageTakenPercent() {
        return master2DamageTakenPercent;
    }

    public FloatModifiable getMaster2MarkRadius() {
        return master2MarkRadius;
    }

    public static class HealingValues implements Value.ValueHolder {

        private Value.RangedValueCritable radianceHealing = new Value.RangedValueCritable(582, 760, 15, 175);

        private List<Value> values = List.of(radianceHealing);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.radianceHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(),
                    builder.getAppendedFieldNameHealing("radianceHealing"),
                    Value.RangedValueCritable.class
            );
            this.values = List.of(radianceHealing);
        }

    }

    public static class RadianceData {

        private final int timesWrathReduced = 0;

    }

}
