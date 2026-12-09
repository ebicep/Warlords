package com.ebicep.warlords.pve.mobs.events.boltarobonanza;

import com.ebicep.warlords.abilities.Fireball;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.effects.FireWorkEffectPlayer;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BossMinionMob;
import com.ebicep.warlords.util.java.MathUtils;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Sound;

import javax.annotation.Nonnull;
import java.util.concurrent.ThreadLocalRandom;

public class EventBoltaroShadow extends AbstractMob implements BossMinionMob {

    private boolean forceSplit = false;
    private int split;

    public EventBoltaroShadow(Location spawnLocation, int split) {
        this(spawnLocation,
                Mob.EVENT_BOLTARO_SHADOW.name,
                Mob.EVENT_BOLTARO_SHADOW.maxHealth,
                Mob.EVENT_BOLTARO_SHADOW.walkSpeed,
                Mob.EVENT_BOLTARO_SHADOW.damageResistance,
                Mob.EVENT_BOLTARO_SHADOW.minMeleeDamage,
                Mob.EVENT_BOLTARO_SHADOW.maxMeleeDamage,
                split
        );
    }

    public EventBoltaroShadow(Location spawnLocation) {
        this(spawnLocation, "Shadow Boltaro", 8000, 0.42f, 10, 200, 400);
    }

    public EventBoltaroShadow(
            Location spawnLocation,
            String name,
            int maxHealth,
            float walkSpeed,
            float damageResistance,
            float minMeleeDamage,
            float maxMeleeDamage,
            int split
    ) {
        super(spawnLocation,
                name,
                maxHealth,
                walkSpeed,
                damageResistance,
                minMeleeDamage,
                maxMeleeDamage,
                new Fireball(AbstractAbilityBuilder.create("shadowBoltaroFireball").pve().cooldown(MathUtils.generateRandomValueBetweenInclusive(4, 8)))
        );
        this.split = split;
    }

    public EventBoltaroShadow(
            Location spawnLocation,
            String name,
            int maxHealth,
            float walkSpeed,
            float damageResistance,
            float minMeleeDamage,
            float maxMeleeDamage
    ) {
        this(spawnLocation, name, maxHealth, walkSpeed, damageResistance, minMeleeDamage, maxMeleeDamage, 0);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.EVENT_BOLTARO_SHADOW;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        // by 15% per split
        float newHealth = (float) (warlordsNPC.getMaxHealth() * (1 + split * .15));
        // by 3% per split
        float damageMultiplier = 1 + (split * .03f);
        warlordsNPC.setMaxHealthAndHeal(newHealth);
        warlordsNPC.setMinMeleeDamage((int) (warlordsNPC.getMinMeleeDamage() * damageMultiplier));
        warlordsNPC.setMaxMeleeDamage((int) (warlordsNPC.getMaxMeleeDamage() * damageMultiplier));
    }

    @Override
    public void onAttack(WarlordsEntity attacker, WarlordsEntity receiver, WarlordsDamageHealingEvent event) {
        Utils.addKnockback(name, attacker.getLocation(), receiver, -1.1, 0.26);
    }

    @Override
    public void onDeath(WarlordsEntity killer, Location deathLocation, @Nonnull PveOption option) {
        super.onDeath(killer, deathLocation, option);
        Utils.playGlobalSound(deathLocation, Sound.ENTITY_ENDERMAN_DEATH, 2, 0.5f);

        int nextSplit = split + 1;
        option.spawnNewMob(new EventBoltaroShadow(warlordsNPC.getLocation(), nextSplit));
        if (forceSplit || ThreadLocalRandom.current().nextDouble(0, 1) < (0.85 / nextSplit)) {
            option.spawnNewMob(new EventBoltaroShadow(warlordsNPC.getLocation(), nextSplit));
        }
    }

    public int getSplit() {
        return split;
    }

    @Override
    public double weaponDropRate() {
        return 0.8;
    }
}
