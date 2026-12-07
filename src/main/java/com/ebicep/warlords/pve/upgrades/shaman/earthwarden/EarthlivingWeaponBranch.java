package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.EarthlivingWeapon;
import com.ebicep.warlords.pve.upgrades.*;

public class EarthlivingWeaponBranch extends AbstractUpgradeBranch<EarthlivingWeapon> {

    public EarthlivingWeaponBranch(AbilityTree abilityTree, EarthlivingWeapon ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("weaponDamage", () -> UpgradeSlot.intStat(UpgradeCategory.DAMAGE, "+{v}% Weapon Damage", ability::getWeaponDamage, ability::setWeaponDamage));
        slot("procChance", () -> UpgradeSlot.stat(UpgradeCategory.LUCK, "+{v}% Proc Chance", ability::getProcChance, ability::setProcChance));
        slot("maxHits", () -> UpgradeSlot.intStat(UpgradeCategory.LUCK, "+{v} Earthliving Weapon Hit", ability::getMaxHits, ability::setMaxHits));
        statSlot("radius", ability::getRadius, ability::setRadius);
    }
}
