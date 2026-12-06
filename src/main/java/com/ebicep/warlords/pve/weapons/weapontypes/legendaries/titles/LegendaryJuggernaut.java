package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Transient;

public class LegendaryJuggernaut extends AbstractLegendaryWeapon implements FightersGloryTitle {

    @Transient
    private int damageBoostPercent;
    @Transient
    private float damageBoostPercentPerLevel;
    @Transient
    private int healthBoostPercent;
    @Transient
    private float healthBoostPercentPerLevel;
    @Transient
    private List<Integer> killMilestones;

    public LegendaryJuggernaut() {
    }

    public LegendaryJuggernaut(UUID uuid) {
        super(uuid);
    }

    public LegendaryJuggernaut(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        damageBoostPercent = getValue("damageBoostPercent", int.class);
        damageBoostPercentPerLevel = getValue("damageBoostPercentPerLevel", float.class);
        healthBoostPercent = getValue("healthBoostPercent", int.class);
        healthBoostPercentPerLevel = getValue("healthBoostPercentPerLevel", float.class);
        killMilestones = getListValue("killMilestones", Integer.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                damageBoostPercent + damageBoostPercentPerLevel * titleLevel,
                healthBoostPercent + healthBoostPercentPerLevel * titleLevel,
                killMilestones.stream().map(kills -> Component.text(kills + " Kills")).collect(Component.toComponent(Component.newline()))
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.JUGGERNAUT;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        player.getGame().registerEvents(new Listener() {
            final FloatModifiable.FloatModifier modifier = player.getHealth().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                    getTitleName() + " (Base)", 0
            );

            @EventHandler(ignoreCancelled = true)
            public void onDeath(WarlordsDeathEvent event) {
                WarlordsEntity killer = event.getKiller();

                if (killer == player) {
                    if (killMilestones.contains(player.getMinuteStats().total().getKills())) {
                        modifier.setModifier(modifier.getModifier() + getCalculatedHealthBoost());
                    }
                }
            }
        });
        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Juggernaut",
                null,
                LegendaryJuggernaut.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                    int playerKills = player.getMinuteStats().total().getKills();
                    for (int i = killMilestones.size() - 1; i >= 0; i--) {
                        int killMilestone = killMilestones.get(i);
                        if (playerKills >= killMilestone) {
                            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, getTitleName(), 1 + (getDamageBoost() * (i + 1)) / 100f);
                            return;
                        }
                    }
                }
        ));
    }

    private float getCalculatedHealthBoost() {
        return getHealthBoost() / 100f;
    }

    private float getDamageBoost() {
        return damageBoostPercent + damageBoostPercentPerLevel * getTitleLevel();
    }

    private float getHealthBoost() {
        return healthBoostPercent + healthBoostPercentPerLevel * getTitleLevel();
    }
}
