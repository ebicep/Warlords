package com.ebicep.warlords.abilities.internal;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public interface Heals<T extends Value.ValueHolder> {

    static Component formatHealingPercent(Value.SetValue setValue) {
        return Component.text(AbstractAbility.format(setValue.getValue()) + "%", NamedTextColor.GREEN);
    }

    T getHealValues();

}
