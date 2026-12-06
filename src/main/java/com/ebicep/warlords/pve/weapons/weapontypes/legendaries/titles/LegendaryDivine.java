package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.annotation.Transient;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class LegendaryDivine extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private int shiftTicks;
    @Transient
    private int abilityDurationTicks;
    @Transient
    private int abilityCooldownSeconds;
    @Transient
    private float abilityEnergyGainPerTick;

    private static final class DivineSession {
        int targetsHit;
        int damageBoost;
        RegularCooldown<LegendaryDivine> stackCooldown;
    }

    @Transient
    private int damageBoostPercentPerStack;
    @Transient
    private int hitsPerStack;
    @Transient
    private int stackDurationSeconds;

    @Transient
    private int abilityDamageBoostPercent;
    @Transient
    private int abilityEnergyCostReductionPercent;
    @Transient
    private int abilityEnergyCostReductionPercentPerLevel;
    @Transient
    private int abilityEnergyPerSecond;
    @Transient
    private int abilityEnergyPerSecondPerLevel;

    @Transient
    private int maxStacks;

    @Transient
    private int passiveCooldown = 0;

    public LegendaryDivine() {
    }

    public LegendaryDivine(UUID uuid) {
        super(uuid);
    }

    public LegendaryDivine(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        damageBoostPercentPerStack = getValue("damageBoostPercentPerStack", int.class);
        hitsPerStack = getValue("hitsPerStack", int.class);
        stackDurationSeconds = getValue("stackDurationSeconds", int.class);
        abilityDamageBoostPercent = getValue("abilityDamageBoostPercent", int.class);
        abilityEnergyCostReductionPercent = getValue("abilityEnergyCostReductionPercent", int.class);
        abilityEnergyCostReductionPercentPerLevel = getValue("abilityEnergyCostReductionPercentPerLevel", int.class);
        abilityEnergyPerSecond = getValue("abilityEnergyPerSecond", int.class);
        abilityEnergyPerSecondPerLevel = getValue("abilityEnergyPerSecondPerLevel", int.class);
        maxStacks = getValue("maxStacks", int.class);
        shiftTicks = getValue("shiftTicks", int.class);
        abilityDurationTicks = getValue("abilityDurationTicks", int.class);
        abilityCooldownSeconds = getValue("abilityCooldownSeconds", int.class);
        abilityEnergyGainPerTick = getValue("abilityEnergyGainPerTick", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                damageBoostPercentPerStack,
                (float) stackDurationSeconds,
                hitsPerStack,
                maxStacks,
                shiftTicks,
                maxStacks,
                abilityEnergyCostReductionPercent + abilityEnergyCostReductionPercentPerLevel * titleLevel,
                abilityDamageBoostPercent,
                abilityEnergyPerSecond + abilityEnergyPerSecondPerLevel * titleLevel,
                abilityDurationTicks,
                (float) abilityCooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.DIVINE;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        this.passiveCooldown = 0;

        final DivineSession session = new DivineSession();

        float energyCostReduction = -(abilityEnergyCostReductionPercent + abilityEnergyCostReductionPercentPerLevel * getTitleLevel()) / 100f;

        player.getGame().registerEvents(new Listener() {

            @EventHandler
            public void onDamageHealing(WarlordsDamageHealingFinalEvent event) {
                if (!event.getSource().equals(player)) {
                    return;
                }
                if (event.isHealingInstance()) {
                    return;
                }
                if (player.getCooldownManager().hasCooldownFromName("Divine Ability")) {
                    return;
                }
                if (++session.targetsHit >= hitsPerStack) {
                    session.targetsHit = 0;
                    session.damageBoost = Math.min(maxStacks, session.damageBoost + 1);
                    if (session.stackCooldown == null || !player.getCooldownManager().hasCooldown(session.stackCooldown)) {
                        RegularCooldown<LegendaryDivine> regularCooldown = new RegularCooldown<>(
                                "Divine",
                                "DIV 1",
                                LegendaryDivine.class,
                                null,
                                player,
                                CooldownTypes.WEAPON,
                                cooldownManager -> {
                                },
                                cooldownManager -> {
                                    session.stackCooldown = null;
                                    session.damageBoost = 0;
                                },
                                stackDurationSeconds * 20
                        );
                        regularCooldown.addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (e, currentDamageValue) -> {
                            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), 1 + session.damageBoost * damageBoostPercentPerStack / 100f);
                                }
                        );
                        session.stackCooldown = regularCooldown;
                        player.getCooldownManager().addCooldown(regularCooldown);
                    } else {
                        session.stackCooldown.setTicksLeft(stackDurationSeconds * 20);
                        session.stackCooldown.setName("Divine " + session.damageBoost);
                        session.stackCooldown.setNameAbbreviation("DIV " + session.damageBoost);
                    }
                }
            }
        });

        new GameRunnable(player.getGame()) {

            int shiftTickTime = 0;

            @Override
            public void run() {
                if (passiveCooldown > 0) {
                    passiveCooldown--;
                    if (passiveCooldown <= 0) {
                        shiftTickTime = 0;
                    }
                    return;
                }
                if (session.stackCooldown == null || !player.getCooldownManager().hasCooldown(session.stackCooldown) || !session.stackCooldown.getName().equals("Divine " + maxStacks)) {
                    return;
                }
                if (player.isSneaking()) {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, .5f + .05f * shiftTickTime);
                    shiftTickTime++;
                    if (shiftTickTime == shiftTicks) {
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
                        player.getCooldownManager().removeCooldown(session.stackCooldown);
                        List<FloatModifiable.FloatModifier> modifiers = new ArrayList<>();
                        for (AbstractAbility ability : player.getSpec().getAbilities()) {
                            if (ability.getEnergyCostValue() > 0) {
                                modifiers.add(ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                                        "Divine", energyCostReduction
                                ));
                            }
                        }
                        RegularCooldown<LegendaryDivine> divineCooldown = new RegularCooldown<>(
                                "Divine Ability",
                                "DIVINE",
                                LegendaryDivine.class,
                                null,
                                player,
                                CooldownTypes.WEAPON,
                                cooldownManager -> {
                                },
                                cooldownManager -> {
                                    modifiers.forEach(FloatModifiable.FloatModifier::forceEnd);
                                    player.updateItems();
                                },
                                abilityDurationTicks
                        );
                        divineCooldown.addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), 1 + abilityDamageBoostPercent / 100f);
                                }
                        );
                        divineCooldown.addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> energyGainPerTick.addModifier(FloatModifiable.ModifierType.ADDITIVE,
                                        "Divine Ability", abilityEnergyGainPerTick
                                )
                        );
                        player.getCooldownManager().addCooldown(divineCooldown);
                        passiveCooldown = abilityCooldownSeconds * GameRunnable.SECOND;
                    }
                } else {
                    shiftTickTime = 0;
                }
            }
        }.runTaskTimer(0, 0);
    }

    @Override
    public int getCounter() {
        return passiveCooldown / 20;
    }
}
