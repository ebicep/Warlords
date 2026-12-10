package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.motionsystem.KnockbackImmunity;
import com.ebicep.warlords.player.ingame.motionsystem.MotionModifierBuilder;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.flags.NoTarget;
import com.ebicep.warlords.pve.mobs.flags.NoTargetAbilities;
import com.ebicep.warlords.pve.mobs.tiers.PlayerMob;
import com.ebicep.warlords.util.warlords.Utils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

public abstract class AbstractRequiemGuardian extends AbstractMob implements PlayerMob, NoTarget, NoTargetAbilities {

    private static final int RING_INTERVAL_TICKS = 10;
    private static final double RING_STEP = 0.7;

    protected Location groundLocation;

    public AbstractRequiemGuardian(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public void giveGoals() {
    }

    @Override
    public double getDefaultAttackRange() {
        return 0;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        groundLocation = warlordsNPC.getLocation();
        warlordsNPC.addKnockbackModifier(new MotionModifierBuilder()
                .setFrom(warlordsNPC)
                .setName("Requiem Guardian")
                .setModifier(KnockbackImmunity.MODIFIER)
                .setDuration(-1)
                .addAddons(new KnockbackImmunity())
                .build()
        );
        playSpawnEffect();
    }

    private void playSpawnEffect() {
        Particle particle = getThemeParticle();
        EffectUtils.playHelixAnimation(groundLocation.clone().add(0, .15, 0), getRadius() / 2.0, particle, 1, 12);
        EffectUtils.displayParticle(particle, groundLocation.clone().add(0, 1, 0), 40, .3, 1, .3, .05);
        Utils.playGlobalSound(groundLocation, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 2, 1.2f);
        Utils.playGlobalSound(groundLocation, Sound.ENTITY_EVOKER_CAST_SPELL, 2, .8f);
    }

    @Override
    public void whileAlive(int ticksElapsed, PveOption option) {
        if (warlordsNPC == null || warlordsNPC.isDead() || !warlordsNPC.isActive()) {
            return;
        }
        if (ticksElapsed % RING_INTERVAL_TICKS == 0) {
            EffectUtils.drawRing(groundLocation, getRadius(), RING_STEP, getThemeParticle());
        }
        if (ticksElapsed > 0 && ticksElapsed % getPulseIntervalTicks() == 0) {
            pulse();
        }
    }

    protected abstract int getRadius();

    protected abstract Particle getThemeParticle();

    protected abstract int getPulseIntervalTicks();

    protected abstract void pulse();
}
