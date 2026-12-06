package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.EarthlivingWeapon;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.pve.upgrades.shaman.WeaponImbueSlots;

public class EarthlivingWeaponBranch extends AbstractUpgradeBranch<EarthlivingWeapon> {

    @Override
    public void runOnce() {
        ability.setRadius(8);
    }

    public EarthlivingWeaponBranch(AbilityTree abilityTree, EarthlivingWeapon ability) {
        super(abilityTree, ability);

        masterUpgrade2 = masterEffect(() -> {
            ability.setTickDuration(ability.getTickDuration() + 100);
        });
    }

    @Override
    protected void registerSlots() {
        WeaponImbueSlots.register(
                this::slot,
                () -> (float) ability.getWeaponDamage(),
                value -> ability.setWeaponDamage((int) (float) value),
                "Weapon Damage"
        );
        WeaponImbueSlots.registerProcs(this::slot, ability::getProcChance, ability::setProcChance, ability::getMaxHits, ability::setMaxHits, "Earthliving Weapon Hit");
    }
}
