package com.ebicep.warlords.pve.newitems.setbonus.sets;

import com.ebicep.warlords.abilities.internal.Shield;
import com.ebicep.warlords.events.player.ingame.WarlordsAddCooldownEvent;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.AbstractCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.pve.newitems.setbonus.BaseSet;
import com.ebicep.warlords.pve.newitems.setbonus.SetBonus;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.List;

public class Solstice extends BaseSet {

    private int shieldEffectivenessPerDamageReductionPercent;

    @Override
    public void init() {
        super.init();
        this.shieldEffectivenessPerDamageReductionPercent = getValue("shieldEffectivenessPerDamageReductionPercent", int.class);
    }

    @Override
    public String getConfigFieldName() {
        return "solstice";
    }

    @Override
    public Bonus create() {
        return new Bonus();
    }

    @Override
    public List<Object> getVariables() {
        return List.of(1, shieldEffectivenessPerDamageReductionPercent);
    }

    public class Bonus implements SetBonus.Bonus {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    getName(),
                    null,
                    Solstice.class,
                    null,
                    warlordsPlayer,
                    CooldownTypes.ITEM,
                    cooldownManager -> {

                    },
                    false
            ));
            Listener listener = new Listener() {
                @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
                public void onAddCooldown(WarlordsAddCooldownEvent event) {
                    AbstractCooldown<?> cooldown = event.getAbstractCooldown();
                    if (!(cooldown.getCooldownObject() instanceof Shield shield)) {
                        return;
                    }

                    boolean isIncomingShield = event.getWarlordsEntity() == warlordsPlayer;
                    boolean isOutgoingShield = cooldown.getFrom() == warlordsPlayer;

                    if (!isIncomingShield && !isOutgoingShield) {
                        return;
                    }

                    float multiplier = 1 + warlordsPlayer.getSpec().getDamageResistance() * shieldEffectivenessPerDamageReductionPercent / 100f;
                    shield.setMaxShieldHealth(shield.getMaxShieldHealth() * multiplier);
                    shield.setShieldHealth(shield.getShieldHealth() * multiplier);
                }
            };
            warlordsPlayer.getGame().registerEvents(listener);
        }

    }

}
