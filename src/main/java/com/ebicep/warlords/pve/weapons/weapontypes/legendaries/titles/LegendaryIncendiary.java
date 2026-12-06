package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Transient;

public class LegendaryIncendiary extends AbstractLegendaryWeapon implements EventTitle {

    @Transient
    private int critChanceBoostPercent;
    @Transient
    private float critChanceBoostPercentPerLevel;
    @Transient
    private int energyPerHitIncreasePercent;
    @Transient
    private float energyPerHitIncreasePercentPerLevel;

    public LegendaryIncendiary() {
    }

    public LegendaryIncendiary(UUID uuid) {
        super(uuid);
    }

    public LegendaryIncendiary(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        critChanceBoostPercent = getValue("critChanceBoostPercent", int.class);
        critChanceBoostPercentPerLevel = getValue("critChanceBoostPercentPerLevel", float.class);
        energyPerHitIncreasePercent = getValue("energyPerHitIncreasePercent", int.class);
        energyPerHitIncreasePercentPerLevel = getValue("energyPerHitIncreasePercentPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                critChanceBoostPercent + critChanceBoostPercentPerLevel * titleLevel,
                energyPerHitIncreasePercent + energyPerHitIncreasePercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.INCENDIARY;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        float critChanceBoost = critChanceBoostPercent + critChanceBoostPercentPerLevel * getTitleLevel();

        player.getEnergyPerHit()
              .addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, getTitleName(), (energyPerHitIncreasePercent + energyPerHitIncreasePercentPerLevel * getTitleLevel()) / 100);
        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                getTitleName(),
                null,
                LegendaryIncendiary.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false
        ).addModifier(Modifier.MODIFY_OUTGOING_CRIT_CHANCE, (event, currentCritChance) -> {
                    String ability = event.getCause();
                    if (Utils.isProjectile(ability) || ability.equals("Boulder")) {
                        currentCritChance.addModifier(FloatModifiable.ModifierType.ADDITIVE, getTitleName(), critChanceBoost);
                    }
                }
        ));
    }
}

