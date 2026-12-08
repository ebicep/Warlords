package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractEnergySeer;
import com.ebicep.warlords.abilities.internal.Heals;
import com.ebicep.warlords.abilities.internal.icon.PurpleAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.arcanist.luminary.EnergySeerBranchLuminary;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Particle;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class EnergySeerLuminary extends AbstractEnergySeer<AbstractEnergySeer.EnergySeerData> implements PurpleAbilityIcon, Heals<EnergySeerLuminary.HealingValues> {

    private int healingIncrease = 20;
    private int hexPierceIncrease;

    public EnergySeerLuminary() {
        super(AbstractAbilityBuilder.create("energySeerLuminary").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.healingIncrease = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("healingIncrease"), int.class);
        this.hexPierceIncrease = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("hexPierceIncrease"), int.class);
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        wp.getAbilitiesMatching(MercifulHex.class).forEach(mercifulHex -> {
            mercifulHex.setMaxAlliesHit(mercifulHex.getMaxAlliesHit() + hexPierceIncrease);
            if (pveMasterUpgrade2) {
                // the same name replaces the last one, so it doesn't stack
                mercifulHex.getEnergyCost().addModifier(
                        FloatModifiable.ModifierType.ADDITIVE,
                        "Benevolent Gaze",
                        -master2Value("hexEnergyCostReduction"),
                        getDurationTicks()
                );
            }
            mercifulHex.queueUpdateItem();
        });
        return super.onActivateInternal(wp);
    }

    @Override
    public List<Object> getDescriptionVariables() {
        if (inPve) {
            List<Object> variables = new ArrayList<>();
            variables.add(healingIncrease);
            variables.add(energyRestore);
            variables.add(hexPierceIncrease);
            variables.add(getDurationTicks());
            variables.add(epsDecrease);
            variables.add(speedBuff);
            variables.add(postEffectTickDuration);
            return variables;
        }
        return List.of(energyRestore, hexPierceIncrease, getDurationTicks(), epsDecrease, speedBuff, postEffectTickDuration);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("healingIncrease"), masterStat("energyRestore"));
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("duration"), master2CooldownPercent(), master2Value("hexEnergyCostReduction"), master2Value("hexRadius"), 1);
    }

    @Override
    public EnergySeerData getDataObject() {
        return new EnergySeerData();
    }

    @Override
    public Class<EnergySeerData> getDataClass() {
        return EnergySeerData.class;
    }

    @Override
    protected void onEnd(WarlordsEntity wp, EnergySeerData data) {
        super.onEnd(wp, data);
        if (pveMasterUpgrade2) {
            PlayerFilter.entitiesAround(wp, master2Value("hexRadius")).aliveTeammatesOfExcludingSelf(wp).forEach(warlordsEntity -> {
                MercifulHex.giveMercifulHex(wp, warlordsEntity);
                EffectUtils.playParticleLinkAnimation(warlordsEntity.getLocation(), wp.getLocation(), Particle.HAPPY_VILLAGER, 1, 1.25, -1);
            });
        }
    }

    @Override
    protected void onEndForce(WarlordsEntity wp, EnergySeerData data) {
        wp.getAbilitiesMatching(MercifulHex.class).forEach(mercifulHex -> {
            mercifulHex.setMaxAlliesHit(mercifulHex.getMaxAlliesHit() - hexPierceIncrease);
            mercifulHex.queueUpdateItem();
        });
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new EnergySeerBranchLuminary(abilityTree, this);
    }

    public int getHealingIncrease() {
        return healingIncrease;
    }

    public void setHealingIncrease(int healingIncrease) {
        this.healingIncrease = healingIncrease;
    }

}
