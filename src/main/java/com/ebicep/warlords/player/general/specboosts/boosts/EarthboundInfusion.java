package com.ebicep.warlords.player.general.specboosts.boosts;

import com.ebicep.warlords.abilities.ChainHeal;
import com.ebicep.warlords.abilities.EarthlivingWeapon;
import com.ebicep.warlords.events.player.ingame.WarlordsAddCooldownEvent;
import com.ebicep.warlords.player.general.specboosts.SpecBoostManager;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.AbstractCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.type.CustomInstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.event.EventHandler;

import java.util.List;

public class EarthboundInfusion implements SpecBoostManager.SpecBoost<EarthboundInfusion> {

    private int healthIncrease;
    private float earthlivingCooldownReductionSeconds;
    private int earthlivingDurationDecreaseTicks;
    private int earthlivingExtraGuaranteedHits;
    private int earthlivingSingleHealBonus;
    private int chainHealRangeIncrease;
    private float knockbackResistancePercent;

    @Override
    public void init() {
        this.healthIncrease = getValue("healthIncrease", int.class);
        this.earthlivingCooldownReductionSeconds = getValue("earthlivingCooldownReductionSeconds", float.class);
        this.earthlivingDurationDecreaseTicks = getValue("earthlivingDurationDecreaseTicks", int.class);
        this.earthlivingExtraGuaranteedHits = getValue("earthlivingExtraGuaranteedHits", int.class);
        this.earthlivingSingleHealBonus = getValue("earthlivingSingleHealBonus", int.class);
        this.chainHealRangeIncrease = getValue("chainHealRangeIncrease", int.class);
        this.knockbackResistancePercent = getValue("knockbackResistancePercent", float.class);
    }

    @Override
    public String getConfigFieldName() {
        return "earthboundInfusion";
    }

    @Override
    public int getMaxDescriptionWidth() {
        return 151;
    }

    @Override
    public List<Object> getVariables() {
        return List.of(healthIncrease,
                earthlivingCooldownReductionSeconds,
                earthlivingDurationDecreaseTicks,
                earthlivingExtraGuaranteedHits,
                earthlivingSingleHealBonus,
                chainHealRangeIncrease,
                knockbackResistancePercent
        );
    }

    @Override
    public SpecBoostManager.Boost create() {
        return new Boost();
    }

    @Override
    public EarthboundInfusion get() {
        return this;
    }

    public class Boost implements SpecBoostManager.Boost {

        private WarlordsEntity warlordsEntity;

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            this.warlordsEntity = warlordsPlayer;
            warlordsPlayer.getHealth().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Spec Boost (Base)", healthIncrease);
            warlordsPlayer.getAbilitiesMatching(EarthlivingWeapon.class).forEach(earthlivingWeapon -> {
                earthlivingWeapon.getCooldown().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Spec Boost", -earthlivingCooldownReductionSeconds);
                earthlivingWeapon.getTickDuration().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Spec Boost", -earthlivingDurationDecreaseTicks);
                earthlivingWeapon.setGuaranteedHits(earthlivingWeapon.getGuaranteedHits() + earthlivingExtraGuaranteedHits);
            });
            warlordsPlayer.getAbilitiesMatching(ChainHeal.class).forEach(chainHeal -> {
                chainHeal.setRadius(chainHeal.getRadius() + chainHealRangeIncrease);
            });
            warlordsPlayer.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    getStringName(),
                    null,
                    Boost.class,
                    null,
                    warlordsPlayer,
                    CooldownTypes.SPEC_BOOST,
                    cooldownManager -> {},
                    false
            ).addModifier(Modifier.MODIFY_OUTGOING_HEALING, (event, currentHealValue) -> {
                        if (event.getWarlordsEntity().equals(warlordsPlayer) && event.getSource().equals(warlordsPlayer) && event.getCause().equals("Earthliving Weapon")) {
                            List<CustomInstanceFlags> customFlags = event.getCustomFlags();
                            for (CustomInstanceFlags customFlag : customFlags) {
                                if (customFlag instanceof CustomInstanceFlags.PlayersEffectedInstanceFlag(List<WarlordsEntity> healedPlayers) && healedPlayers.isEmpty()) {
                                    currentHealValue.addModifier(FloatModifiable.ModifierType.ADDITIVE, getStringName(), earthlivingSingleHealBonus);
                                }
                            }
                        }
                    }
            ));
        }

        @EventHandler(ignoreCancelled = true)
        public void onCooldownAddEvent(WarlordsAddCooldownEvent event) {
            if (!warlordsEntity.equals(event.getWarlordsEntity())) {
                return;
            }
            AbstractCooldown<?> cooldown = event.getAbstractCooldown();
            if (!(cooldown instanceof RegularCooldown<?> regularCooldown)) {
                return;
            }
            if (!(cooldown.getCooldownObject() instanceof EarthlivingWeapon.EarthlivingData) || !cooldown.getFrom().equals(warlordsEntity)) {
                return;
            }
            warlordsEntity.addKnockbackModifier(warlordsEntity, getStringName(), -knockbackResistancePercent, regularCooldown);
        }

    }

}
