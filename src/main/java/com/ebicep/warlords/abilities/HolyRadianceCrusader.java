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
import com.ebicep.warlords.pve.upgrades.paladin.crusader.HolyRadianceBranchCrusader;
import com.ebicep.warlords.util.bukkit.LocationUtils;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HolyRadianceCrusader extends AbstractHolyRadiance implements Heals<HolyRadianceCrusader.HealingValues> {

    private final HealingValues healingValues = new HealingValues();
    private int markRadius = 15;
    private float markDurationSeconds = 8f;
    private int energyPerSecond = 6;
    private int markSpeed = 25;
    private FloatModifiable master2EnergyCostReduction;

    public HolyRadianceCrusader() {
        super(AbstractAbilityBuilder.create("holyRadianceCrusader").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.markRadius = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("markRadius"), int.class);
        this.markDurationSeconds = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("markDurationSeconds"), float.class);
        this.energyPerSecond = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("energyPerSecond"), int.class);
        this.markSpeed = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("markSpeed"), int.class);
        this.master2EnergyCostReduction = loadUpgradeValue("master2.energyCostReduction");
    }

    @Override
    public Value.RangedValueCritable getRadianceHealing() {
        return healingValues.radianceHealing;
    }

    @Override
    public List<WarlordsEntity> chain(WarlordsEntity wp) {
        for (WarlordsEntity markTarget : PlayerFilter
                .entitiesAround(wp, markRadius, markRadius, markRadius)
                .aliveTeammatesOfExcludingSelf(wp)
                .lookingAtFirst(wp)
                .excludingAlliedMobs()
                .limit(1)
        ) {
            if (!LocationUtils.isLookingAtMark(wp, markTarget) || !LocationUtils.hasLineOfSight(wp, markTarget)) {
                wp.sendMessage(Component.text("Your mark was out of range or you did not target a player!", NamedTextColor.RED));
                continue;
            }
            Utils.playGlobalSound(wp.getLocation(), "paladin.consecrate.activation", 2, 0.65f);
            // chain particles
            EffectUtils.playParticleLinkAnimation(wp.getLocation(), markTarget.getLocation(), 255, 170, 0, 1);
            EffectUtils.playChainAnimation(wp, markTarget, new ItemStack(Material.PUMPKIN), 20);
            List<FloatModifiable.FloatModifier> modifiers = new ArrayList<>();
            if (pveMasterUpgrade2) {
                for (AbstractAbility ability : markTarget.getAbilities()) {
                    modifiers.add(ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Unrivalled Radiance", -master2EnergyCostReduction.getCalculatedValue()));
                }
            }
            markTarget.addSpeedModifier(wp, "Crusader Mark Speed", markSpeed, Math.round(markDurationSeconds * 20));
            markTarget.getCooldownManager().addCooldown(new RegularCooldown<>(
                    "Crusader's Mark",
                    "CRUS MARK",
                    HolyRadianceCrusader.class,
                    null,
                    wp,
                    CooldownTypes.BUFF,
                    cooldownManager -> {
                    },
                    cooldownManager -> {
                        if (pveMasterUpgrade2) {
                            modifiers.forEach(FloatModifiable.FloatModifier::forceEnd);
                        }
                    },
                    Math.round(markDurationSeconds * 20),
                    Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                        if (ticksElapsed % 16 == 0) {
                            EffectUtils.playCylinderAnimation(markTarget.getLocation(), 1, 255, 170, 0, 6, 3, .4);
                        }
                    })
            ).addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> energyGainPerTick.addModifier(FloatModifiable.ModifierType.ADDITIVE,
                            "Crusader's Mark", energyPerSecond / 20f
                    )
            ));
            wp.sendMessage(WarlordsEntity.GIVE_ARROW_GREEN.append(Component.text(" Your ", NamedTextColor.GRAY))
                                                          .append(Component.text("Crusader's Mark", NamedTextColor.YELLOW))
                                                          .append(Component.text(" marked " + markTarget.getName() + "!", NamedTextColor.GRAY)));
            markTarget.sendMessage(WarlordsEntity.RECEIVE_ARROW_GREEN.append(Component.text(" You have been granted ", NamedTextColor.GRAY))
                                                                     .append(Component.text("Crusader's Mark", NamedTextColor.YELLOW))
                                                                     .append(Component.text(" by " + wp.getName() + "!", NamedTextColor.GRAY)));
            return List.of(markTarget);
        }
        return Collections.emptyList();
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(healingValues.radianceHealing, markDurationSeconds, energyPerSecond, markSpeed, markRadius);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("energyPerSecond"), masterStat("markSpeed"));
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("energyPerSecond"), master2EnergyCostReduction);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new HolyRadianceBranchCrusader(abilityTree, this);
    }

    @Override
    public HealingValues getHealValues() {
        return healingValues;
    }

    public float getMarkDuration() {
        return markDurationSeconds;
    }

    public void setMarkDuration(float markDurationSeconds) {
        this.markDurationSeconds = markDurationSeconds;
    }

    public int getEnergyPerSecond() {
        return energyPerSecond;
    }

    public void setEnergyPerSecond(int energyPerSecond) {
        this.energyPerSecond = energyPerSecond;
    }

    public int getMarkSpeed() {
        return markSpeed;
    }

    public void setMarkSpeed(int markSpeed) {
        this.markSpeed = markSpeed;
    }

    public FloatModifiable getMaster2EnergyCostReduction() {
        return master2EnergyCostReduction;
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

}
