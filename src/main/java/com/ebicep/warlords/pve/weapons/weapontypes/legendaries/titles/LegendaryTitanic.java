package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.pve.WarlordsUpgradeUnlockEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Transient;

public class LegendaryTitanic extends AbstractLegendaryWeapon {

    @Transient
    private float healthIncreasePercent;
    @Transient
    private float healthIncreasePercentPerLevel;

    public LegendaryTitanic() {
    }

    public LegendaryTitanic(UUID uuid) {
        super(uuid);
    }

    public LegendaryTitanic(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getGame().registerEvents(new Listener() {
            final FloatModifiable.FloatModifier modifier = player.getHealth().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                    getTitleName() + " (Base)", 0
            );
            @EventHandler
            public void onEvent(WarlordsUpgradeUnlockEvent event) {
                if (event.getWarlordsEntity() == player) {
                    modifier.setModifier(modifier.getModifier() + (healthIncreasePercent + healthIncreasePercentPerLevel * getTitleLevel()) / 100f);
                }
            }
        });
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        healthIncreasePercent = getValue("healthIncreasePercent", float.class);
        healthIncreasePercentPerLevel = getValue("healthIncreasePercentPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                healthIncreasePercent + healthIncreasePercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.TITANIC;
    }
}
