package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import org.springframework.data.annotation.Transient;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.List;
import java.util.UUID;

public class LegendaryBenevolent extends AbstractLegendaryWeapon {

    @Transient
    private float healingIncreaseMultiplier;
    @Transient
    private float healingIncreaseMultiplierPerLevel;

    public LegendaryBenevolent() {
    }

    public LegendaryBenevolent(UUID uuid) {
        super(uuid);
    }

    public LegendaryBenevolent(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getGame().registerEvents(new Listener() {
            @EventHandler
            public void onEvent(WarlordsDamageHealingEvent event) {
                if (event.isHealingInstance() && event.getSource().equals(player)) {
                    float healingIncrease = healingIncreaseMultiplier + healingIncreaseMultiplierPerLevel * getTitleLevel() / 100f;
                    event.applyToMinMax(floatModifiable ->
                            floatModifiable.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), healingIncrease)
                    );
                }
            }
        });
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        healingIncreaseMultiplier = getValue("healingIncreaseMultiplier", float.class);
        healingIncreaseMultiplierPerLevel = getValue("healingIncreaseMultiplierPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                healingIncreaseMultiplier + healingIncreaseMultiplierPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.BENEVOLENT;
    }
}
