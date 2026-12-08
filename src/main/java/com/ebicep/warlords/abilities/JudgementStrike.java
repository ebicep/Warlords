package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.rogue.assassin.JudgementStrikeBranch;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

public class JudgementStrike extends AbstractStrike<JudgementStrike, JudgementStrike.JudgementStrikeStats> implements Damages<JudgementStrike.DamageValues>, Heals<JudgementStrike.HealingValues> {

    protected int attacksDone = 0;
    private final JudgementStrikeStats stats = new JudgementStrikeStats();
    private final DamageValues damageValues = new DamageValues();
    private final HealingValues healingValues = new HealingValues();
    private int speedOnCrit = 25;
    private float speedOnCritDurationSeconds = 2f;
    private int strikeCritInterval = 4;
    private int damageIncrease;
    private int damageIncreaseHealthThreshold;
    private float orderCooldownReduction;

    public JudgementStrike() {
        super(AbstractAbilityBuilder.create("judgementStrike").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.speedOnCrit = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedOnCrit"), int.class);
        this.speedOnCritDurationSeconds = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedOnCritDurationSeconds"), float.class);
        this.strikeCritInterval = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("strikeCritInterval"), int.class);
        this.damageIncrease = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageIncrease"), int.class);
        this.damageIncreaseHealthThreshold = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageIncreaseHealthThreshold"), int.class);
        this.orderCooldownReduction = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("orderCooldownReduction"), float.class);
    }

    @Override
    protected void playSoundAndEffect(Location location) {
        Utils.playGlobalSound(location, "warrior.revenant.orbsoflife", 2, 1.7f);
        Utils.playGlobalSound(location, "mage.frostbolt.activation", 2, 2);
        randomHitEffect(location, 7, 255, 255, 255);
    }

    @Override
    protected boolean onHit(@Nonnull WarlordsEntity wp, @Nonnull WarlordsEntity nearPlayer) {
        attacksDone++;
        float critChance = damageValues.strikeDamage.getCritChanceValue();
        if (attacksDone == strikeCritInterval) {
            attacksDone = 0;
            critChance = 100;
        }

        float damageMultiplier = convertToMultiplicationDecimal(
                (nearPlayer.getCurrentHealth() / nearPlayer.getMaxBaseHealth()) < damageIncreaseHealthThreshold / 100f
                ? damageIncrease : 0
        );

        // checked before the hit because dying removes the mark
        boolean markedByBlossom = new CooldownFilter<>(nearPlayer, RegularCooldown.class)
                .filterCooldownClass(MirrorBlossom.MirrorBlossomData.class)
                .filterCooldownFrom(wp)
                .findAny()
                .isPresent();

        nearPlayer.addInstance(InstanceBuilder
                .damage()
                .ability(this)
                .source(wp)
                .min(damageValues.strikeDamage.getMinValue() * damageMultiplier)
                .max(damageValues.strikeDamage.getMaxValue() * damageMultiplier)
                .critChance(critChance)
                .critMultiplier(damageValues.strikeDamage.getCritMultiplierValue())
        ).ifPresent(finalEvent -> {
            if (finalEvent.isCrit()) {
                wp.addSpeedModifier(wp, "Judgement Speed", speedOnCrit, Math.round(speedOnCritDurationSeconds * 20));
            }
            if (pveMasterUpgrade2) {
                attacksDone++;
                nearPlayer.addInstance(InstanceBuilder
                        .damage()
                        .ability(this)
                        .source(wp)
                        .min((damageValues.strikeDamage.getMinValue() * damageMultiplier) * master2Value("secondStrikeDamagePercent") / 100)
                        .max((damageValues.strikeDamage.getMaxValue() * damageMultiplier) * master2Value("secondStrikeDamagePercent") / 100)
                        .critChance(damageValues.strikeDamage.getCritChanceValue())
                        .critMultiplier(damageValues.strikeDamage.getCritMultiplierValue())
                );
            }
            if (healingValues.strikeHealing.getValue() != 0 && finalEvent.isDead()) {
                wp.addInstance(InstanceBuilder
                        .healing()
                        .ability(this)
                        .source(wp)
                        .value(healingValues.strikeHealing)
                );
            }
            for (AbstractAbility ability : wp.getAbilitiesImplementing(OrderOfEviscerateLike.class)) {
                if (wp.isInPve()) {
                    continue;
                }
                ability.subtractCurrentCooldown(orderCooldownReduction);
            }
            if (markedByBlossom) {
                for (MirrorBlossom mirrorBlossom : wp.getAbilitiesMatching(MirrorBlossom.class)) {
                    if (!mirrorBlossom.isPveMasterUpgrade2()) {
                        continue;
                    }
                    additionalHit(mirrorBlossom.master2Int("chainTargets"), mirrorBlossom.master2Value("chainRadius"), wp, nearPlayer, enemy -> {
                        enemy.addInstance(InstanceBuilder
                                .damage()
                                .ability(this)
                                .source(wp)
                                .value(damageValues.strikeDamage)
                        );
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
    public HealingValues getHealValues() {
        return healingValues;
    }

    @Override
    public JudgementStrikeStats getAbilityStats() {
        return stats;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(
                damageValues.strikeDamage,
                damageIncrease,
                damageIncreaseHealthThreshold,
                orderCooldownReduction,
                strikeCritInterval,
                speedOnCrit,
                speedOnCritDurationSeconds
        );
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterStat("strikeDamage"),
                masterStat("strikeHealing"),
                masterStat("energyCost"),
                masterValue("maxHealthDamagePercent"),
                masterStat("strikeCritInterval")
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("strikeCritMultiplier"), master2Value("secondStrikeDamagePercent"));
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new JudgementStrikeBranch(abilityTree, this);
    }

    public int getStrikeCritInterval() {
        return strikeCritInterval;
    }

    public void setStrikeCritInterval(int strikeCritInterval) {
        this.strikeCritInterval = strikeCritInterval;
    }

    public int getSpeedOnCrit() {
        return speedOnCrit;
    }

    public void setSpeedOnCrit(int speedOnCrit) {
        this.speedOnCrit = speedOnCrit;
    }

    public float getSpeedOnCritDuration() {
        return speedOnCritDurationSeconds;
    }

    public void setSpeedOnCritDuration(float speedOnCritDurationSeconds) {
        this.speedOnCritDurationSeconds = speedOnCritDurationSeconds;
    }

    public int getDamageIncreaseHealthThreshold() {
        return damageIncreaseHealthThreshold;
    }

    public void setDamageIncreaseHealthThreshold(int damageIncreaseHealthThreshold) {
        this.damageIncreaseHealthThreshold = damageIncreaseHealthThreshold;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable strikeDamage = new Value.RangedValueCritable(326, 441, 20, 185);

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

    public static class HealingValues implements Value.ValueHolder {

        private Value.SetValue strikeHealing = new Value.SetValue(0);

        private List<Value> values = List.of(strikeHealing);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.strikeHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameHealing("strikeHealing"), Value.SetValue.class);
            this.values = List.of(strikeHealing);
        }

        public Value.SetValue getStrikeHealing() {
            return strikeHealing;
        }

    }

    public static class JudgementStrikeStats extends AbstractStrikeStats<JudgementStrike, JudgementStrikeStats> {

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            return statsDisplay;
        }

        @Override
        public JudgementStrikeStats merge(JudgementStrikeStats other, int multiplier) {
            JudgementStrikeStats stats = super.merge(other, multiplier);
            return stats;
        }

        @Override
        public Class<JudgementStrikeStats> getClazz() {
            return JudgementStrikeStats.class;
        }

        @Override
        public JudgementStrikeStats create() {
            return new JudgementStrikeStats();
        }

    }

}
