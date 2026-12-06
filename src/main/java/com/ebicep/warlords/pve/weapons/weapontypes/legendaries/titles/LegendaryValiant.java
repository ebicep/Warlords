package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Transient;

public class LegendaryValiant extends AbstractLegendaryWeapon implements EventTitle {

    @Transient
    private float healthThresholdPercent;

    @Transient
    private int energyIncreasePercent;
    @Transient
    private int energyIncreasePercentPerLevel;

    public LegendaryValiant() {
    }

    public LegendaryValiant(UUID uuid) {
        super(uuid);
    }

    public LegendaryValiant(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        energyIncreasePercent = getValue("energyIncreasePercent", int.class);
        energyIncreasePercentPerLevel = getValue("energyIncreasePercentPerLevel", int.class);
        healthThresholdPercent = getValue("healthThresholdPercent", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                healthThresholdPercent,
                energyIncreasePercent + energyIncreasePercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.VALIANT;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Valiant",
                null,
                LegendaryValiant.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false
        ).addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> {
                    if (player.getCurrentHealth() >= player.getMaxHealth() * healthThresholdPercent / 100f) {
                        energyGainPerTick.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                                getTitleName(),
                                (1 + (energyIncreasePercent + energyIncreasePercentPerLevel * getTitleLevel()) / 100f)
                        );
                    }
                }
        ).addModifier(Modifier.ENERGY_GAIN_PER_HIT, energyGainPerHit -> {
                    if (player.getCurrentHealth() >= player.getMaxHealth() * healthThresholdPercent / 100f) {
                        energyGainPerHit.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                                getTitleName(),
                                (1 + (energyIncreasePercent + energyIncreasePercentPerLevel * getTitleLevel()) / 100f)
                        );
                    }
                }
        ));
    }
}
