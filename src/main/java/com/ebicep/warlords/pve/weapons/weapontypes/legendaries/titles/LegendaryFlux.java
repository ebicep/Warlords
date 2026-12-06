package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.springframework.data.annotation.Transient;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class LegendaryFlux extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private int fluxThreshold;
    @Transient
    private int energyPerFlux;
    @Transient
    private int energyPerFluxDecreasePerLevel;

    @Transient
    private float regenBonusPercent;
    @Transient
    private float regenBonusPercentPerLevel;

    @Transient
    private float cooldownReductionPercent;
    @Transient
    private float cooldownReductionPercentPerLevel;

    @Transient
    private int buffDurationSeconds;
    public static final String CDR_MOD_KEY = "Flux Master";
    private static final String FLUX_BUFF_NAME = "Flux (Buff)";
    @Transient
    private int cooldownSeconds;
    @Transient
    private final Set<UUID> seenCastIds = Collections.newSetFromMap(new ConcurrentHashMap<>());
    @Transient
    private final Map<String, Long> castGateUntilTick = new ConcurrentHashMap<>();
    @Transient
    private double flux = 0.0;
    @Transient
    private long tickCounter = 0L;
    private int cooldown;

    public LegendaryFlux() {
    }

    public LegendaryFlux(UUID uuid) {
        super(uuid);
    }

    public LegendaryFlux(AbstractLegendaryWeapon copy) {
        super(copy);
    }

    private int getEnergyPerFlux() {
        return getEnergyPerFluxAtLevel(getTitleLevel());
    }

    private float getRegenBonusPercent() {
        return getRegenBonusPercentAtLevel(getTitleLevel());
    }

    private float getCdrPercent() {
        return getCdrPercentAtLevel(getTitleLevel());
    }

    private int getEnergyPerFluxAtLevel(int level) {
        return Math.max(energyPerFluxDecreasePerLevel, energyPerFlux - energyPerFluxDecreasePerLevel * level);
    }

    private float getRegenBonusPercentAtLevel(int level) {
        return Math.max(regenBonusPercentPerLevel, regenBonusPercent + regenBonusPercentPerLevel * level);
    }

    private float getCdrPercentAtLevel(int level) {
        return Math.max(cooldownReductionPercentPerLevel, cooldownReductionPercent + cooldownReductionPercentPerLevel * level);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        fluxThreshold = getValue("fluxThreshold", int.class);
        energyPerFlux = getValue("energyPerFlux", int.class);
        energyPerFluxDecreasePerLevel = getValue("energyPerFluxDecreasePerLevel", int.class);
        regenBonusPercent = getValue("regenBonusPercent", float.class);
        regenBonusPercentPerLevel = getValue("regenBonusPercentPerLevel", float.class);
        cooldownReductionPercent = getValue("cooldownReductionPercent", float.class);
        cooldownReductionPercentPerLevel = getValue("cooldownReductionPercentPerLevel", float.class);
        buffDurationSeconds = getValue("buffDurationSeconds", int.class);
        cooldownSeconds = getValue("cooldownSeconds", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                getEnergyPerFluxAtLevel(titleLevel),
                fluxThreshold,
                getRegenBonusPercentAtLevel(titleLevel),
                getCdrPercentAtLevel(titleLevel),
                (float) buffDurationSeconds,
                (float) cooldownSeconds
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.FLUX;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        cooldown = cooldownSeconds;

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Flux",
                null,
                LegendaryFlux.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cm -> {},
                false
        ).addModifier(Modifier.ON_OUTGOING_DAMAGE, (event, currentDamageValue, isCrit) -> {
                    if (cooldown > 0) {
                        return;
                    }

                    AbstractAbility ability = event.getAbility();
                    if (ability == null) {
                        return;
                    }

                    int cost = (int) Math.max(0, ability.getEnergyCost().getCalculatedValue());
                    if (cost <= 0) {
                        return;
                    }

                    UUID castId = event.getUUID();
                    if (castId != null) {
                        if (seenCastIds.add(castId)) {
                            addFluxAndMaybeStartBuff(player, cost);
                        }
                    } else {
                        // fallback by ability class, gated by ticks
                        String key = ability.getClass().getName();
                        long gate = castGateUntilTick.getOrDefault(key, 0L);
                        if (tickCounter >= gate) {
                            addFluxAndMaybeStartBuff(player, cost);
                            castGateUntilTick.put(key, tickCounter + 2);
                        }
                    }
                }
        ).addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> {
                    if (hasFluxBuff(player)) {
                        energyGainPerTick.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), 1f + getRegenBonusPercent() / 100f);
                    }
                }
        ));

        new GameRunnable(player.getGame()) {
            @Override
            public void run() {
                tickCounter++;

                if (tickCounter % 20 == 0 && cooldown > 0) {
                    cooldown--;
                }

                if (!player.isOnline() || player.isDead()) {
                    flux = 0.0;
                    seenCastIds.clear();
                    castGateUntilTick.clear();
                }
            }
        }.runTaskTimer(0, 1);
    }

    private void addFluxAndMaybeStartBuff(WarlordsPlayer player, int energyCost) {
        if (hasFluxBuff(player)) {
            return;
        }
        flux += (double) energyCost / getEnergyPerFlux();
        if (flux >= fluxThreshold) {
            flux = 0.0;
            startFluxBuff(player);
        }
    }

    private boolean hasFluxBuff(WarlordsPlayer player) {
        return player.getCooldownManager().hasCooldown(FLUX_BUFF_NAME);
    }

    private void startFluxBuff(WarlordsPlayer player) {
        float mult = 1f - (getCdrPercent() / 100f);
        player.getAbilities().forEach(ab ->
                ab.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, CDR_MOD_KEY, mult)
        );

        player.getCooldownManager().addCooldown(new RegularCooldown<>(
                FLUX_BUFF_NAME,
                "FLUX",
                LegendaryFlux.class,
                null,
                player,
                CooldownTypes.BUFF,
                cm -> { // clean up cdr
                    player.getAbilities().forEach(ab ->
                            ab.getCooldown().addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, CDR_MOD_KEY, 1f)
                    );
                },
                buffDurationSeconds * 20
        ));
        cooldown = cooldownSeconds;
    }

    @Override
    public int getCounter() {
        if (cooldown > 0) {
            return cooldown;
        }
        return (int) Math.floor(Math.min(fluxThreshold, flux));
    }
}