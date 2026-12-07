package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.*;
import com.ebicep.warlords.abilities.internal.icon.BlueAbilityIcon;
import com.ebicep.warlords.achievements.types.ChallengeAchievements;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.circle.CircleEffect;
import com.ebicep.warlords.effects.circle.CircumferenceEffect;
import com.ebicep.warlords.events.player.ingame.WarlordsAbilityTargetEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.rogue.vindicator.PrismGuardBranch;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import java.util.*;

import static com.ebicep.warlords.effects.EffectUtils.playSphereAnimation;

public class PrismGuard extends AbstractAbility implements BlueAbilityIcon, Duration, Heals<PrismGuard.HealingValues>, AbilityStats<PrismGuard, PrismGuard.PrismGuardStats> {

    private final PrismGuardStats stats = new PrismGuardStats();
    private final HealingValues healingValues = new HealingValues();
    private int damageReductionActive = 3;
    private int damageReduction = 3;
    private int bubbleRadius = 4;
    private int tickDuration = 100;
    private int projectileDamageReduction = 40;
    private int maxHealing = 1200;
    private int maxDamageReduction = 21;
    private FloatModifiable masterDamageReductionPercent;
    private FloatModifiable masterAggroRadius;
    private FloatModifiable master2MeleeDamageReductionPercent;
    private FloatModifiable master2SilencedDamageTakenPercent;
    private FloatModifiable master2KnockbackReductionPercent;

    public PrismGuard() {
        super(AbstractAbilityBuilder.create("prismGuard").pvp());
    }

    public PrismGuard(AbstractAbilityBuilder builder) {
        super(builder);
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.damageReductionActive = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageReductionActive"), int.class);
        this.damageReduction = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageReduction"), int.class);
        this.bubbleRadius = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("bubbleRadius"), int.class);
        this.tickDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("tickDuration"), int.class);
        this.projectileDamageReduction = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("projectileDamageReduction"), int.class);
        this.maxHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("maxHealing"), int.class);
        this.maxDamageReduction = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("maxDamageReduction"), int.class);
        this.masterDamageReductionPercent = loadUpgradeValue("master.damageReductionPercent");
        this.masterAggroRadius = loadUpgradeValue("master.aggroRadius");
        this.master2MeleeDamageReductionPercent = loadUpgradeValue("master2.meleeDamageReductionPercent");
        this.master2SilencedDamageTakenPercent = loadUpgradeValue("master2.silencedDamageTakenPercent");
        this.master2KnockbackReductionPercent = loadUpgradeValue("master2.knockbackReductionPercent");
    }

    @Override
    protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
        Utils.playGlobalSound(wp.getLocation(), "mage.timewarp.teleport", 2, 2);
        Utils.playGlobalSound(wp.getLocation(), "warrior.intervene.impact", 2, 0.1f);
        // First Particle Sphere
        playSphereAnimation(wp.getLocation(), bubbleRadius + 2.5, 68, 176, 236);
        // Second Particle Sphere
        new GameRunnable(wp.getGame()) {
            @Override
            public void run() {
//                playSphereAnimation(wp.getLocation(), bubbleRadius + 1, 65, 185, 205);
                Utils.playGlobalSound(wp.getLocation(), "warrior.intervene.impact", 2, 0.2f);
            }
        }.runTaskLater(3);
        Set<WarlordsEntity> isInsideBubble = new HashSet<>();
        Set<WarlordsEntity> playersHit = new HashSet<>();
        PrismGuardData data = new PrismGuardData(this);
        wp.getCooldownManager().removeCooldown(PrismGuardData.class, false);
        RegularCooldown<PrismGuardData> prismGuardCooldown = new RegularCooldown<>(
                "Prism Guard",
                "GUARD",
                PrismGuardData.class,
                data,
                wp,
                CooldownTypes.ABILITY,
                cooldownManager -> {
                    if (data.totalDamageReduced >= 8000) {
                        ChallengeAchievements.checkForAchievement(wp, ChallengeAchievements.VENERED_REFRACTION);
                    }
                    if (wp.isDead()) {
                        return;
                    }
                    Utils.playGlobalSound(wp.getLocation(), "paladin.holyradiance.activation", 2, 1.4f);
                    Utils.playGlobalSound(wp.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2, 1.5f);
                    new CircleEffect(wp.getGame(),
                            wp.getTeam(),
                            wp.getLocation(),
                            bubbleRadius,
                            new CircumferenceEffect(Particle.EFFECT).particlesPerCircumference(1.5)
                    ).playEffects();
                    float baseHealing = healingValues.bubbleBaseHealing.getValue();
                    float additionalHealing = data.hitsTaken * healingValues.bubbleMissingHealthHealing.getMultiplicativePercent();
                    for (WarlordsEntity entity : PlayerFilter.entitiesAround(wp, bubbleRadius + 1, bubbleRadius + 1, bubbleRadius + 1).aliveTeammatesOf(wp)) {
                        float missingHealth = entity.getMaxHealth() - entity.getCurrentHealth();
                        entity.addInstance(InstanceBuilder.healing().ability(this).source(wp).value(Math.min(maxHealing, baseHealing + missingHealth * additionalHealing)));
                        if (data.hitsTaken == 0) {
                            continue;
                        }
                        if (wp == entity) {
                            String s = wp == entity ? "Your" : wp.getName() + "'s";
                            int damageReduction = Math.min(maxDamageReduction, data.hitsTaken * PrismGuard.this.damageReduction);
                            entity.sendMessage(WarlordsEntity.GIVE_ARROW_GREEN
                                    .append(Component.text(" " + s + " Prism Guard granted you ", NamedTextColor.GRAY))
                                    .append(Component.text(damageReduction + "%", NamedTextColor.YELLOW))
                                    .append(Component.text(" damage reduction for ", NamedTextColor.GRAY))
                                    .append(Component.text(format(tickDuration / 20f), NamedTextColor.GOLD))
                                    .append(Component.text(" seconds!", NamedTextColor.GRAY)));
                            entity.getCooldownManager().addCooldown(new RegularCooldown<>(
                                    "Prism Guard Resistance",
                                    "GUARD RES",
                                    PrismGuardData.class,
                                    data,
                                    wp,
                                    CooldownTypes.ABILITY,
                                    cm -> {
                                    },
                                    tickDuration
                            ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                                currentDamageValue.addModifier(
                                        FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name,
                                        convertToDivisionDecimal(damageReduction),
                                        contribution -> data.totalDamageReduced += Math.abs(contribution)
                                );
                                    }
                            ));
                        }
                    }
                },
                tickDuration,
                Collections.singletonList((cooldown, ticksLeft, ticksElapsed) -> {
                    if (ticksElapsed < 5) {
                        return;
                    }
                    if (ticksElapsed % 10 == 0) {
                        playSphereAnimation(wp.getLocation(), bubbleRadius, 120, 120, 220);
                        Utils.playGlobalSound(wp.getLocation(), Sound.ENTITY_CREEPER_DEATH, 2, 2);
                    }
                    if (ticksElapsed % 3 == 0) {
                        isInsideBubble.clear();
                        for (WarlordsEntity nearby : PlayerFilter.entitiesAroundInGame(wp, bubbleRadius, bubbleRadius, bubbleRadius)) {
                            if (nearby.isEnemy(wp)) {
                                if (!nearby.isDead()) {
                                    isInsideBubble.add(nearby);
                                }
                                if (pveMasterUpgrade2 && nearby.getCooldownManager().hasCooldown(SoulShackle.class)) {
                                    Optional<RegularCooldown> existing = new CooldownFilter<>(nearby, RegularCooldown.class)
                                            .filterName("Bubble Silence Debuff")
                                            .findFirst();
                                    if (existing.isPresent()) {
                                        existing.get().setTicksLeft(6);
                                    } else {
                                        nearby.getCooldownManager().addCooldown(new RegularCooldown<>(
                                                "Bubble Silence Debuff",
                                                "BUBBLE DEBUFF",
                                                PrismGuard.class,
                                                null,
                                                wp,
                                                CooldownTypes.LOW_LEVEL_DEBUFF,
                                                cooldownManager -> {},
                                                6
                                        ).addModifier(Modifier.INCOMING_DAMAGE_BEFORE_INTERVENE, (event, currentDamageValue) -> {
                                            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, 1 + master2SilencedDamageTakenPercent.getCalculatedValue() / 100);
                                                }
                                        ));
                                    }
                                }
                            } else if (nearby != wp && nearby.isTeammate(wp) && !nearby.isDead()) {
                                if (!playersHit.contains(nearby)) {
                                    Bukkit.getPluginManager().callEvent(new WarlordsAbilityTargetEvent.WarlordsBlueAbilityTargetEvent(wp, name, Set.of(nearby)));
                                }
                                playersHit.add(nearby);
                                Optional<RegularCooldown> existing = new CooldownFilter<>(nearby, RegularCooldown.class)
                                        .filterCooldownObject(data)
                                        .findFirst();
                                if (existing.isPresent()) {
                                    existing.get().setTicksLeft(4);
                                } else {
                                    nearby.getCooldownManager().addCooldown(new RegularCooldown<>(
                                            "Prism Guard Bubble",
                                            "GUARD",
                                            PrismGuardData.class,
                                            data,
                                            wp,
                                            CooldownTypes.ABILITY,
                                            cooldownManager -> {
                                            },
                                            4
                                    ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                                                if (Utils.isProjectile(event.getCause())) {
                                                    if (!isInsideBubble.contains(event.getSource())) {
                                                        stats.timesProjectilesReduced++;
                                                        currentDamageValue.addModifier(
                                                                FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name,
                                                                (100 - projectileDamageReduction) / 100f,
                                                                contribution -> data.totalDamageReduced += Math.abs(contribution)
                                                        );
                                                    }
                                                }
                                            }
                                    ));
                                }
                            }
                        }
                    }
                    if (ticksElapsed % 10 == 0) {
                        if (pveMasterUpgrade) {
                            for (WarlordsEntity we : PlayerFilter.entitiesAroundInGame(wp, masterAggroRadius.getCalculatedValue()).aliveEnemiesOf(wp).closestFirst(wp)) {
                                if (we instanceof WarlordsNPC) {
                                    ((WarlordsNPC) we).getMob().setTarget(wp);
                                }
                            }
                        }
                    }
                })
        ) {

            @Override
            protected Listener getListener() {
                if (!pveMasterUpgrade2) {
                    return super.getListener();
                }
                return new Listener() {

                    @EventHandler
                    public void onDamageHeal(WarlordsDamageHealingEvent event) {
                        WarlordsEntity attacker = event.getSource();
                        if (attacker.isTeammate(wp)) {
                            return;
                        }
                        if (attacker.getLocation().distanceSquared(wp.getLocation()) > bubbleRadius * bubbleRadius) {
                            return;
                        }
                        if (event.getCause().isEmpty()) {
                            event.applyToMinMax(floatModifiable ->
                                    floatModifiable.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, 1 - master2MeleeDamageReductionPercent.getCalculatedValue() / 100)
                            );
                        }
                    }
                };
            }
        };
        prismGuardCooldown.addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
                    int totalReduction = damageReductionActive;
                    data.hitsTaken++;
                    if (Utils.isProjectile(event.getCause())) {
                        if (!isInsideBubble.contains(event.getSource())) {
                            stats.timesProjectilesReduced++;
                            totalReduction += projectileDamageReduction;
                        }
                    }
                    if (pveMasterUpgrade) {
                        totalReduction += masterDamageReductionPercent.getCalculatedValue();
                    }
            currentDamageValue.addModifier(
                    FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name,
                    (100 - totalReduction) / 100f,
                    contribution -> data.totalDamageReduced += Math.abs(contribution)
            );
                }
        );
        if (pveMasterUpgrade2) {
            wp.addKnockbackModifier(wp, name, -master2KnockbackReductionPercent.getCalculatedValue(), prismGuardCooldown);
        }
        wp.getCooldownManager().addCooldown(prismGuardCooldown);
        return true;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(
                damageReductionActive,
                projectileDamageReduction,
                tickDuration,
                healingValues.bubbleBaseHealing,
                healingValues.bubbleMissingHealthHealing.getValue(),
                damageReduction,
                tickDuration,
                maxHealing,
                maxDamageReduction
        );
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterStat("passiveDamageReduction"),
                masterStat("bubbleRadius"),
                masterDamageReductionPercent,
                masterAggroRadius
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("bubbleRadius"), master2MeleeDamageReductionPercent, master2SilencedDamageTakenPercent);
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new PrismGuardBranch(abilityTree, this);
    }

    @Override
    public int getTickDuration() {
        return tickDuration;
    }

    @Override
    public void setTickDuration(int tickDuration) {
        this.tickDuration = tickDuration;
    }

    @Override
    public HealingValues getHealValues() {
        return healingValues;
    }

    @Override
    public PrismGuardStats getAbilityStats() {
        return stats;
    }

    public int getProjectileDamageReduction() {
        return projectileDamageReduction;
    }

    public void setProjectileDamageReduction(int projectileDamageReduction) {
        this.projectileDamageReduction = projectileDamageReduction;
    }

    public int getBubbleRadius() {
        return bubbleRadius;
    }

    public void setBubbleRadius(int bubbleRadius) {
        this.bubbleRadius = bubbleRadius;
    }

    public int getMaxHealing() {
        return maxHealing;
    }

    public void setMaxHealing(int maxHealing) {
        this.maxHealing = maxHealing;
    }

    public FloatModifiable getMasterDamageReductionPercent() {
        return masterDamageReductionPercent;
    }

    public FloatModifiable getMasterAggroRadius() {
        return masterAggroRadius;
    }

    public FloatModifiable getMaster2MeleeDamageReductionPercent() {
        return master2MeleeDamageReductionPercent;
    }

    public FloatModifiable getMaster2SilencedDamageTakenPercent() {
        return master2SilencedDamageTakenPercent;
    }

    public FloatModifiable getMaster2KnockbackReductionPercent() {
        return master2KnockbackReductionPercent;
    }

    public static class HealingValues implements Value.ValueHolder {

        private Value.SetValue bubbleBaseHealing = new Value.SetValue(200);

        private Value.SetValue bubbleMissingHealthHealing = new Value.SetValue(1.5f);

        private List<Value> values = List.of(bubbleMissingHealthHealing, bubbleMissingHealthHealing);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.bubbleBaseHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameHealing("bubbleBaseHealing"), Value.SetValue.class);
            this.bubbleMissingHealthHealing = ConfigManager.getAbilityConfigValue(builder.getNamespaces(),
                    builder.getAppendedFieldNameHealing("bubbleMissingHealthHealing"),
                    Value.SetValue.class
            );
            this.values = List.of(bubbleMissingHealthHealing, bubbleMissingHealthHealing);
        }

        public Value.SetValue getBubbleBaseHealing() {
            return bubbleBaseHealing;
        }

        public Value.SetValue getBubbleMissingHealthHealing() {
            return bubbleMissingHealthHealing;
        }

    }

    public static class PrismGuardData {

        private PrismGuard prismGuard;
        private int hitsTaken = 0;
        private float totalDamageReduced = 0;

        public PrismGuardData(PrismGuard prismGuard) {
            this.prismGuard = prismGuard;
        }

        public PrismGuard getPrismGuard() {
            return prismGuard;
        }

    }

    public static class PrismGuardStats extends AbstractAbilityStats<PrismGuard, PrismGuardStats> {

        @Field("times_projectiles_reduced")
        private int timesProjectilesReduced = 0;

        @Override
        public Class<PrismGuardStats> getClazz() {
            return PrismGuardStats.class;
        }

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Times Projectiles Damage Reduced", timesProjectilesReduced));
            return statsDisplay;
        }

        @Override
        public PrismGuardStats merge(PrismGuardStats other, int multiplier) {
            PrismGuardStats stats = super.merge(other, multiplier);
            stats.timesProjectilesReduced = this.timesProjectilesReduced + other.timesProjectilesReduced * multiplier;
            return stats;
        }

        @Override
        public PrismGuardStats create() {
            return new PrismGuardStats();
        }

    }

}
