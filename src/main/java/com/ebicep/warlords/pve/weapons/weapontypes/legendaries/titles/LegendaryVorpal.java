package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.EarthlivingWeapon;
import com.ebicep.warlords.abilities.WindfuryWeapon;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownManager;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.annotation.Transient;

import java.util.List;
import java.util.UUID;

public class LegendaryVorpal extends AbstractLegendaryWeapon implements PassiveCounter {

    @Transient
    private int meleeHitsPerProc;
    @Transient
    private float procDamageMultiplier;

    @Transient
    private int meleeDamageBoostPercent;
    @Transient
    private float meleeDamageBoostPercentPerLevel;
    @Transient
    private int procChanceIncreasePercent;
    @Transient
    private float procChanceIncreasePercentPerLevel;

    @Transient
    private int meleeCounter = 0;

    public LegendaryVorpal() {
    }

    public LegendaryVorpal(UUID uuid) {
        super(uuid);
    }

    public LegendaryVorpal(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        meleeDamageBoostPercent = getValue("meleeDamageBoostPercent", int.class);
        meleeDamageBoostPercentPerLevel = getValue("meleeDamageBoostPercentPerLevel", float.class);
        procChanceIncreasePercent = getValue("procChanceIncreasePercent", int.class);
        procChanceIncreasePercentPerLevel = getValue("procChanceIncreasePercentPerLevel", float.class);
        meleeHitsPerProc = getValue("meleeHitsPerProc", int.class);
        procDamageMultiplier = getValue("procDamageMultiplier", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                meleeHitsPerProc,
                procDamageMultiplier,
                meleeDamageBoostPercent + meleeDamageBoostPercentPerLevel * titleLevel,
                procChanceIncreasePercent + procChanceIncreasePercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.VORPAL;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        this.meleeCounter = 0;

        float meleeDamageBoost = 1 + (meleeDamageBoostPercent + meleeDamageBoostPercentPerLevel * getTitleLevel()) / 100;
        float procChanceIncrease = procChanceIncreasePercent + procChanceIncreasePercentPerLevel * getTitleLevel();

        for (AbstractAbility ability : player.getSpec().getAbilities()) {
            if (ability instanceof WindfuryWeapon windfuryWeapon) {
                windfuryWeapon.getProcChance().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Vorpal", procChanceIncrease);
            } else if (ability instanceof EarthlivingWeapon earthlivingWeapon) {
                earthlivingWeapon.setProcChance(earthlivingWeapon.getProcChance() + procChanceIncrease);
            }
        }

        player.getGame().registerEvents(new Listener() {

            @EventHandler
            public void onEvent(WarlordsDamageHealingEvent event) {
                if (event.getSource() != player || event.getWarlordsEntity() == player) {
                    return;
                }
                if (event.getFlags().contains(InstanceFlags.RECURSIVE)) {
                    return;
                }

                String ability = event.getCause();
                CooldownManager cooldownManager = player.getCooldownManager();
                if (
                        cooldownManager.hasCooldownFromName("Windfury Weapon") && ability.equals("Windfury Weapon") ||
                                cooldownManager.hasCooldownFromName("Earthliving Weapon") && ability.equals("Earthliving Weapon")
                ) {
                    event.applyToMinMax(floatModifiable ->
                            floatModifiable.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), meleeDamageBoost)
                    );
                    return;
                }
                if (!ability.isEmpty()) {
                    return;
                }
                meleeCounter++;
                updateItemCounter(player);
                if (cooldownManager.hasCooldownFromName("Windfury Weapon") ||
                        cooldownManager.hasCooldownFromName("Earthliving Weapon") ||
                        cooldownManager.hasCooldownFromName("Soulbinding Weapon")
                ) {
                    event.applyToMinMax(floatModifiable ->
                            floatModifiable.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), meleeDamageBoost)
                    );
                }
                if (meleeCounter % meleeHitsPerProc == 0) {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
                    event.applyToMinMax(floatModifiable ->
                            floatModifiable.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), procDamageMultiplier)
                    );
                    event.getFlags().add(InstanceFlags.PIERCE);
                }
            }
        });
    }

    @Override
    public int getCounter() {
        return (meleeCounter % meleeHitsPerProc);
    }

    @Override
    public boolean constantlyUpdate() {
        return false;
    }
}
