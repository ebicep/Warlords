package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.warlords.PlayerFilter;
import com.ebicep.warlords.util.warlords.Utils;
import net.citizensnpcs.trait.ArmorStandTrait;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;

public class RequiemAlleviationGuardian extends AbstractRequiemGuardian {

    public static final ItemStack ALTAR_ITEM = new ItemStack(Material.ENCHANTING_TABLE);

    private static final int RADIUS = 6;
    private static final int MAX_TARGETS = 3;
    private static final float MISSING_HEALTH_HEAL_PERCENT = 4;
    private static final int PULSE_INTERVAL_TICKS = 40;

    public RequiemAlleviationGuardian(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.REQUIEM_ALLEVIATION_GUARDIAN;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        ArmorStandTrait armorStandTrait = warlordsNPC.getNpc().getOrAddTrait(ArmorStandTrait.class);
        armorStandTrait.setVisible(false);
        armorStandTrait.setGravity(false);
        warlordsNPC.teleport(warlordsNPC.getLocation().add(0, -1.3, 0));
    }

    @Override
    protected int getRadius() {
        return RADIUS;
    }

    @Override
    protected Particle getThemeParticle() {
        return Particle.HAPPY_VILLAGER;
    }

    @Override
    protected int getPulseIntervalTicks() {
        return PULSE_INTERVAL_TICKS;
    }

    @Override
    protected void pulse() {
        Location altarTop = groundLocation.clone().add(0, .5, 0);
        boolean[] healed = {false};
        PlayerFilter.entitiesAround(groundLocation, RADIUS, RADIUS, RADIUS)
                    .aliveTeammatesOf(warlordsNPC)
                    .excluding(warlordsNPC)
                    .filter(ally -> ally.getCurrentHealth() < ally.getMaxHealth())
                    .leastAliveFirst()
                    .limit(MAX_TARGETS)
                    .forEach(ally -> {
                        healed[0] = true;
                        ally.addInstance(InstanceBuilder
                                .healing()
                                .cause("Alleviation")
                                .source(warlordsNPC)
                                .value((ally.getMaxHealth() - ally.getCurrentHealth()) * MISSING_HEALTH_HEAL_PERCENT / 100f)
                        );
                        EffectUtils.playParticleLinkAnimation(ally.getLocation(), altarTop, Particle.HAPPY_VILLAGER, 1, 1);
                        EffectUtils.displayParticle(Particle.HEART, ally.getLocation().add(0, 2, 0), 3, .3, .2, .3, 0);
                        ally.playSound(ally.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1, 1.4f);
                    });
        if (healed[0]) {
            Utils.playGlobalSound(groundLocation, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2, 1.2f);
        }
    }
}
