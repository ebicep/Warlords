package com.ebicep.warlords.pve.mobs.skeleton;

import com.ebicep.warlords.effects.EffectUtils;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.IntermediateMob;
import org.bukkit.Location;
import org.bukkit.Particle;

public class IvoryRonin extends AbstractMob implements IntermediateMob {

    public IvoryRonin(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.IVORY_RONIN;
    }

    @Override
    public void onAttack(WarlordsEntity attacker, WarlordsEntity receiver, WarlordsDamageHealingEvent event) {
        Location location = receiver.getLocation().clone().add(0, 1, 0);
        EffectUtils.displayParticle(Particle.SWEEP_ATTACK, location, 1, 0, 0, 0, 0);
        EffectUtils.displayParticle(Particle.CRIT, location, 6, 0.35, 0.35, 0.35, 0.05);
    }
}
