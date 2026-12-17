package com.ebicep.warlords.game.option.pve.wavedefense.events.fieldeffects.effects;

import com.ebicep.warlords.game.option.pve.wavedefense.events.fieldeffects.FieldEffect;
import com.ebicep.warlords.game.option.pve.wavedefense.events.fieldeffects.FieldEffectOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import org.bukkit.util.Vector;

public class BlackIce implements FieldEffect {

    private static final float RESISTANCE_EFFECTIVENESS = .5f;

    public static void addSnowmanKnockback(WarlordsEntity target, String from, Vector velocity) {
        boolean active = target.getGame()
                               .getOptions()
                               .stream()
                               .anyMatch(option -> option instanceof FieldEffectOption fieldEffectOption &&
                                       fieldEffectOption.getFieldEffects().stream().anyMatch(BlackIce.class::isInstance));
        if (!active) {
            target.setVelocity(from, velocity, false);
            return;
        }
        target.setVelocity(from, velocity.multiply(weakenResistance(target.getKnockback().getLastValue())), true);
    }

    static float weakenResistance(float knockbackModifier) {
        if (knockbackModifier >= 1) {
            return knockbackModifier;
        }
        return 1 - (1 - knockbackModifier) * RESISTANCE_EFFECTIVENESS;
    }

    @Override
    public String getName() {
        return "Black Ice";
    }

    @Override
    public String getDescription() {
        return "Knockback resistance is half as effective against attacks from Snowmen.";
    }

}
