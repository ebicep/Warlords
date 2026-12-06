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

public class LegendaryInanition extends AbstractLegendaryWeapon implements EventTitle {

    @Transient
    private int damageBoostPerDebuffPercent;
    @Transient
    private float damageBoostPerDebuffPercentPerLevel;
    @Transient
    private int maxDamageBoostPercent;
    @Transient
    private int maxDamageBoostPercentPerLevel;

    public LegendaryInanition() {
    }

    public LegendaryInanition(UUID uuid) {
        super(uuid);
    }

    public LegendaryInanition(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        damageBoostPerDebuffPercent = getValue("damageBoostPerDebuffPercent", int.class);
        damageBoostPerDebuffPercentPerLevel = getValue("damageBoostPerDebuffPercentPerLevel", float.class);
        maxDamageBoostPercent = getValue("maxDamageBoostPercent", int.class);
        maxDamageBoostPercentPerLevel = getValue("maxDamageBoostPercentPerLevel", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                damageBoostPerDebuffPercent + damageBoostPerDebuffPercentPerLevel * titleLevel,
                maxDamageBoostPercent + maxDamageBoostPercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.INANITION;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        float debuffDamageBoost = (damageBoostPerDebuffPercent + damageBoostPerDebuffPercentPerLevel * getTitleLevel()) / 100f;
        float maxDebuffDamageBoost = (maxDamageBoostPercent + maxDamageBoostPercentPerLevel * getTitleLevel()) / 100f;
        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Inanition",
                null,
                LegendaryInanition.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                    int debuffs = event.getWarlordsEntity().getCooldownManager().getDebuffCooldowns(true).size();
                    float damageBoost = 1 + Math.min(debuffs * debuffDamageBoost, maxDebuffDamageBoost);
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), damageBoost);
                }
        ));
    }
}
