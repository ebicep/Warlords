package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractStrike;
import com.ebicep.warlords.abilities.internal.Damages;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.player.general.SpecType;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.warrior.revenant.CripplingStrikeBranch;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.*;

public class CripplingStrike extends AbstractStrike<CripplingStrike, CripplingStrike.CripplingStrikeStats> implements Damages<CripplingStrike.DamageValues> {

    public static void cripple(WarlordsEntity from, WarlordsEntity target, String name, int tickDuration) {
        cripple(from, target, null, name, 0, tickDuration, .9f);
    }

    public static void cripple(
            WarlordsEntity from,
            WarlordsEntity target,
            CripplingStrike cripplingStrike,
            String name,
            int consecutiveStrikeCounter,
            int tickDuration,
            float crippleAmount
    ) {
        CripplingStrikeData cripplingStrikeData = new CripplingStrikeData(consecutiveStrikeCounter);
        target.getCooldownManager().addCooldown(new RegularCooldown<>(
                name,
                "CRIP",
                CripplingStrikeData.class,
                cripplingStrikeData,
                from,
                CooldownTypes.LOW_LEVEL_DEBUFF,
                cooldownManager -> {
                },
                cooldownManager -> {
                    if (new CooldownFilter<>(cooldownManager, RegularCooldown.class).filterNameActionBar("CRIP").stream().count() == 1) {
                        target.sendMessage(Component.text("You are no longer ", NamedTextColor.GRAY)
                                                    .append(Component.text("crippled", NamedTextColor.RED))
                                                    .append(Component.text(".", NamedTextColor.GRAY)));
                    }
                },
                tickDuration
        ) {
            @Override
            public PlayerNameData addSuffixFromOther() {
                return new PlayerNameData(Component.text("CRIP", NamedTextColor.RED), we -> we == from || (we.isTeammate(target) && we.getSpecClass().specType == SpecType.HEALER));
            }
        }.addModifier(Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
            currentDamageValue.addModifier(
                    FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name,
                    crippleAmount,
                    contribution -> {
                        if (cripplingStrike != null) {
                            cripplingStrike.stats.damageReduced += Math.abs(contribution);
                        }
                    }
            );
                }
        ));
        if (cripplingStrike != null) {
            cripplingStrike.stats.crippleStacks.merge(0, 1, Integer::sum);
        }
    }

    private final CripplingStrikeStats stats = new CripplingStrikeStats();
    private final DamageValues damageValues = new DamageValues();
    private float crippleDurationSeconds = 3f;
    private int cripple = 10;
    private int cripplePerStrike = 5;
    private FloatModifiable masterAdditionalTargets;
    private FloatModifiable master2AdditionalTargets;
    private FloatModifiable master2CooldownReductionSeconds;

    public CripplingStrike() {
        super(AbstractAbilityBuilder.create("cripplingStrike").pvp());
    }

    public CripplingStrike(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.crippleDurationSeconds = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("crippleDurationSeconds"), float.class);
        this.cripple = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("cripple"), int.class);
        this.cripplePerStrike = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("cripplePerStrike"), int.class);
        this.masterAdditionalTargets = loadUpgradeValue("master.additionalTargets");
        this.master2AdditionalTargets = loadUpgradeValue("master2.additionalTargets");
        this.master2CooldownReductionSeconds = loadUpgradeValue("master2.cooldownReductionSeconds");
    }

    @Override
    protected void playSoundAndEffect(Location location) {
        Utils.playGlobalSound(location, "warrior.mortalstrike.impact", 2, 1);
        randomHitEffect(location, 7, 255, 0, 0);
    }

    @Override
    protected boolean onHit(@Nonnull WarlordsEntity wp, @Nonnull WarlordsEntity nearPlayer) {
        nearPlayer.addInstance(InstanceBuilder
                .damage()
                .ability(this)
                .source(wp)
                .value(damageValues.strikeDamage)
        ).ifPresent(finalEvent -> onFinalEvent(wp, nearPlayer, finalEvent)
        );
        if (pveMasterUpgrade || pveMasterUpgrade2) {
            additionalHit((pveMasterUpgrade ? masterAdditionalTargets : master2AdditionalTargets).getRoundedValue(), wp, nearPlayer, warlordsEntity -> {
                        warlordsEntity.addInstance(InstanceBuilder
                                .damage()
                                .ability(this)
                                .source(wp)
                                .value(damageValues.strikeDamage)
                        ).ifPresent(event -> onFinalEvent(wp, event.getWarlordsEntity(), event));
                    }
            );
        }
        return true;
    }

    private void onFinalEvent(@Nonnull WarlordsEntity wp, @Nonnull WarlordsEntity nearPlayer, WarlordsDamageHealingFinalEvent finalEvent) {
        if (finalEvent.isDead()) {
            if (pveMasterUpgrade2) {
                wp.getAbilitiesMatching(OrbsOfLife.class).forEach(ability -> ability.subtractCurrentCooldown(master2CooldownReductionSeconds.getCalculatedValue()));
                playCooldownReductionEffect(finalEvent.getWarlordsEntity());
            }
            return;
        }
        Optional<CripplingStrikeData> optionalCripplingStrike = new CooldownFilter<>(nearPlayer, RegularCooldown.class).filterCooldownClassAndMapToObjectsOfClass(
                CripplingStrikeData.class).findAny();
        if (optionalCripplingStrike.isPresent()) {
            CripplingStrikeData data = optionalCripplingStrike.get();
            nearPlayer.getCooldownManager().removeCooldown(CripplingStrikeData.class, true);
            int newCrippleCounter = Math.min(data.consecutiveStrikeCounter + 1, 2);
            cripple(wp,
                    nearPlayer,
                    null,
                    name,
                    newCrippleCounter,
                    Math.round(crippleDurationSeconds * 20),
                    convertToDivisionDecimal(cripple) - newCrippleCounter * convertToPercent(cripplePerStrike)
            );
        } else {
            nearPlayer.sendMessage(Component.text("You are ", NamedTextColor.GRAY)
                                            .append(Component.text("crippled", NamedTextColor.RED))
                                            .append(Component.text(".", NamedTextColor.GRAY)));
            cripple(wp, nearPlayer, name, Math.round(crippleDurationSeconds * 20), convertToDivisionDecimal(cripple));
        }
    }

    public static void cripple(WarlordsEntity from, WarlordsEntity target, String name, int tickDuration, float crippleAmount) {
        cripple(from, target, null, name, 0, tickDuration, crippleAmount);
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public CripplingStrikeStats getAbilityStats() {
        return stats;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(
                damageValues.strikeDamage,
                crippleDurationSeconds,
                cripple,
                cripplePerStrike,
                cripple + (cripplePerStrike * 2)
        );
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(masterStat("energy"), masterAdditionalTargets, masterStat("cripple"));
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("energy"), master2AdditionalTargets, master2CooldownReductionSeconds);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new CripplingStrikeBranch(abilityTree, this);
    }

    public int getCripple() {
        return cripple;
    }

    public void setCripple(int cripple) {
        this.cripple = cripple;
    }

    public int getCripplePerStrike() {
        return cripplePerStrike;
    }

    public void setCripplePerStrike(int cripplePerStrike) {
        this.cripplePerStrike = cripplePerStrike;
    }

    public FloatModifiable getMasterAdditionalTargets() {
        return masterAdditionalTargets;
    }

    public FloatModifiable getMaster2AdditionalTargets() {
        return master2AdditionalTargets;
    }

    public FloatModifiable getMaster2CooldownReductionSeconds() {
        return master2CooldownReductionSeconds;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable strikeDamage = new Value.RangedValueCritable(362, 498, 20, 175);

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

    public record CripplingStrikeData(int consecutiveStrikeCounter) {
    }

    public static class CripplingStrikeStats extends AbstractStrikeStats<CripplingStrike, CripplingStrikeStats> {

        @Field("damage_reduced")
        private float damageReduced = 0;

        @Field("cripple_stacks")
        private Map<Integer, Integer> crippleStacks = new HashMap<>();

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Damage Reduced", damageReduced));
            crippleStacks.forEach((key, value) -> statsDisplay.add(new AbilityStatDisplay("Cripple Stacks (" + key + ")", value)));
            return statsDisplay;
        }

        @Override
        public CripplingStrikeStats merge(CripplingStrikeStats other, int multiplier) {
            CripplingStrikeStats stats = super.merge(other, multiplier);
            stats.damageReduced = this.damageReduced + other.damageReduced * multiplier;
            this.crippleStacks.forEach((key, value) -> stats.crippleStacks.merge(key, value * multiplier, Integer::sum));
            other.crippleStacks.forEach((key, value) -> stats.crippleStacks.merge(key, value * multiplier, Integer::sum));
            return stats;
        }

        @Override
        public Class<CripplingStrikeStats> getClazz() {
            return CripplingStrikeStats.class;
        }

        @Override
        public CripplingStrikeStats create() {
            return new CripplingStrikeStats();
        }

    }

}
