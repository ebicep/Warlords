package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.JudgementStrike;
import com.ebicep.warlords.abilities.internal.DamageCheck;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import com.ebicep.warlords.util.warlords.modifiablevalues.MultiFloatModifiable;

public class JudgementStrikeBranch extends AbstractUpgradeBranch<JudgementStrike> {

    public JudgementStrikeBranch(AbilityTree abilityTree, JudgementStrike ability) {
        super(abilityTree, ability);

        masterUpgrade = masterEffect(() -> {

            abilityTree.getWarlordsPlayer().getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "MAX HP DAMAGE (Death Strike)",
                    null,
                    JudgementStrikeBranch.class,
                    null,
                    abilityTree.getWarlordsPlayer(),
                    CooldownTypes.MASTERY,
                    cm -> {},
                    false
            ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                        if (event.getCause().equals("Judgement Strike")) {
                            currentDamageValue.addModifier(50, MultiFloatModifiable.ApplyFloatModifiableType.ADDITIVE, FloatModifiable.ModifierType.ADDITIVE,
                                    "Death Strike", DamageCheck.clamp(event.getWarlordsEntity().getMaxHealth() * ability.getMasterMaxHealthDamagePercent().getCalculatedValue() / 100)
                            );
                        }
                    }
            ));
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        slot("strikeHealing", () -> UpgradeSlot.modifier(UpgradeCategory.HEALING, "+{v} Healing on Strike Kill", ability.getHealValues().getStrikeHealing().value(), FloatModifiable.ModifierType.ADDITIVE, 1));
        addSlot("strikeCritMultiplier", ability.getDamageValues().getStrikeDamage().critMultiplier());
        intStatSlot("strikeCritInterval", ability::getStrikeCritInterval, ability::setStrikeCritInterval);
        intStatSlot("damageIncreaseHealthThreshold", ability::getDamageIncreaseHealthThreshold, ability::setDamageIncreaseHealthThreshold);
    }
}
