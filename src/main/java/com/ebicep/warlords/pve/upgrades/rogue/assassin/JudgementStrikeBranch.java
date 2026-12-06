package com.ebicep.warlords.pve.upgrades.rogue.assassin;

import com.ebicep.warlords.abilities.JudgementStrike;
import com.ebicep.warlords.abilities.internal.DamageCheck;
import com.ebicep.warlords.abilities.internal.Value;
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
            ability.getDamageValues().getStrikeDamage().min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                    "Master Upgrade Branch", .15f
            );
            ability.getDamageValues().getStrikeDamage().max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                    "Master Upgrade Branch", .15f
            );
            ability.getHealValues().getStrikeHealing().value().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 100);
            ability.getEnergyCost().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", -10);
            ability.setStrikeCritInterval(2);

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
                                    "Death Strike", DamageCheck.clamp(event.getWarlordsEntity().getMaxHealth() * 0.01f)
                            );
                        }
                    }
            ));
        });
        masterUpgrade2 = masterEffect(() -> {
            ability.getDamageValues().getStrikeDamage().critMultiplier().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Master Upgrade Branch", 30);
        });
    }

    @Override
    public void runOnce() {
        Value.RangedValueCritable damage = ability.getDamageValues().getStrikeDamage();
        damage.min().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .2f);
        damage.max().addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, "PvE", .2f);
        ability.setDamageIncreaseHealthThreshold(ability.getDamageIncreaseHealthThreshold() + 30);
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        slot("strikeHealing", () -> UpgradeSlot.modifier(UpgradeCategory.HEALING, "+{v} Healing on Strike Kill", ability.getHealValues().getStrikeHealing().value(), FloatModifiable.ModifierType.ADDITIVE, 1));
    }
}
