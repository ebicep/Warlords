package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractStrike;
import com.ebicep.warlords.abilities.internal.Damages;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.AbstractCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.CustomInstanceFlags;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.paladin.protector.ProtectorStrikeBranch;
import com.ebicep.warlords.util.bukkit.LocationUtils;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Location;
import org.bukkit.Particle;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ProtectorsStrike extends AbstractStrike<ProtectorsStrike, ProtectorsStrike.ProtectorsStrikeStats> implements Damages<ProtectorsStrike.DamageValues> {

    private final ProtectorsStrikeStats stats = new ProtectorsStrikeStats();
    private final DamageValues damageValues = new DamageValues();
    private float allyHealing = 90;
    private float selfHealing = 60;
    private int maxAllies = 2;
    private double strikeRadius = 10;
    private FloatModifiable masterLowHealthHealingPercent;

    public ProtectorsStrike() {
        super(AbstractAbilityBuilder.create("protectorsStrike").pvp());
    }

    public ProtectorsStrike(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.allyHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("allyHealing"), float.class);
        this.selfHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("selfHealing"), float.class);
        this.maxAllies = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("maxAllies"), int.class);
        this.strikeRadius = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("strikeRadius"), float.class);
        this.masterLowHealthHealingPercent = loadUpgradeValue("master.lowHealthHealingPercent");
    }

    @Override
    protected void playSoundAndEffect(Location location) {
        Utils.playGlobalSound(location, "paladin.paladinstrike.activation", 2, 1);
        randomHitEffect(location, 5, 255, 0, 0);
        EffectUtils.displayParticle(
                Particle.EFFECT,
                location.clone().add(0, 1, 0),
                4,
                (Math.random() * 2) - 1,
                (Math.random() * 2) - 1,
                (Math.random() * 2) - 1,
                1
        );
    }

    @Override
    protected boolean onHit(@Nonnull WarlordsEntity wp, @Nonnull WarlordsEntity nearPlayer) {
        nearPlayer.addInstance(InstanceBuilder
                .damage()
                .ability(this)
                .source(wp)
                .value(damageValues.strikeDamage))
                .ifPresent(warlordsDamageHealingFinalEvent -> {
            if (warlordsDamageHealingFinalEvent.getFinalEventFlag() != WarlordsDamageHealingFinalEvent.FinalEventFlag.REGULAR) {
                return;
            }
            float currentDamageValue = warlordsDamageHealingFinalEvent.getValue();
            boolean isCrit = warlordsDamageHealingFinalEvent.isCrit();
            float allyHealingMultiplier = allyHealing / 100f;
            float selfHealingMultiplier = selfHealing / 100f;
            List<WarlordsEntity> healedPlayers;
            if (pveMasterUpgrade) {
                healedPlayers = PlayerFilter
                        .entitiesAround(wp, strikeRadius, strikeRadius, strikeRadius)
                        .aliveTeammatesOfExcludingSelf(wp)
                        .limit(maxAllies)
                        .leastAliveFirst()
                        .toList();
            } else {
                healedPlayers = PlayerFilter
                        .entitiesAround(wp, strikeRadius, strikeRadius, strikeRadius)
                        .aliveTeammatesOfExcludingSelf(wp)
                        .sorted(Comparator.comparing((WarlordsEntity p) ->
                                                  new CooldownFilter<>(p, AbstractCooldown.class)
                                                          .filterCooldownClass(HolyRadianceProtector.class)
                                                          .filterCooldownFrom(wp)
                                                          .stream()
                                                          .findAny()
                                                          .isPresent() ? -1 : 1
                                          )
                                          .thenComparing(LocationUtils.sortClosestBy(WarlordsEntity::getLocation, wp.getLocation())))
                        .limit(maxAllies)
                        .toList();
            }
            // Self Heal
            wp.addInstance(InstanceBuilder.healing()
                                          .ability(this)
                                          .source(wp)
                                          .value(currentDamageValue * selfHealingMultiplier)
                                          .showAsCrit(isCrit)
                                          .customFlags(new CustomInstanceFlags.PlayersEffectedInstanceFlag(healedPlayers))
            ).ifPresent(event -> {
                new CooldownFilter<>(wp, RegularCooldown.class).filterCooldownFrom(wp)
                                                               .filterCooldownClassAndMapToObjectsOfClass(HammerOfLight.HammerOfLightData.class)
                                                               .forEach(hammerOfLight -> hammerOfLight.addAmountHealed(event.getValue()));
            });
            // Ally Heal
            if (pveMasterUpgrade) {
                for (WarlordsEntity ally : healedPlayers) {
                    boolean isLeastAlive = ally.getCurrentHealth() < ally.getMaxHealth();
                    float healing = currentDamageValue * (allyHealingMultiplier + (isLeastAlive ? masterLowHealthHealingPercent.getCalculatedValue() / 100 : 0));
                    ally.addInstance(InstanceBuilder
                            .healing()
                            .ability(this)
                            .source(wp)
                            .value(healing)
                            .showAsCrit(isCrit)
                            .flags(InstanceFlags.IGNORE_CRIT_MODIFIERS)
                            .customFlags(new CustomInstanceFlags.PlayersEffectedInstanceFlag(healedPlayers))
                    ).ifPresent(event -> {
                        new CooldownFilter<>(wp, RegularCooldown.class)
                                .filterCooldownFrom(wp)
                                .filterCooldownClassAndMapToObjectsOfClass(HammerOfLight.HammerOfLightData.class)
                                .forEach(hammerOfLight -> hammerOfLight.addAmountHealed(event.getValue()));
                    });
                }
            } else {
                for (WarlordsEntity ally : healedPlayers) {
                    ally.addInstance(InstanceBuilder
                            .healing()
                            .ability(this)
                            .source(wp)
                            .value(currentDamageValue * allyHealingMultiplier)
                            .showAsCrit(isCrit)
                            .customFlags(new CustomInstanceFlags.PlayersEffectedInstanceFlag(healedPlayers))
                    ).ifPresent(event -> {
                        new CooldownFilter<>(wp, RegularCooldown.class)
                                .filterCooldownFrom(wp)
                                .filterCooldownClassAndMapToObjectsOfClass(HammerOfLight.HammerOfLightData.class)
                                .forEach(hammerOfLight -> hammerOfLight.addAmountHealed(event.getValue()));
                    });
                }
            }
        });
        return true;
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public ProtectorsStrikeStats getAbilityStats() {
        return stats;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(damageValues.strikeDamage, maxAllies, allyHealing, selfHealing);
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("strikeRadius"), masterStat("maxAllies"), masterLowHealthHealingPercent);
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(
                master2Stat("strikeDamage"),
                master2Stat("strikeCritChance"),
                master2Stat("strikeRadius"),
                master2Stat("maxAllies")
        );
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new ProtectorStrikeBranch(abilityTree, this);
    }

    public float getAllyHealing() {
        return allyHealing;
    }

    public void setAllyHealing(float convertPercent) {
        this.allyHealing = convertPercent;
    }

    public void setSelfHealing(float selfHealing) {
        this.selfHealing = selfHealing;
    }

    public int getMaxAllies() {
        return maxAllies;
    }

    public void setMaxAllies(int maxAllies) {
        this.maxAllies = maxAllies;
    }

    public double getStrikeRadius() {
        return strikeRadius;
    }

    public void setStrikeRadius(double strikeRadius) {
        this.strikeRadius = strikeRadius;
    }

    public FloatModifiable getMasterLowHealthHealingPercent() {
        return masterLowHealthHealingPercent;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable strikeDamage = new Value.RangedValueCritable(261, 352, 20, 175);

        private List<Value> values = List.of(strikeDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.strikeDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("strikeDamage"), Value.RangedValueCritable.class);
            this.values = List.of(strikeDamage);
        }

        public Value.RangedValueCritable getStrikeDamage() {
            return strikeDamage;
        }

    }

    public static class ProtectorsStrikeStats extends AbstractStrikeStats<ProtectorsStrike, ProtectorsStrikeStats> {

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            return statsDisplay;
        }

        @Override
        public ProtectorsStrikeStats merge(ProtectorsStrikeStats other, int multiplier) {
            ProtectorsStrikeStats stats = super.merge(other, multiplier);
            return stats;
        }

        @Override
        public Class<ProtectorsStrikeStats> getClazz() {
            return ProtectorsStrikeStats.class;
        }

        @Override
        public ProtectorsStrikeStats create() {
            return new ProtectorsStrikeStats();
        }

    }

}
