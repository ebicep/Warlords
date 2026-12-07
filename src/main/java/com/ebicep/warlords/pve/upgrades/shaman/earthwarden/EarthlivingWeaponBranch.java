package com.ebicep.warlords.pve.upgrades.shaman.earthwarden;

import com.ebicep.warlords.abilities.EarthlivingWeapon;
import com.ebicep.warlords.pve.upgrades.*;

public class EarthlivingWeaponBranch extends AbstractUpgradeBranch<EarthlivingWeapon> {

    public EarthlivingWeaponBranch(AbilityTree abilityTree, EarthlivingWeapon ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        slot("weaponDamage", UpgradeCategory.DAMAGE, "+{v}% Weapon Damage", () -> UpgradeSlot.intStat(ability::getWeaponDamage, ability::setWeaponDamage));
        slot("procChance", UpgradeCategory.LUCK, "+{v}% Proc Chance", () -> UpgradeSlot.stat(ability::getProcChance, ability::setProcChance));
        slot("maxHits", UpgradeCategory.LUCK, "+{v} Earthliving Weapon Hit", () -> UpgradeSlot.intStat(ability::getMaxHits, ability::setMaxHits));
        statSlot("radius", ability::getRadius, ability::setRadius);
    }
}
