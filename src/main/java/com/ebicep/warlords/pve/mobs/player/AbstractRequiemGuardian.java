package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.MobHologram;
import com.ebicep.warlords.player.ingame.motionsystem.KnockbackImmunity;
import com.ebicep.warlords.player.ingame.motionsystem.MotionModifierBuilder;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.flags.NoTarget;
import com.ebicep.warlords.pve.mobs.flags.NoTargetAbilities;
import com.ebicep.warlords.pve.mobs.tiers.PlayerMob;
import com.ebicep.warlords.util.warlords.Utils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

public abstract class AbstractRequiemGuardian extends AbstractMob implements PlayerMob, NoTarget, NoTargetAbilities {

    private static final int RING_INTERVAL_TICKS = 10;
    private static final double RING_STEP = 2;

    protected Location groundLocation;
    private int lifetimeTicks = -1;
    private int remainingSeconds;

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
        updateTimer(ticksElapsed);
        if (ticksElapsed % RING_INTERVAL_TICKS == 0) {
            EffectUtils.drawRing(groundLocation, getRadius(), RING_STEP, getThemeParticle());
        }
        if (ticksElapsed > 0 && ticksElapsed % getPulseIntervalTicks() == 0) {
            pulse();
        }
    }

    public void setLifetimeTicks(int lifetimeTicks) {
        this.lifetimeTicks = lifetimeTicks;
        this.remainingSeconds = (int) Math.ceil(lifetimeTicks / 20.0);
        warlordsNPC.getMobHologram().getCustomHologramLines().add(new MobHologram.CustomHologramLine(
                () -> Component.text(remainingSeconds + "s", NamedTextColor.YELLOW)
        ));
        warlordsNPC.getMobHologram().update();
    }

    private void updateTimer(int ticksElapsed) {
        if (lifetimeTicks < 0) {
            return;
        }
        int seconds = Math.max(0, (int) Math.ceil((lifetimeTicks - ticksElapsed) / 20.0));
        if (seconds != remainingSeconds) {
            remainingSeconds = seconds;
            warlordsNPC.getMobHologram().update();
        }
    }

    protected abstract int getRadius();

    protected abstract Particle getThemeParticle();

    protected abstract int getPulseIntervalTicks();

    protected abstract void pulse();
}
