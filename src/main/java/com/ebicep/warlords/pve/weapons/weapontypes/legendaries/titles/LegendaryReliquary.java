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

public class LegendaryReliquary extends AbstractLegendaryWeapon implements EventTitle {

    @Transient
    private int incomingDamageIncreasePercent;
    @Transient
    private int incomingDamageIncreasePercentPerLevel;
    @Transient
    private int outgoingDamageIncreasePercent;
    @Transient
    private float outgoingDamageIncreasePercentPerLevel;

    public LegendaryReliquary() {
    }

    public LegendaryReliquary(UUID uuid) {
        super(uuid);
    }

    public LegendaryReliquary(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        incomingDamageIncreasePercent = getValue("incomingDamageIncreasePercent", int.class);
        incomingDamageIncreasePercentPerLevel = getValue("incomingDamageIncreasePercentPerLevel", int.class);
        outgoingDamageIncreasePercent = getValue("outgoingDamageIncreasePercent", int.class);
        outgoingDamageIncreasePercentPerLevel = getValue("outgoingDamageIncreasePercentPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                incomingDamageIncreasePercent + incomingDamageIncreasePercentPerLevel * titleLevel,
                outgoingDamageIncreasePercent + outgoingDamageIncreasePercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.RELIQUARY;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        float incomingDamageIncrease = 1 + (incomingDamageIncreasePercent + incomingDamageIncreasePercentPerLevel * getTitleLevel()) / 100f;
        float outgoingDamageIncrease = 1 + (outgoingDamageIncreasePercent + outgoingDamageIncreasePercentPerLevel * getTitleLevel()) / 100f;
        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Reliquary",
                null,
                LegendaryReliquary.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), outgoingDamageIncrease);
                }
        ).addModifier(Modifier.INCOMING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), incomingDamageIncrease);
                }
        ));
    }
}

