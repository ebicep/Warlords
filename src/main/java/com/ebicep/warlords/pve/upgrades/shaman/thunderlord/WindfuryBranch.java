package com.ebicep.warlords.pve.upgrades.shaman.thunderlord;

import com.ebicep.warlords.abilities.WindfuryWeapon;
import com.ebicep.warlords.abilities.internal.DamageCheck;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.pve.upgrades.shaman.WeaponImbueSlots;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import com.ebicep.warlords.util.warlords.modifiablevalues.MultiFloatModifiable;
import org.bson.Document;

import java.util.List;

/**
 * Trees and the first master upgrade come from the UPGRADE_TREES config ("windfuryWeapon").
 * The second master upgrade is still built here.
 */
public class WindfuryBranch extends AbstractUpgradeBranch<WindfuryWeapon> {

    public WindfuryBranch(AbilityTree abilityTree, WindfuryWeapon ability) {
        super(abilityTree, ability);

        masterUpgrade2 = new Upgrade(
                "Elemental Fury",
                "Windfury - Master Upgrade",
                """
                        +15% Proc chance

                        For every Windfury proc, increase movement speed by 2.5% and reduce damage taken by 2.5% for the duration of Windfury, max 25% and 15% respectively.
                        """,
                50000,
                () -> {
                    ability.setProcChance(ability.getProcChance() + 15);
                }
        );
    }

    @Override
    protected void registerSlots() {
        WeaponImbueSlots.register(this::slot, ability::getWeaponDamage, ability::setWeaponDamage, "Windfury Damage");
        WeaponImbueSlots.registerProcs(this::slot, ability::getProcChance, ability::setProcChance, ability::getMaxHits, ability::setMaxHits, "Windfury Hit");
    }

    @Override
    protected List<Object> getMasterVariables(String key, Document master) {
        if (key.equals("master")) {
            return List.of(getConfigFloat("master.maxHealthDamagePercent"), getConfigFloat("master.damageResistanceShred"));
        }
        return List.of();
    }

    @Override
    protected void onMasterUpgrade(String key, Document master) {
        if (!key.equals("master")) {
            return;
        }
        float maxHealthDamage = getConfigFloat("master.maxHealthDamagePercent") / 100;
        ability.setDamageResistanceShred(getConfigFloat("master.damageResistanceShred"));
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
    }

}
