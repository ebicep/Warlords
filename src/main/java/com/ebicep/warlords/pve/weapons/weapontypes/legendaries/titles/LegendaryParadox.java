package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.PrismGuard;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.Shield;
import com.ebicep.warlords.abilities.internal.icon.OrangeAbilityIcon;
import com.ebicep.warlords.events.player.ingame.WarlordsAbilityActivateEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsAddCooldownEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.AbstractCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.annotation.Transient;

import java.util.*;

public class LegendaryParadox extends AbstractLegendaryWeapon implements GardenOfHesperidesTitle, PassiveCounter {

    @Transient
    private int effectDurationTicks;
    @Transient
    private float energyGain;
    @Transient
    private int energyIntervalTicks;
    @Transient
    private float damageBoostPerIntervalPercent;
    @Transient
    private int cooldownSeconds;

    @Transient
    private int healthPerInterval;
    @Transient
    private int healthPerIntervalPerLevel;
    @Transient
    private int maxDamageBoostPercent;
    @Transient
    private float maxDamageBoostPercentPerLevel;

    @Transient
    private int secondCounter = 0;

    public LegendaryParadox() {
    }

    public LegendaryParadox(UUID uuid) {
        super(uuid);
    }

    public LegendaryParadox(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        healthPerInterval = getValue("healthPerInterval", int.class);
        healthPerIntervalPerLevel = getValue("healthPerIntervalPerLevel", int.class);
        maxDamageBoostPercent = getValue("maxDamageBoostPercent", int.class);
        maxDamageBoostPercentPerLevel = getValue("maxDamageBoostPercentPerLevel", float.class);
        effectDurationTicks = getValue("effectDurationTicks", int.class);
        energyGain = getValue("energyGain", float.class);
        energyIntervalTicks = getValue("energyIntervalTicks", int.class);
        damageBoostPerIntervalPercent = getValue("damageBoostPerIntervalPercent", float.class);
        cooldownSeconds = getValue("cooldownSeconds", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                effectDurationTicks,
                energyGain,
                energyIntervalTicks,
                damageBoostPerIntervalPercent,
                healthPerInterval + healthPerIntervalPerLevel * titleLevel,
                maxDamageBoostPercent + maxDamageBoostPercentPerLevel * titleLevel,
                (float) cooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.PARADOX;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        this.secondCounter = 0;
        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                getTitleName(),
                null,
                LegendaryFulcrum.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false,
                (cooldown, ticksElapsed) -> {
                    if (ticksElapsed % 20 == 0 && secondCounter > 0) {
                        secondCounter--;
                    }
                }
        ) {

            @Override
            protected Listener getListener() {
                return new Listener() {
                    @EventHandler
                    public void onAbilityUse(WarlordsAbilityActivateEvent.Pre event) {
                        if (!event.getWarlordsEntity().equals(player)) {
                            return;
                        }
                        AbstractAbility ability = event.getAbility();
                        if (ability instanceof OrangeAbilityIcon || ability instanceof PrismGuard) {
                            giveParadoxCooldown(player);
                        }
                    }

                    @EventHandler
                    public void onCooldownAdd(WarlordsAddCooldownEvent event) {
                        if (!event.getWarlordsEntity().equals(player)) {
                            return;
                        }
                        AbstractCooldown<?> cooldown = event.getAbstractCooldown();
                        if (cooldown.getCooldownObject() instanceof Shield) {
                            giveParadoxCooldown(player);
                        }
                    }
                };
            }
        }.addModifier(Modifier.ON_OUTGOING_HEALING, (event, currentHealValue, isCrit) -> {
                    if (!event.getWarlordsEntity().equals(player)) {
                        giveParadoxCooldown(player);
                    }
                }
        ));
    }

    private void giveParadoxCooldown(WarlordsEntity player) {
        if (secondCounter != 0) {
            return;
        }
        secondCounter = cooldownSeconds;
        float damageBoost = 1 + Math.min(
                (maxDamageBoostPercent + maxDamageBoostPercentPerLevel * getTitleLevel()) / 100f,
                player.getCurrentHealth() / (healthPerInterval + healthPerIntervalPerLevel * getTitleLevel()) * damageBoostPerIntervalPercent / 100f
        );
        player.getCooldownManager().addCooldown(new RegularCooldown<>(
                getTitleName(),
                "PARA",
                LegendaryParadox.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                effectDurationTicks,
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed % energyIntervalTicks == 0) {
                        player.addEnergy(player, getTitleName(), energyGain);
                    }
                })
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), damageBoost);
                }
        ));
    }

    @Override
    public int getCounter() {
        return secondCounter;
    }
}
