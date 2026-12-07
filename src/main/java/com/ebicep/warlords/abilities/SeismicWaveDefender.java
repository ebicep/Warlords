package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.warrior.defender.SeismicWaveBranchDefender;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.UUID;

public class SeismicWaveDefender extends AbstractSeismicWave implements CanReduceCooldowns, Damages<SeismicWaveDefender.DamageValues> {

    private final DamageValues damageValues = new DamageValues();
    private int cooldownReductionHits = 0;
    private FloatModifiable masterMaxDamageMultiplier;
    private FloatModifiable masterMaxDamageBlocks;
    private FloatModifiable master2CooldownReductionSeconds;
    private FloatModifiable master2MaxCooldownReductionSeconds;

    public SeismicWaveDefender() {
        super(AbstractAbilityBuilder.create("seismicWaveDefender").descriptionFallback("seismicWave").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.masterMaxDamageMultiplier = loadUpgradeValue("master.maxDamageMultiplier");
        this.masterMaxDamageBlocks = loadUpgradeValue("master.maxDamageBlocks");
        this.master2CooldownReductionSeconds = loadUpgradeValue("master2.cooldownReductionSeconds");
        this.master2MaxCooldownReductionSeconds = loadUpgradeValue("master2.maxCooldownReductionSeconds");
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("size"), masterMaxDamageMultiplier, masterMaxDamageBlocks);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("size"), master2CooldownReductionSeconds, master2MaxCooldownReductionSeconds);
    }

    @Override
    protected void onHit(@Nonnull WarlordsEntity wp, UUID abilityUUID, int i, WarlordsEntity waveTarget) {
        float multiplier = 1;
        if (pveMasterUpgrade) {
            multiplier = (masterMaxDamageMultiplier.getCalculatedValue() - 1) * Math.min(i + 1, masterMaxDamageBlocks.getCalculatedValue()) / masterMaxDamageBlocks.getCalculatedValue() + 1;
        }
        waveTarget.addInstance(InstanceBuilder
                .damage()
                .ability(this)
                .source(wp)
                .min(damageValues.waveDamage.getMinValue() * multiplier)
                .max(damageValues.waveDamage.getMaxValue() * multiplier)
                .crit(damageValues.waveDamage)
                .uuid(abilityUUID)
        ).ifPresent(event -> {
            onHitFinalEvent(wp, waveTarget);
            if (pveMasterUpgrade2 && cooldownReductionHits * master2CooldownReductionSeconds.getCalculatedValue() < master2MaxCooldownReductionSeconds.getCalculatedValue()) {
                float cdReduction = master2CooldownReductionSeconds.getCalculatedValue();
                wp.getAbilitiesMatching(LastStand.class).forEach(lastStand -> lastStand.subtractCurrentCooldown(cdReduction));
                cooldownReductionHits++;
            }
        });

    }

    @Override
    public boolean onActivate(@Nonnull WarlordsEntity wp) {
        cooldownReductionHits = 0;
        return super.onActivate(wp);
    }

    @Override
    public Value.RangedValueCritable getWaveDamage() {
        return damageValues.waveDamage;
    }

    @Override
    public boolean canReduceCooldowns() {
        return pveMasterUpgrade2;
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new SeismicWaveBranchDefender(abilityTree, this);
    }

    public FloatModifiable getMasterMaxDamageMultiplier() {
        return masterMaxDamageMultiplier;
    }

    public FloatModifiable getMasterMaxDamageBlocks() {
        return masterMaxDamageBlocks;
    }

    public FloatModifiable getMaster2CooldownReductionSeconds() {
        return master2CooldownReductionSeconds;
    }

    public FloatModifiable getMaster2MaxCooldownReductionSeconds() {
        return master2MaxCooldownReductionSeconds;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable waveDamage = new Value.RangedValueCritable(455, 616, 25, 200);

        private List<Value> values = List.of(waveDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.waveDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("waveDamage"), Value.RangedValueCritable.class);
            this.values = List.of(waveDamage);
        }

    }

}
