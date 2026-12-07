package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractGroundSlam;
import com.ebicep.warlords.abilities.internal.Damages;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.warrior.revenant.GroundSlamBranchRevenant;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.List;
import java.util.Set;

public class GroundSlamRevenant extends AbstractGroundSlam implements Damages<GroundSlamRevenant.DamageValues> {

    private final DamageValues damageValues = new DamageValues();
    private FloatModifiable master2PercentPerEnemy;
    private FloatModifiable master2MaxPercent;
    private FloatModifiable master2DurationTicks;

    public GroundSlamRevenant() {
        super(AbstractAbilityBuilder.create("groundSlamRevenant").descriptionFallback("groundSlam").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.master2PercentPerEnemy = loadUpgradeValue("master2.percentPerEnemy");
        this.master2MaxPercent = loadUpgradeValue("master2.maxPercent");
        this.master2DurationTicks = loadUpgradeValue("master2.durationTicks");
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2PercentPerEnemy, master2DurationTicks.getRoundedValue(), master2MaxPercent);
    }

    @Override
    public Value.RangedValueCritable getSlamDamage() {
        return damageValues.slamDamage;
    }

    @Override
    protected void onSecondSlamHit(WarlordsEntity wp, Set<WarlordsEntity> playersHit) {
        if (pveMasterUpgrade2) {
            float healingBoost = 1 + Math.min(master2MaxPercent.getCalculatedValue(), playersHit.size() * master2PercentPerEnemy.getCalculatedValue()) / 100;
            wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                    "Reverberation",
                    "REVERB",
                    GroundSlamRevenant.class,
                    new GroundSlamRevenant(),
                    wp,
                    CooldownTypes.BUFF,
                    cooldownManager -> {
                    },
                    master2DurationTicks.getRoundedValue()
            ).addModifier(Modifier.MODIFY_OUTGOING_HEALING, (event, currentHealValue) -> {
                currentHealValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, healingBoost);
                    }
            ));
        }
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new GroundSlamBranchRevenant(abilityTree, this);
    }

    public FloatModifiable getMaster2PercentPerEnemy() {
        return master2PercentPerEnemy;
    }

    public FloatModifiable getMaster2MaxPercent() {
        return master2MaxPercent;
    }

    public FloatModifiable getMaster2DurationTicks() {
        return master2DurationTicks;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable slamDamage = new Value.RangedValueCritable(326, 441, 35, 200);

        private List<Value> values = List.of(slamDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.slamDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("slamDamage"), Value.RangedValueCritable.class);
            this.values = List.of(slamDamage);
        }

    }

}
