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

        masterUpgrade = new Upgrade(
                "Loamliving Weapon",
                "Earthliving Weapon - Master Upgrade",
                "Each additional Earthliving Weapon proc on an enemy stuns them for 2 seconds. After 2 seconds they will emit a shockwave that heals all " +
                        "nearby allies for 10% of their missing health and restore energy equal to the same amount.",
                50000,
                () -> {

                }
        );
        masterUpgrade2 = new Upgrade(
                "Gaianic Gift",
                "Earthliving Weapon - Master Upgrade",
                """
                        +5s Duration
                        
                        EPH is increased by 10 for the duration of Earthliving. Additionally, the first Earthliving proc on each enemy will be a guaranteed crit.
                        """,
                50000,
                () -> {
                    ability.setTickDuration(ability.getTickDuration() + 100);
                }
        );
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
