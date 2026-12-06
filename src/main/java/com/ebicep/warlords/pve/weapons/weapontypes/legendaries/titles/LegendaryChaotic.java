package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.annotation.Transient;

import java.util.*;

public class LegendaryChaotic extends AbstractLegendaryWeapon implements Listener, LibraryArchivesTitle {

    @Transient
    private int stackDurationTicks;

    @Transient
    private int critChancePerStack;
    @Transient
    private int critMultiplierPerStack;
    @Transient
    private float critMultiplierPerStackPerLevel;
    @Transient
    private int maxStacks;
    @Transient
    private float maxStacksPerLevel;

    @Transient
    public List<String> abilityNames;
    @Transient
    private RegularCooldown<LegendaryChaotic> cooldown = null;
    @Transient
    private int stacks = 0;

    public LegendaryChaotic() {
    }

    public LegendaryChaotic(UUID uuid) {
        super(uuid);
    }

    public LegendaryChaotic(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void cleanup() {
        super.cleanup();
        abilityNames = null;
        cooldown = null;
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        critChancePerStack = getValue("critChancePerStack", int.class);
        critMultiplierPerStack = getValue("critMultiplierPerStack", int.class);
        critMultiplierPerStackPerLevel = getValue("critMultiplierPerStackPerLevel", float.class);
        maxStacks = getValue("maxStacks", int.class);
        maxStacksPerLevel = getValue("maxStacksPerLevel", float.class);
        stackDurationTicks = getValue("stackDurationTicks", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                critChancePerStack,
                critMultiplierPerStack + critMultiplierPerStackPerLevel * titleLevel,
                maxStacks + maxStacksPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.CHAOTIC;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        abilityNames = player.getAbilities().stream().map(AbstractAbility::getName).toList();
        cooldown = null;
        stacks = 0;
    }

    @EventHandler
    public void onFinalDamageHeal(WarlordsDamageHealingFinalEvent event) {
        if (event.isHealingInstance()) {
            return;
        }
        if (!Objects.equals(event.getSource(), warlordsPlayer)) {
            return;
        }
        if (event.getInstanceFlags().contains(InstanceFlags.RECURSIVE)) {
            return;
        }
        if (event.isCrit() && stacks > 0) {
            stacks--;
            return;
        }
        if (stacks < maxStacks + maxStacksPerLevel * getTitleLevel()) {
            stacks++;
        }
        if (cooldown == null) {
            cooldown = new RegularCooldown<>(
                    getTitleName() + " 1",
                    "CHAOTIC 1",
                    LegendaryChaotic.class,
                    null,
                    warlordsPlayer,
                    CooldownTypes.WEAPON,
                    cooldownManager -> {
                    },
                    cooldownManager -> {
                        cooldown = null;
                        stacks = 0;
                    },
                    stackDurationTicks
            );
            cooldown.addModifier(Modifier.MODIFY_OUTGOING_CRIT_CHANCE, (e, currentCritChance) -> {
                        if (!abilityNames.contains(e.getCause())) {
                            return;
                        }
                currentCritChance.addModifier(FloatModifiable.ModifierType.ADDITIVE, getTitleName(), critChancePerStack * stacks);
                    }
            );
            cooldown.addModifier(Modifier.MODIFY_OUTGOING_CRIT_MULTIPLIER, (e, currentCritMultiplier) -> {
                        if (!abilityNames.contains(e.getCause())) {
                            return;
                        }
                currentCritMultiplier.addModifier(FloatModifiable.ModifierType.ADDITIVE,
                        getTitleName(),
                        (critMultiplierPerStack + critMultiplierPerStackPerLevel * getTitleLevel()) * stacks
                );
                    }
            );
            warlordsPlayer.getCooldownManager().addCooldown(cooldown);
        } else {
            cooldown.setTicksLeft(stackDurationTicks);
            cooldown.setName(getTitleName() + " " + stacks);
            cooldown.setNameAbbreviation("CHAOTIC " + stacks);
        }
    }
}