package com.ebicep.warlords.pve.newitems.setbonus.sets;

import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.newitems.setbonus.BaseSet;
import com.ebicep.warlords.pve.newitems.setbonus.SetBonus;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import java.util.List;

public class Summoner extends BaseSet {

    private static int configuredMinionDamage;
    private static int configuredMinionSpeed;
    private static int configuredSummonDurationBonusSeconds;

    private int minionDamage;
    private int minionSpeed;
    private int summonDurationBonusSeconds;
    private float energyPerSecondPerMob;
    private int maxMobs;

    public static int getSummonDurationTicks(WarlordsPlayer owner, int baseTicks) {
        if (owner == null || !owner.getCooldownManager().hasCooldown(Summoner.class)) {
            return baseTicks;
        }
        return baseTicks + configuredSummonDurationBonusSeconds * 20;
    }

    public static void applyToSummon(AbstractMob mob, WarlordsPlayer owner) {
        if (mob == null || owner == null || !owner.getCooldownManager().hasCooldown(Summoner.class)) {
            return;
        }
        WarlordsNPC npc = mob.getWarlordsNPC();
        if (npc == null) {
            new GameRunnable(owner.getGame()) {
                @Override
                public void run() {
                    applySummonBuffs(mob, owner);
                }
            }.runTask();
            return;
        }
        applySummonBuffs(mob, owner);
    }

    private static void applySummonBuffs(AbstractMob mob, WarlordsPlayer owner) {
        WarlordsNPC npc = mob.getWarlordsNPC();
        if (npc == null || npc.isDead()) {
            return;
        }
        if (!npc.getCooldownManager().hasCooldown(Summoner.class)) {
            float damageMultiplier = 1 + configuredMinionDamage / 100f;
            npc.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    "Summoner - Damage",
                    null,
                    Summoner.class,
                    null,
                    npc,
                    CooldownTypes.BUFF,
                    cooldownManager -> {
                    },
                    false
            ).addModifier(
                    Modifier.MODIFY_OUTGOING_DAMAGE_BEFORE_INTERVENE,
                    (damageEvent, currentDamageValue) -> currentDamageValue.addModifier(
                            FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER,
                            "Summoner - Damage",
                            damageMultiplier
                    )
            ));
            npc.addSpeedModifier(owner, "Summoner - Speed", configuredMinionSpeed, Integer.MAX_VALUE);
        }
        npc.getMobHologram().markTextDirty();
        npc.getMobHologram().update();
    }

    @Override
    public void init() {
        super.init();
        this.minionDamage = getValue("minionDamage", int.class);
        this.minionSpeed = getValue("minionSpeed", int.class);
        this.summonDurationBonusSeconds = getValue("summonDurationBonusSeconds", int.class);
        this.energyPerSecondPerMob = getValue("energyPerSecondPerMob", float.class);
        this.maxMobs = getValue("maxMobs", int.class);
        configuredMinionDamage = minionDamage;
        configuredMinionSpeed = minionSpeed;
        configuredSummonDurationBonusSeconds = summonDurationBonusSeconds;
    }

    @Override
    public String getConfigFieldName() {
        return "summoner";
    }

    @Override
    public Bonus create() {
        return new Bonus();
    }

    @Override
    public List<Object> getVariables() {
        return List.of(minionDamage, minionSpeed, (float) summonDurationBonusSeconds, energyPerSecondPerMob, maxMobs);
    }

    public class Bonus implements SetBonus.Bonus {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.getCooldownManager().addCooldown(new PermanentCooldown<>(
                    getName(),
                    null,
                    Summoner.class,
                    null,
                    warlordsPlayer,
                    CooldownTypes.ITEM,
                    cooldownManager -> {
                    },
                    false
            ).addModifier(Modifier.ENERGY_GAIN_PER_TICK, energyGainPerTick -> {
                long alliedMobs = Math.min(
                        maxMobs,
                        warlordsPlayer.getGame()
                                      .warlordsNPCs()
                                      .filter(warlordsPlayer::isTeammateAlive)
                                      .count()
                );
                if (alliedMobs > 0) {
                    energyGainPerTick.addModifier(
                            FloatModifiable.ModifierType.ADDITIVE,
                            getName(),
                            energyPerSecondPerMob * alliedMobs / 20f
                    );
                }
            }));
        }

    }

}
