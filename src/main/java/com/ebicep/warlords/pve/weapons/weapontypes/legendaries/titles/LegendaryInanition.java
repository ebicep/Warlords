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
    private float damageBoostPerDebuffMultiplier;
    @Transient
    private float damageBoostPerDebuffMultiplierPerLevel;
    @Transient
    private float maxDamageBoostMultiplier;
    @Transient
    private float maxDamageBoostMultiplierPerLevel;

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
        damageBoostPerDebuffMultiplier = getValue("damageBoostPerDebuffMultiplier", float.class);
        damageBoostPerDebuffMultiplierPerLevel = getValue("damageBoostPerDebuffMultiplierPerLevel", float.class);
        maxDamageBoostMultiplier = getValue("maxDamageBoostMultiplier", float.class);
        maxDamageBoostMultiplierPerLevel = getValue("maxDamageBoostMultiplierPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                damageBoostPerDebuffMultiplier + damageBoostPerDebuffMultiplierPerLevel * titleLevel,
                maxDamageBoostMultiplier + maxDamageBoostMultiplierPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.INANITION;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        float debuffDamageBoost = (damageBoostPerDebuffMultiplier + damageBoostPerDebuffMultiplierPerLevel * getTitleLevel());
        float maxDebuffDamageBoost = (maxDamageBoostMultiplier + maxDamageBoostMultiplierPerLevel * getTitleLevel());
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
                    float damageBoost = 1 + Math.min(debuffs * (debuffDamageBoost - 1), maxDebuffDamageBoost - 1);
                    currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), damageBoost);
        }));
    }
}
