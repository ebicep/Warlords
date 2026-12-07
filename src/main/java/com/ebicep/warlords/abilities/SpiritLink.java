package com.ebicep.warlords.abilities;

import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.abilities.internal.AbstractChain;
import com.ebicep.warlords.abilities.internal.Damages;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.abilities.internal.icon.RedAbilityIcon;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.player.ingame.MobHologram;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PersistentCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.upgrades.AbilityTree;
import com.ebicep.warlords.pve.upgrades.AbstractUpgradeBranch;
import com.ebicep.warlords.pve.upgrades.shaman.spiritguard.SpiritLinkBranch;
import com.ebicep.warlords.util.bukkit.LocationUtils;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.inventory.ItemStack;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.*;

public class SpiritLink extends AbstractChain<SpiritLink, SpiritLink.SpiritLinkStats> implements RedAbilityIcon, Damages<SpiritLink.DamageValues> {

    public static final ItemStack CHAIN_ITEM = new ItemStack(Material.BRAIN_CORAL);
    private final SpiritLinkStats stats = new SpiritLinkStats();
    private final DamageValues damageValues = new DamageValues();
    private float speedBuff = 40;
    private float speedDuration = 1.5f;
    private float damageReduction = 15;
    private float damageReductionDuration = 4.5f;
    private float damageDecreasePerBounce = 20;
    private int maxStacks = 10;
    private FloatModifiable masterJudgeTicks;
    private FloatModifiable masterJudgeDamage;
    private FloatModifiable masterSlowPercent;
    private FloatModifiable masterSlowTicks;
    private FloatModifiable masterGuardTargets;
    private FloatModifiable masterGuardTicks;
    private FloatModifiable masterGuardDamageReductionPercent;
    private FloatModifiable masterGuardKnockbackReductionPercent;

    public SpiritLink() {
        super(AbstractAbilityBuilder.create("spiritLink").pvp());
    }

    @Override
    public void init(AbstractAbilityBuilder builder) {
        super.init(builder);
        this.speedBuff = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedBuff"), float.class);
        this.speedDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("speedDurationSeconds"), float.class);
        this.damageReduction = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageReductionPercent"), float.class);
        this.damageReductionDuration = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageReductionDurationSeconds"), float.class);
        this.damageDecreasePerBounce = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("damageDecreasePerBounce"), float.class);
        this.maxStacks = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldName("maxStacks"), int.class);
        this.masterJudgeTicks = loadUpgradeValue("master.judgeTicks");
        this.masterJudgeDamage = loadUpgradeValue("master.judgeDamage");
        this.masterSlowPercent = loadUpgradeValue("master.slowPercent");
        this.masterSlowTicks = loadUpgradeValue("master.slowTicks");
        this.masterGuardTargets = loadUpgradeValue("master.guardTargets");
        this.masterGuardTicks = loadUpgradeValue("master.guardTicks");
        this.masterGuardDamageReductionPercent = loadUpgradeValue("master.guardDamageReductionPercent");
        this.masterGuardKnockbackReductionPercent = loadUpgradeValue("master.guardKnockbackReductionPercent");
    }

    @Override
    protected Set<WarlordsEntity> getEntitiesHitAndActivate(WarlordsEntity wp) {
        Set<WarlordsEntity> hitCounter = new HashSet<>();
        for (WarlordsEntity nearPlayer : PlayerFilter.entitiesAround(wp, radius, radius - 2, radius).aliveEnemiesOf(wp).lookingAtFirst(wp).soulBindedFirst(wp)) {
            if (LocationUtils.isLookingAtChain(wp, nearPlayer) && LocationUtils.hasLineOfSight(wp, nearPlayer)) {
                stats.addPlayersHit();
                if (nearPlayer.onHorse()) {
                    stats.numberOfDismounts++;
                }
                chain(wp.getLocation(), nearPlayer.getLocation());
                nearPlayer.addInstance(InstanceBuilder.damage().ability(this).source(wp).value(damageValues.linkDamage));
                hitCounter.add(nearPlayer);

                if (pveMasterUpgrade) {
                    applyCourtOfSpirits(wp, nearPlayer);
                }

                List<Soulbinding.SoulbindingData> soulbindings = wp.getCooldownManager().getNumberOfBoundPlayersLink(nearPlayer);
                for (Soulbinding.SoulbindingData data : soulbindings) {
                    healNearPlayers(wp, nearPlayer, data);
                }

                additionalBounce(wp, hitCounter, nearPlayer, new ArrayList<>(Arrays.asList(wp, nearPlayer)), pveMasterUpgrade2 && !soulbindings.isEmpty() ? -1 : 0);

                if (pveMasterUpgrade && hitCounter.size() >= masterGuardTargets.getRoundedValue()) {
                    applyTribunalGuard(wp);
                }

                if (pveMasterUpgrade2 && nearPlayer instanceof WarlordsNPC warlordsNPC) {
                    warlordsNPC.getMob().setTarget(wp);
                    EffectUtils.displayParticle(Particle.INSTANT_EFFECT, warlordsNPC.getLocation().add(0, 1.2, 0), 5, .25, .25, .25, 0);
                }
                break;
            }
        }
        return hitCounter;
    }

    @Override
    protected void onHit(WarlordsEntity we, int hitCounter) {
        we.playSound(we.getLocation(), "mage.firebreath.activation", 1, 1);
        // speed buff
        we.addSpeedModifier(we, "Spirit Link", speedBuff, (int) (speedDuration * 20));
        SpiritLinkData spiritLinkData = new SpiritLinkData();
        we.getCooldownManager().addCooldown(new RegularCooldown<>(
                name,
                "LINK",
                SpiritLinkData.class,
                spiritLinkData,
                we,
                CooldownTypes.BUFF,
                cooldownManager -> {
                },
                (int) (damageReductionDuration * 20)
        ).addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
            int stacks = (int) new CooldownFilter<>(we, RegularCooldown.class)
                    .filterCooldownClass(SpiritLinkData.class)
                    .stream()
                    .count();
            currentDamageValue.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, name, (float) Math.pow(1 - damageReduction / 100f, stacks));
        }));
    }

    @Override
    protected ItemStack getChainItem() {
        return CHAIN_ITEM;
    }

    @Override
    public List<Object> getDescriptionVariables() {
        return List.of(
                additionalBounces + 1,
                damageValues.linkDamage,
                damageDecreasePerBounce,
                speedBuff,
                speedDuration,
                damageReduction,
                damageReductionDuration,
                radius
        );
    }

    @Override
    public List<Object> getMasterDescriptionVariables() {
        return List.of(
                masterJudgeTicks.getRoundedValue(),
                masterJudgeDamage,
                masterSlowPercent,
                masterSlowTicks.getRoundedValue(),
                masterGuardTargets,
                masterGuardTicks.getRoundedValue(),
                masterGuardDamageReductionPercent,
                masterGuardKnockbackReductionPercent
        );
    }

    @Override
    public List<Object> getMaster2DescriptionVariables() {
        return List.of(master2Stat("damageReductionDuration"), master2Stat("additionalBounces"));
    }

    @Override
    public AbstractUpgradeBranch<?> getUpgradeBranch(AbilityTree abilityTree) {
        return new SpiritLinkBranch(abilityTree, this);
    }

    @Override
    public DamageValues getDamageValues() {
        return damageValues;
    }

    @Override
    public SpiritLinkStats getAbilityStats() {
        return stats;
    }

    public float getDamageReduction() {
        return damageReduction;
    }

    public void setDamageReduction(float damageReduction) {
        this.damageReduction = damageReduction;
    }

    public FloatModifiable getMasterJudgeTicks() {
        return masterJudgeTicks;
    }

    public FloatModifiable getMasterJudgeDamage() {
        return masterJudgeDamage;
    }

    public FloatModifiable getMasterSlowPercent() {
        return masterSlowPercent;
    }

    public FloatModifiable getMasterSlowTicks() {
        return masterSlowTicks;
    }

    public FloatModifiable getMasterGuardTargets() {
        return masterGuardTargets;
    }

    public FloatModifiable getMasterGuardTicks() {
        return masterGuardTicks;
    }

    public FloatModifiable getMasterGuardDamageReductionPercent() {
        return masterGuardDamageReductionPercent;
    }

    public FloatModifiable getMasterGuardKnockbackReductionPercent() {
        return masterGuardKnockbackReductionPercent;
    }

    public static class SpiritLinkData {
    }

    private void additionalBounce(WarlordsEntity wp, Set<WarlordsEntity> hitCounter, WarlordsEntity chainTarget, List<WarlordsEntity> toExclude, int bounceCount) {
        float bounceDamageReduction = Math.max(0, 1 - (bounceCount + 1) * .2f);
        if (bounceCount >= additionalBounces || bounceDamageReduction == 0) {
            return;
        }
        for (WarlordsEntity bounceTarget : PlayerFilter
                .entitiesAround(chainTarget, bounceRange, bounceRange, bounceRange)
                .aliveEnemiesOf(wp)
                .excluding(toExclude)
                .soulBindedFirst(wp)
        ) {
            stats.addPlayersHit();
            if (bounceTarget.onHorse()) {
                stats.numberOfDismounts++;
            }
            chain(chainTarget.getLocation(), bounceTarget.getLocation());
            bounceTarget.addInstance(InstanceBuilder
                    .damage()
                    .ability(this)
                    .source(wp)
                    .min(damageValues.linkDamage.getMinValue() * bounceDamageReduction)
                    .max(damageValues.linkDamage.getMaxValue() * bounceDamageReduction)
                    .crit(damageValues.linkDamage)
            );
            hitCounter.add(bounceTarget);

            if (pveMasterUpgrade) {
                applyCourtOfSpirits(wp, bounceTarget);
            }

            List<Soulbinding.SoulbindingData> soulbindings = wp.getCooldownManager().getNumberOfBoundPlayersLink(bounceTarget);
            for (Soulbinding.SoulbindingData data : soulbindings) {
                healNearPlayers(wp, bounceTarget, data);
            }
            toExclude.add(bounceTarget);
            additionalBounce(wp, hitCounter, bounceTarget, toExclude, bounceCount + (pveMasterUpgrade2 && !soulbindings.isEmpty() ? 0 : 1));
            if (pveMasterUpgrade2 && bounceTarget instanceof WarlordsNPC warlordsNPC) {
                warlordsNPC.getMob().setTarget(wp);
                EffectUtils.displayParticle(Particle.INSTANT_EFFECT, warlordsNPC.getLocation().add(0, 1.2, 0), 5, .25, .25, .25, 0);
            }
            break;
        }
    }

    private void healNearPlayers(WarlordsEntity warlordsPlayer, WarlordsEntity hitPlayer, Soulbinding.SoulbindingData data) {
        Soulbinding soulbinding = data.getSoulbinding();
        float radius = soulbinding.getRadius();
        int limit = soulbinding.getMaxAlliesHit();
        Soulbinding.HealingValues healValues = soulbinding.getHealValues();
        warlordsPlayer.addInstance(InstanceBuilder.healing().ability(soulbinding).source(warlordsPlayer).value(healValues.getSelfHealing()));
        for (WarlordsEntity nearPlayer : PlayerFilter
                .entitiesAround(warlordsPlayer, radius, radius, radius)
                .aliveTeammatesOfExcludingSelf(warlordsPlayer)
                .closestWarlordPlayersFirst(warlordsPlayer.getLocation())
                .limit(limit)) {
            soulbinding.addLinkTeammatesHealed();
            nearPlayer.addInstance(InstanceBuilder.healing().ability(soulbinding).source(warlordsPlayer).value(healValues.getAllyHealing()));
        }
        new CooldownFilter<>(warlordsPlayer, PersistentCooldown.class).filterCooldownClassAndMapToObjectsOfClass(Soulbinding.SoulbindingData.class)
                                                                      .filter(binding -> binding.hasBoundPlayerSoul(hitPlayer))
                                                                      .forEach(binding -> {
                                                                          if (binding.getSoulbinding().isPveMasterUpgrade()) {
                                                                              warlordsPlayer.addEnergy(warlordsPlayer, "Soulbinding Weapon", binding.getSoulbinding().getMasterEnergyPerBoundHit().getCalculatedValue());
                                                                          }
                                                                      });
    }

    public float getSpeedDuration() {
        return speedDuration;
    }

    public void setSpeedDuration(float speedDuration) {
        this.speedDuration = speedDuration;
    }

    public float getDamageReductionDuration() {
        return damageReductionDuration;
    }

    public void setDamageReductionDuration(float damageReductionDuration) {
        this.damageReductionDuration = damageReductionDuration;
    }

    public static class DamageValues implements Value.ValueHolder {

        private Value.RangedValueCritable linkDamage = new Value.RangedValueCritable(276, 372, 20, 175);

        private List<Value> values = List.of(linkDamage);

        @Override
        public List<Value> getValues() {
            return values;
        }

        @Override
        public void init(AbstractAbilityBuilder builder) {
            this.linkDamage = ConfigManager.getAbilityConfigValue(builder.getNamespaces(), builder.getAppendedFieldNameDamage("linkDamage"), Value.RangedValueCritable.class);
            this.values = List.of(linkDamage);
        }

        public Value.RangedValueCritable getLinkDamage() {
            return linkDamage;
        }

    }

    public static class SpiritLinkStats extends AbstractChainStats<SpiritLink, SpiritLinkStats> {

        @Field("number_of_dismounts")
        private int numberOfDismounts = 0;

        @Override
        public List<AbilityStatDisplay> getStatsDisplay() {
            List<AbilityStatDisplay> statsDisplay = new ArrayList<>(super.getStatsDisplay());
            statsDisplay.add(new AbilityStatDisplay("Dismounts", numberOfDismounts));
            return statsDisplay;
        }

        @Override
        public SpiritLinkStats merge(SpiritLinkStats other, int multiplier) {
            SpiritLinkStats stats = super.merge(other, multiplier);
            stats.numberOfDismounts = this.numberOfDismounts + other.numberOfDismounts * multiplier;
            return stats;
        }

        @Override
        public Class<SpiritLinkStats> getClazz() {
            return SpiritLinkStats.class;
        }

        @Override
        public SpiritLinkStats create() {
            return new SpiritLinkStats();
        }

    }

    private void applyCourtOfSpirits(WarlordsEntity judge, WarlordsEntity target) {
        Optional<RegularCooldown> existingJudgement = getCourtOfSpiritsCooldown(judge, target);

        if (existingJudgement.isPresent()) {
            RegularCooldown cooldown = existingJudgement.get();
            cooldown.setTicksLeft(masterJudgeTicks.getRoundedValue());

            Object cooldownObject = cooldown.getCooldownObject();
            if (cooldownObject instanceof CourtOfSpiritsData courtOfSpiritsData) {
                courtOfSpiritsData.reset();
            }

            return;
        }

        CourtOfSpiritsData data = new CourtOfSpiritsData(judge, target);

        RegularCooldown<CourtOfSpiritsData> cooldown = new RegularCooldown<>(
                "Court of Spirits",
                "JUDGE",
                CourtOfSpiritsData.class,
                data,
                judge,
                CooldownTypes.LOW_LEVEL_DEBUFF,
                cooldownManager -> data.resolve(),
                cooldownManager -> data.removeHologramLine(),
                masterJudgeTicks.getRoundedValue()
        );

        cooldown.addModifier(Modifier.ON_OUTGOING_DAMAGE, (event, currentDamageValue, isCrit) -> {
            data.recordDamage(event.getWarlordsEntity());
        });

        target.getCooldownManager().addCooldown(cooldown);

        EffectUtils.displayParticle(
                Particle.WITCH,
                target.getLocation().clone().add(0, 1.2, 0),
                8,
                .25,
                .25,
                .25,
                .05f
        );
    }

    private Optional<RegularCooldown> getCourtOfSpiritsCooldown(WarlordsEntity judge, WarlordsEntity target) {
        return new CooldownFilter<>(target, RegularCooldown.class)
                .filterCooldownClass(CourtOfSpiritsData.class)
                .filterCooldownFrom(judge)
                .filterName("Court of Spirits")
                .filter(RegularCooldown::hasTicksLeft)
                .findFirst();
    }

    private void applyTribunalGuard(WarlordsEntity wp) {
        Optional<RegularCooldown> existingGuard = new CooldownFilter<>(wp, RegularCooldown.class)
                .filterCooldownClass(TribunalGuardData.class)
                .filterCooldownFrom(wp)
                .filterName("Tribunal Guard")
                .filter(RegularCooldown::hasTicksLeft)
                .findFirst();

        if (existingGuard.isPresent()) {
            existingGuard.get().setTicksLeft(masterGuardTicks.getRoundedValue());
            return;
        }

        RegularCooldown<TribunalGuardData> tribunalGuard = new RegularCooldown<>(
                "Tribunal Guard",
                "TRIB",
                TribunalGuardData.class,
                new TribunalGuardData(),
                wp,
                CooldownTypes.BUFF,
                cooldownManager -> {
                },
                masterGuardTicks.getRoundedValue()
        );

        tribunalGuard.addModifier(Modifier.MODIFY_INCOMING_DAMAGE_AFTER_INTERVENE, (event, currentDamageValue) -> {
            currentDamageValue.addModifier(
                    FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                    "Tribunal Guard",
                    1 - masterGuardDamageReductionPercent.getCalculatedValue() / 100
            );
        });

        wp.getCooldownManager().addCooldown(tribunalGuard);
        wp.addKnockbackModifier(wp, "Tribunal Guard", -masterGuardKnockbackReductionPercent.getCalculatedValue(), tribunalGuard);

        EffectUtils.displayParticle(
                Particle.SOUL_FIRE_FLAME,
                wp.getLocation().clone().add(0, 1.2, 0),
                24,
                .45,
                .45,
                .45,
                .05f
        );
    }

    private void applyCourtBound(WarlordsEntity judge, WarlordsEntity target) {
        List<Soulbinding.SoulbindingData> activeBindings = new CooldownFilter<>(judge, PersistentCooldown.class)
                .filterCooldownClassAndMapToObjectsOfClass(Soulbinding.SoulbindingData.class)
                .toList();

        if (!activeBindings.isEmpty()) {
            activeBindings.getFirst().bindPlayer(judge, target);
            return;
        }

        List<Soulbinding> soulbindings = judge.getAbilitiesMatching(Soulbinding.class);

        Soulbinding soulbinding;
        if (soulbindings.isEmpty()) {
            soulbinding = new Soulbinding();
            soulbinding.init(soulbinding.getBuilder());
        } else {
            soulbinding = soulbindings.getFirst();
        }

        soulbinding.activeSoulbinding(judge).bindPlayer(judge, target);
    }

    private boolean isValidCourtTarget(WarlordsEntity judge, WarlordsEntity target) {
        if (target == null || target.isDead() || !target.isActive()) {
            return false;
        }
        if (judge == null || judge.isDead() || !judge.isActive()) {
            return false;
        }
        if (target.getWorld() != judge.getWorld()) {
            return false;
        }
        return judge.isEnemyAlive(target);
    }

    private class CourtOfSpiritsData {

        private final WarlordsEntity judge;
        private final WarlordsEntity target;
        private final WarlordsNPC targetMob;
        private MobHologram.CustomHologramLine hologramLine;

        private boolean damagedJudge;
        private boolean damagedAlly;

        private CourtOfSpiritsData(WarlordsEntity judge, WarlordsEntity target) {
            this.judge = judge;
            this.target = target;
            this.targetMob = target instanceof WarlordsNPC warlordsNPC ? warlordsNPC : null;
            addHologramLine();
        }

        private void recordDamage(WarlordsEntity receiver) {
            if (receiver == null || receiver.isDead()) {
                return;
            }

            if (receiver == judge) {
                damagedJudge = true;
                updateHologram();
                return;
            }

            if (judge.isTeammateAlive(receiver)) {
                damagedAlly = true;
                updateHologram();
            }
        }

        private void reset() {
            damagedJudge = false;
            damagedAlly = false;
            updateHologram();
        }

        private void resolve() {
            removeHologramLine();

            if (!isValidCourtTarget(judge, target)) {
                return;
            }

            if (damagedAlly) {
                applyCourtBound(judge, target);
                EffectUtils.displayParticle(
                        Particle.ENCHANT,
                        target.getLocation().clone().add(0, 1.2, 0),
                        16,
                        .35,
                        .35,
                        .35,
                        .05f
                );
            }

            if (damagedJudge) {
                target.addInstance(InstanceBuilder
                        .damage()
                        .cause("Court of Spirits")
                        .source(judge)
                        .value(masterJudgeDamage.getCalculatedValue())
                );
                EffectUtils.displayParticle(
                        Particle.SOUL_FIRE_FLAME,
                        target.getLocation().clone().add(0, 1.2, 0),
                        16,
                        .35,
                        .35,
                        .35,
                        .05f
                );
            }

            if (!damagedJudge && !damagedAlly) {
                target.addSpeedModifier(judge, "Court of Spirits", masterSlowPercent.getCalculatedValue(), masterSlowTicks.getRoundedValue());
                EffectUtils.displayParticle(
                        Particle.SMOKE,
                        target.getLocation().clone().add(0, 1.2, 0),
                        12,
                        .35,
                        .35,
                        .35,
                        .02f
                );
            }
        }

        private void addHologramLine() {
            if (targetMob == null) {
                return;
            }

            hologramLine = new MobHologram.CustomHologramLine(this::getHologramText);
            targetMob.getMobHologram().getCustomHologramLines().add(hologramLine);
            targetMob.getMobHologram().update();
        }

        private void updateHologram() {
            if (targetMob != null) {
                targetMob.getMobHologram().update();
            }
        }

        private void removeHologramLine() {
            if (hologramLine == null) {
                return;
            }

            hologramLine.setDelete(true);

            if (targetMob != null) {
                targetMob.getMobHologram().update();
            }

            hologramLine = null;
        }

        private Component getHologramText() {
            if (damagedJudge && damagedAlly) {
                return Component.text("⚖ JUDGED: CONDEMNED ⚖", NamedTextColor.LIGHT_PURPLE);
            }

            if (damagedAlly) {
                return Component.text("⚖ JUDGED: HARMED ALLY ⚖", NamedTextColor.RED);
            }

            if (damagedJudge) {
                return Component.text("⚖ JUDGED: STRUCK YOU ⚖", NamedTextColor.GOLD);
            }

            return Component.text("⚖ JUDGED ⚖", NamedTextColor.AQUA);
        }

    }

    private static class TribunalGuardData {
    }
}
