package com.ebicep.warlords.pve.upgrades.mage.pyromancer;

import com.ebicep.warlords.abilities.Fireball;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.UpgradeCategory;
import com.ebicep.warlords.pve.upgrades.UpgradeSlot;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bson.Document;

import java.util.List;

/**
 * Trees and master upgrades come from the UPGRADE_TREES config ("fireball").
 */
public class FireballBranch extends AbstractUpgradeBranch<Fireball> {

    public FireballBranch(AbilityTree abilityTree, Fireball ability) {
        super(abilityTree, ability);
    }

    @Override
    protected void registerSlots() {
        damageSlot("fireballDamage", ability.getDamageValues().getFireballDamage());
        slot("projectileSpeed", () -> UpgradeSlot.modifier(
                UpgradeCategory.SPEED,
                "+{v}% Projectile Speed",
                ability.getProjectileSpeed(),
                FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                .01f
        ));
    }

    @Override
    protected List<Object> getMasterVariables(String key, Document master) {
        return switch (key) {
            case "master" -> List.of(
                    getConfigFloat("master.directHitMultiplierIncrease"),
                    getConfigInt("master.burnDurationTicks"),
                    getConfigFloat("master.burnDamageTakenPercent"),
                    getConfigFloat("master.burnMaxHealthPercent")
            );
            case "master2" -> List.of(
                    getConfigInt("master2.shotsFired"),
                    getConfigInt("master2.igniteDelayTicks"),
                    ability.getDamageValues().getIgniteDamage()
            );
            default -> List.of();
        };
    }

    @Override
    protected void onMasterUpgrade(String key, Document master) {
        switch (key) {
            case "master" -> {
                ability.setDirectHitMultiplier(ability.getDirectHitMultiplier() + getConfigFloat("master.directHitMultiplierIncrease"));
                ability.setBurnDurationTicks(getConfigInt("master.burnDurationTicks"));
                ability.setBurnDamageTakenPercent(getConfigFloat("master.burnDamageTakenPercent"));
                ability.setBurnMaxHealthPercent(getConfigFloat("master.burnMaxHealthPercent"));
            }
            case "master2" -> {
                ability.setShotsFiredAtATime(getConfigInt("master2.shotsFired"));
                ability.setIgniteDelayTicks(getConfigInt("master2.igniteDelayTicks"));
                ability.setIgniteRadius(getConfigFloat("master2.igniteRadius"));
            }
        }
    }
}
