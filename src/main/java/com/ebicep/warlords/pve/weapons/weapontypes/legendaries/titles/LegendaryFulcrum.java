package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.Shield;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.PassiveCounter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.format.NamedTextColor;
import org.springframework.data.annotation.Transient;

import java.util.List;
import java.util.UUID;

public class LegendaryFulcrum extends AbstractLegendaryWeapon implements GardenOfHesperidesTitle, PassiveCounter {

    @Transient
    private int shieldDurationTicks;

    @Transient
    private int shieldPercent;
    @Transient
    private int shieldPercentPerLevel;
    @Transient
    private int cooldownSeconds;
    @Transient
    private float cooldownSecondsPerLevel;
    @Transient
    private int energyPerSecondBoost;

    @Transient
    private int tickCounter = 0;

    public LegendaryFulcrum() {
    }

    public LegendaryFulcrum(UUID uuid) {
        super(uuid);
    }

    public LegendaryFulcrum(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        shieldPercent = getValue("shieldPercent", int.class);
        shieldPercentPerLevel = getValue("shieldPercentPerLevel", int.class);
        cooldownSeconds = getValue("cooldownSeconds", int.class);
        cooldownSecondsPerLevel = getValue("cooldownSecondsPerLevel", float.class);
        energyPerSecondBoost = getValue("energyPerSecondBoost", int.class);
        shieldDurationTicks = getValue("shieldDurationTicks", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                shieldPercent + shieldPercentPerLevel * titleLevel,
                shieldDurationTicks,
                cooldownSeconds + cooldownSecondsPerLevel * titleLevel,
                energyPerSecondBoost
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.FULCRUM;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        this.tickCounter = 0;

        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                getTitleName(),
                null,
                LegendaryFulcrum.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false,
                (cooldown, ticksElapsed) -> {
                    if (tickCounter > 0) {
                        tickCounter--;
                    }
                }
        ).addModifier(Modifier.ON_INCOMING_DAMAGE, (event, currentDamageValue, isCrit) -> {
                    if (tickCounter != 0) {
                        return;
                    }
                    tickCounter = (int) (cooldownSeconds + cooldownSecondsPerLevel * getTitleLevel()) * 20;
                    float shieldHealth = player.getMaxBaseHealth() * (shieldPercent + shieldPercentPerLevel * getTitleLevel()) / 100;
                    Shield shield = new Shield(getTitleName(), shieldHealth);
                    RegularCooldown<Shield> fulcrumCooldown = new RegularCooldown<>(
                            getTitleName(),
                            null,
                            Shield.class,
                            shield,
                            player,
                            CooldownTypes.WEAPON,
                            cooldownManager -> {
                            },
                            shieldDurationTicks
                    ) {
                        @Override
                        public PlayerNameData addPrefixFromOther() {
                            return PlayerNameData.shieldHealth(shield, we -> we.isTeammate(player), NamedTextColor.YELLOW);
                        }
                    };
            fulcrumCooldown.addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> energyGainPerTick.addModifier(FloatModifiable.ModifierType.ADDITIVE,
                            getTitleName(), energyPerSecondBoost / 20f
                    )
            );
                    player.getCooldownManager().addCooldown(fulcrumCooldown);
                }
        ));
    }

    @Override
    public int getCounter() {
        return tickCounter;
    }
}
