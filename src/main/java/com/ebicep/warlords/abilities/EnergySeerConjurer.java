package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractEnergySeer;
import com.ebicep.warlords.abilities.internal.Heals;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.WarlordsEnergyUseEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.arcanist.conjurer.EnergySeerBranchConjurer;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Color;
import org.bukkit.Particle;

import java.util.ArrayList;
import java.util.List;

public class EnergySeerConjurer extends AbstractEnergySeer<EnergySeerConjurer.EnergySeerConjurerData> implements Heals<EnergySeerConjurer.HealingValues> {

    private int damageIncrease = 10;
    private FloatModifiable master2AllyRadius;
    private FloatModifiable master2EnergyGainPercent;

    public EnergySeerConjurer() {
        super(AbstractAbilityBuilder.create("energySeerConjurer").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.damageIncrease = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageIncrease"), int.class);
        this.master2AllyRadius = loadUpgradeValue("master2.allyRadius");
        this.master2EnergyGainPercent = loadUpgradeValue("master2.energyGainPercent");
    }

    @Override
    public EnergySeerConjurerData getDataObject() {
        return new EnergySeerConjurerData();
    }

    @Override
    public Class<EnergySeerConjurerData> getDataClass() {
        return EnergySeerConjurerData.class;
    }

    @Override
    protected void onEnd(WarlordsEntity wp, EnergySeerConjurer.EnergySeerConjurerData data) {
        super.onEnd(wp, data);
        EffectUtils.displayParticle(Particle.DUST, wp.getLocation().add(0, 1.2, 0), 3, 0.3, 0.2, 0.3, 0, new Particle.DustOptions(Color.fromRGB(255, 255, 0), 2));
    }

    @Override
    protected void onEnergyUsed(WarlordsEntity wp, WarlordsEnergyUseEvent.Post event, EnergySeerConjurerData data) {
        if (!pveMasterUpgrade2) {
            return;
        }
        WarlordsEntity warlordsEntity = event.getWarlordsEntity();
        if (warlordsEntity.isEnemy(wp) || warlordsEntity.equals(wp)) {
            return;
        }
        if (wp.getLocation().distanceSquared(warlordsEntity.getLocation()) > Math.pow(master2AllyRadius.getCalculatedValue(), 2)) {
            return;
        }
        float amount = event.getEnergyUsed() * master2EnergyGainPercent.getCalculatedValue() / 100;
        wp.addEnergy(wp, name, amount);
    }

    @Override
    public List<Object> getDescriptionVariables() {
        if (inPve) {
            List<Object> variables = new ArrayList<>();
            variables.add(damageIncrease);
            variables.addAll(getSharedEnergySeerDescriptionVariables());
            return variables;
        }
        return getSharedEnergySeerDescriptionVariables();
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("damageIncrease"), masterStat("energyRestore"));
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("duration"), master2AllyRadius, master2EnergyGainPercent);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new EnergySeerBranchConjurer(abilityTree, this);
    }

    public int getDamageIncrease() {
        return damageIncrease;
    }

    public void setDamageIncrease(int damageIncrease) {
        this.damageIncrease = damageIncrease;
    }

    public FloatModifiable getMaster2AllyRadius() {
        return master2AllyRadius;
    }

    public FloatModifiable getMaster2EnergyGainPercent() {
        return master2EnergyGainPercent;
    }

    public static class EnergySeerConjurerData extends EnergySeerData {

        private float allyEnergyUsed = 0;

        public float getAllyEnergyUsed() {
            return allyEnergyUsed;
        }

        public void setAllyEnergyUsed(float allyEnergyUsed) {
            this.allyEnergyUsed = allyEnergyUsed;
        }

    }

}
