package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import org.springframework.data.annotation.Transient;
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

public class LegendaryArbalest extends AbstractLegendaryWeapon implements EventTitle {

    @Transient
    private int damageBoostPercent;
    @Transient
    private int damageBoostPercentPerLevel;
    @Transient
    private int healthThresholdPercent;
    @Transient
    private int healthThresholdPercentPerLevel;

    public LegendaryArbalest() {
    }

    public LegendaryArbalest(UUID uuid) {
        super(uuid);
    }

    public LegendaryArbalest(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        damageBoostPercent = getValue("damageBoostPercent", int.class);
        damageBoostPercentPerLevel = getValue("damageBoostPercentPerLevel", int.class);
        healthThresholdPercent = getValue("healthThresholdPercent", int.class);
        healthThresholdPercentPerLevel = getValue("healthThresholdPercentPerLevel", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                damageBoostPercent + damageBoostPercentPerLevel * titleLevel,
                healthThresholdPercent + healthThresholdPercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.ARBALEST;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        float playerHPCheck = player.getMaxHealth() * ((healthThresholdPercent + healthThresholdPercentPerLevel * getTitleLevel()) / 100f + 1);
        float damageBoost = 1 + (damageBoostPercent + damageBoostPercentPerLevel * getTitleLevel()) / 100f;
        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Arbalest",
                null,
                LegendaryArbalest.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                    if (event.getWarlordsEntity().getCurrentHealth() < playerHPCheck) {
                        currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), damageBoost);
                    }
                }
        ));
    }
}
