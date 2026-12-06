package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.java.NumberFormat;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.annotation.Transient;

import java.util.List;
import java.util.UUID;

public class LegendaryFervent extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private int shiftTicks;
    @Transient
    private int abilityCooldownSeconds;

    private static final class FerventSession {
        double damageTaken;
        int damageBoost;
        RegularCooldown<LegendaryFervent> stackCooldown;
    }

    @Transient
    private int damageBoostPercentPerStack;
    @Transient
    private int damageTakenPerStack;
    @Transient
    private int stackDurationSeconds;

    @Transient
    private int abilityStrikeDamageBoostPercent;
    @Transient
    private int abilityStrikeDamageBoostPercentPerLevel;
    @Transient
    private int abilityDurationSeconds;
    @Transient
    private int abilityDurationSecondsPerLevel;

    @Transient
    private int maxStacks;

    @Transient
    private int passiveCooldown = 0;

    public LegendaryFervent() {
    }

    public LegendaryFervent(UUID uuid) {
        super(uuid);
    }

    public LegendaryFervent(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        damageBoostPercentPerStack = getValue("damageBoostPercentPerStack", int.class);
        damageTakenPerStack = getValue("damageTakenPerStack", int.class);
        stackDurationSeconds = getValue("stackDurationSeconds", int.class);
        abilityStrikeDamageBoostPercent = getValue("abilityStrikeDamageBoostPercent", int.class);
        abilityStrikeDamageBoostPercentPerLevel = getValue("abilityStrikeDamageBoostPercentPerLevel", int.class);
        abilityDurationSeconds = getValue("abilityDurationSeconds", int.class);
        abilityDurationSecondsPerLevel = getValue("abilityDurationSecondsPerLevel", int.class);
        maxStacks = getValue("maxStacks", int.class);
        shiftTicks = getValue("shiftTicks", int.class);
        abilityCooldownSeconds = getValue("abilityCooldownSeconds", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                damageBoostPercentPerStack,
                (float) stackDurationSeconds,
                NumberFormat.addCommas(damageTakenPerStack),
                maxStacks,
                shiftTicks,
                maxStacks,
                abilityStrikeDamageBoostPercent + abilityStrikeDamageBoostPercentPerLevel * titleLevel,
                abilityDurationSeconds + abilityDurationSecondsPerLevel * titleLevel,
                (float) abilityCooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.FERVENT;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        this.passiveCooldown = 0;

        final FerventSession session = new FerventSession();

        player.getGame().registerEvents(new Listener() {

            @EventHandler
            public void onDamageHealingFinal(WarlordsDamageHealingFinalEvent event) {
                if (!event.getWarlordsEntity().equals(player)) {
                    return;
                }
                if (event.isHealingInstance()) {
                    return;
                }
                if (player.getCooldownManager().hasCooldownFromName("Fervent Ability")) {
                    return;
                }

                if ((session.damageTaken += event.getValueBeforeAllReduction()) >= damageTakenPerStack) {
                    session.damageTaken = 0;
                    session.damageBoost = Math.min(maxStacks, session.damageBoost + 1);

                    if (session.stackCooldown == null || !player.getCooldownManager().hasCooldown(session.stackCooldown)) {
                        RegularCooldown<LegendaryFervent> regularCooldown = new RegularCooldown<>(
                                "Fervent 1",
                                "FER 1",
                                LegendaryFervent.class,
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
                        regularCooldown.addModifier(
                                Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE,
                                (e, currentDamageValue) -> {
                                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), 1 + session.damageBoost * damageBoostPercentPerStack / 100f);
                                }
                        );
                        session.stackCooldown = regularCooldown;
                        player.getCooldownManager().addCooldown(regularCooldown);
                    } else {
                        session.stackCooldown.setTicksLeft(stackDurationSeconds * 20);
                        session.stackCooldown.setName("Fervent " + session.damageBoost);
                        session.stackCooldown.setNameAbbreviation("FER " + session.damageBoost);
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
                if (session.stackCooldown == null || !player.getCooldownManager().hasCooldown(session.stackCooldown) || !session.stackCooldown.getName().equals("Fervent " + maxStacks)) {
                    return;
                }
                if (player.isSneaking()) {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, .5f + .05f * shiftTickTime);
                    shiftTickTime++;
                    if (shiftTickTime == shiftTicks) {
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
                        player.getCooldownManager().removeCooldown(session.stackCooldown);
                        player.getCooldownManager().addCooldown(new RegularCooldown<>(
                                "Fervent Ability",
                                "FERVENT",
                                LegendaryFervent.class,
                                null,
                                player,
                                CooldownTypes.WEAPON,
                                cooldownManager -> {
                                },
                                cooldownManager -> {
                                },
                                (abilityDurationSeconds + abilityDurationSecondsPerLevel * getTitleLevel()) * 20
                        ).addModifier(
                                Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE,
                                (event, currentDamageValue) -> {
                                    if (!event.getSource().equals(player)) {
                                        return;
                                    }
                                    if (event.isHealingInstance()) {
                                        return;
                                    }
                                    if (!event.getCause().contains("Strike")) {
                                        return;
                                    }

                                    float strikeDamageBoost = 1 + (abilityStrikeDamageBoostPercent + abilityStrikeDamageBoostPercentPerLevel * getTitleLevel()) / 100f;
                                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), strikeDamageBoost);
                                }
                        ));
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
