package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractConsecrate;
import com.ebicep.warlords.abilities.internal.Damages;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.circle.CircleEffect;
import com.ebicep.warlords.effects.circle.CircumferenceEffect;
import com.ebicep.warlords.effects.circle.DoubleLineEffect;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.paladin.crusader.ConsecrateBranchCrusader;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class ConsecrateCrusader extends AbstractConsecrate implements Damages<ConsecrateCrusader.DamageValues> {

    private final DamageValues damageValues = new DamageValues();

    public ConsecrateCrusader() {
        super(AbstractAbilityBuilder.create("consecrateCrusader").descriptionFallback("consecrate").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(
                master2Int("pulseIntervalTicks"),
                master2Stat("hitboxRadius"),
                master2Value("energyPerEnemy"),
                master2Value("maxEnergyPerPulse")
        );
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        if (!pveMasterUpgrade2) {
            return super.onActivateInternal(wp);
        }
        Location location = wp.getLocation().clone();
        Utils.playGlobalSound(location, "paladin.consecrate.activation", 2, 1);
        float radius = hitBox.getCalculatedValue();
        CircleEffect circleEffect = new CircleEffect(wp.getGame(),
                wp.getTeam(),
                location,
                radius,
                new CircumferenceEffect(Particle.DUST, new Particle.DustOptions(Color.fromRGB(255, 215, 0), 1)).particlesPerCircumference(.25),
                new DoubleLineEffect(Particle.DUST, new Particle.DustOptions(Color.fromRGB(255, 255, 100), 1))
        );
        wp.getCooldownManager().addCooldown(new RegularCooldown<>(
                name,
                null,
                AbstractConsecrate.class,
                null,
                wp,
                CooldownTypes.ABILITY,
                cooldownManager -> {},
                cooldownManager -> {},
                false,
                getDurationTicks(),
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    Location updatedLocation = wp.getLocation();
                    circleEffect.setCenter(updatedLocation);
                    if (ticksElapsed % 5 == 0) {
                        circleEffect.playEffects();
                    }
                    if (ticksElapsed % Math.max(1, master2Int("pulseIntervalTicks")) == 0) {
                        AtomicInteger energyGiven = new AtomicInteger();
                        PlayerFilter.entitiesAround(updatedLocation, radius, 6, radius).aliveEnemiesOf(wp).forEach(enemy -> {
                            getAbilityStats().addPlayersHit();
                            enemy.addInstance(InstanceBuilder
                                    .damage()
                                    .ability(this)
                                    .source(wp)
                                    .value(damageValues.consecrateDamage)
                                    .flags(InstanceFlags.DOT)
                            );
                            if (energyGiven.get() < master2Value("maxEnergyPerPulse")) {
                                energyGiven.addAndGet(master2Int("energyPerEnemy"));
                                wp.addEnergy(wp, "Sanctifying Ring", master2Value("energyPerEnemy"));
                            }
                        });
                    }
                })
        ).addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                    if (event.getFlags().contains(InstanceFlags.STRIKE_IN_CONS)) {
                        return;
                    }
                    event.getFlags().add(InstanceFlags.STRIKE_IN_CONS);
                    addStrikesBoosted();
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, convertToMultiplicationDecimal(strikeDamageBoost));
        }));
        return true;
    }

    @Nonnull
    @Override
    public String getStrikeName() {
        return "Crusader's Strike";
    }

    @Override
    public Value.RangedValueCritable getConsecrateDamage() {
        return damageValues.consecrateDamage;
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new ConsecrateBranchCrusader(abilityTree, this);
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable consecrateDamage = new Value.RangedValueCritable(144, 194, 20, 175);

        private List<Value> values = List.of(consecrateDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.consecrateDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(),
                    builder.getAppendedFieldNameDamage("consecrateDamage"),
                    Value.RangedValueCritable.class
            );
            this.values = List.of(consecrateDamage);
        }

        public Value.RangedValueCritable getConsecrateDamage() {
            return consecrateDamage;
        }

    }

}
