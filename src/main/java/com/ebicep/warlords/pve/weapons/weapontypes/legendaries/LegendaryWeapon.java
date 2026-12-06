package com.ebicep.warlords.pve.weapons.weapontypes.legendaries;

import com.ebicep.warlords.pve.Spendable;

import java.util.LinkedHashMap;
import java.util.UUID;

public class LegendaryWeapon extends AbstractLegendaryWeapon {

    public LegendaryWeapon() {
    }

    public LegendaryWeapon(UUID uuid) {
        super(uuid);
    }

    public LegendaryWeapon(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public LinkedHashMap<Spendable, Long> getTitleUpgradeCost(int tier) {
        return null;
    }
}
