package com.ebicep.warlords.pve.upgrades.paladin.avenger;

import com.ebicep.warlords.abilities.AvengersStrike;
import com.ebicep.warlords.abilities.internal.DamageCheck;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.player.ingame.motionsystem.MotionModifier;
import com.ebicep.warlords.player.ingame.motionsystem.MotionModifierBuilder;
import com.ebicep.warlords.pve.upgrades.*;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import com.ebicep.warlords.util.warlords.modifiablevalues.MultiFloatModifiable;

public class AvengerStrikeBranch extends AbstractUpgradeBranch<AvengersStrike> {

    public AvengerStrikeBranch(AbilityTree abilityTree, AvengersStrike ability) {
        super(abilityTree, ability);
        WarlordsPlayer warlordsPlayer = abilityTree.getWarlordsPlayer();

        masterUpgrade = masterEffect(() -> {

            warlordsPlayer.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "MAX HP DAMAGE (Avenger's Slash)",
                    null,
                    AvengerStrikeBranch.class,
                    null,
                    abilityTree.getWarlordsPlayer(),
                    CooldownTypes.MASTERY,
                    cm -> {},
                    false
            ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                        boolean isAboveElite = event.getWarlordsEntity() instanceof WarlordsNPC npc && npc.getMob().getInternalLevel() >= 4;
                        boolean isNotDuplicateStrike =
                                !event.getFlags().contains(InstanceFlags.AVENGER_WRATH_STRIKE) ||
                                        !event.getFlags().contains(InstanceFlags.DUPLICATE_AVENGER_STRIKE);

                        if (isAboveElite && event.getCause().equals("Avenger's Strike") && isNotDuplicateStrike) {
                            currentDamageValue.addModifier(50, MultiFloatModifiable.ApplyFloatModifiableType.ADDITIVE, FloatModifiable.ModifierType.ADDITIVE,
                                    "Avenger's Slash", DamageCheck.clamp(event.getWarlordsEntity().getMaxHealth() * ability.getMasterEliteMaxHealthPercent().getCalculatedValue() / 100)
                            );
                        }
                    }
            ));
        });
        masterUpgrade2 = masterEffect(() -> {
            MotionModifier modifier = new MotionModifierBuilder().setFrom(warlordsPlayer)
                                                                 .setName("Avenging Strike")
                                                                 .setModifier(0)
                                                                 .setDuration(Integer.MAX_VALUE)
                                                                 .build();
            warlordsPlayer.addSpeedModifier(modifier);
            warlordsPlayer.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Avenging Strike",
                    null,
                    AvengerStrikeBranch.class,
                    null,
                    warlordsPlayer,
                    CooldownTypes.MASTERY,
                    cooldownManager -> {
                    },
                    false,
                    (cooldown, ticksElapsed) -> {
                        if (ticksElapsed % 20 == 0) {
                            float enemyRadius = ability.getMaster2EnemyRadius().getCalculatedValue();
                            float speedPercent = ability.getMaster2SpeedPercent().getCalculatedValue();
                            long enemiesNearBy = PlayerFilter.entitiesAround(warlordsPlayer, enemyRadius, enemyRadius, enemyRadius)
                                                             .aliveEnemiesOf(warlordsPlayer)
                                                             .stream()
                                                             .count();
                            float oldModifier = modifier.getModifier();
                            if (enemiesNearBy >= ability.getMaster2EnemyThreshold().getCalculatedValue() && oldModifier != speedPercent) {
                                modifier.setModifier(speedPercent);
                            } else if (oldModifier != 0) {
                                modifier.setModifier(0);
                            }
                        }
                    }
            ));
        });
    }

    @Override
    protected void registerSlots() {
        damageSlot("strikeDamage", ability.getDamageValues().getStrikeDamage());
        slot("energySteal", () -> UpgradeSlot.stat(UpgradeCategory.ENERGIZE, "+{v} Energy Steal", ability::getEnergySteal, ability::setEnergySteal));
        addSlot("strikeCritChance", ability.getDamageValues().getStrikeDamage().critChance());
    }
}
