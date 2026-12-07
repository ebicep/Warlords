package com.ebicep.warlords.pve.upgrades.shaman.thunderlord;

import com.ebicep.warlords.abilities.WindfuryWeapon;
import com.ebicep.warlords.abilities.internal.DamageCheck;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import com.ebicep.warlords.util.warlords.modifiablevalues.MultiFloatModifiable;

/**
 * Trees and master upgrades come from the UPGRADE_TREES config ("windfuryWeapon").
 */
public class WindfuryBranch extends AbstractUpgradeBranch<WindfuryWeapon> {

    public WindfuryBranch(AbilityTree abilityTree, WindfuryWeapon ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {
            float maxHealthDamage = ability.masterValue("maxHealthDamagePercent") / 100;
            abilityTree.getWarlordsPlayer().getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "MAX HP DAMAGE (Shredding Fury)",
                    null,
                    WindfuryBranch.class,
                    null,
                    abilityTree.getWarlordsPlayer(),
                    CooldownTypes.MASTERY,
                    cm -> {},
                    false
            ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                        if (event.getCause().equals("Windfury Weapon")) {
                            currentDamageValue.addModifier(50, MultiFloatModifiable.ApplyFloatModifiableType.ADDITIVE, FloatModifiable.ModifierType.ADDITIVE,
                                    "Shredding Fury", DamageCheck.clamp(event.getWarlordsEntity().getMaxHealth() * maxHealthDamage)
                            );
                        }
                    }
            ));
        });

    }

    @Override
    protected void registerSlots() {
        slot("weaponDamage", UpgradeCategory.DAMAGE, "+{v}% Windfury Damage", () -> UpgradeSlot.stat(ability::getWeaponDamage, ability::setWeaponDamage));
        slot("procChance", UpgradeCategory.LUCK, "+{v}% Proc Chance", () -> UpgradeSlot.modifier(ability.getProcChance(), FloatModifiable.ModifierType.ADDITIVE, 1));
        slot("maxHits", UpgradeCategory.LUCK, "+{v} Windfury Hit", () -> UpgradeSlot.intStat(ability::getMaxHits, ability::setMaxHits));
    }
}
