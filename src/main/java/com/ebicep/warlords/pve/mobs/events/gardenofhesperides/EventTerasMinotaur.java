package com.ebicep.warlords.pve.mobs.events.gardenofhesperides;

import com.ebicep.warlords.abilities.GroundSlamBerserker;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BossMinionMob;
import org.bukkit.Location;

public class EventTerasMinotaur extends AbstractMob implements BossMinionMob, Teras {

    public EventTerasMinotaur(Location spawnLocation) {
        super(
                spawnLocation,
                new GroundSlamBerserker(AbstractAbilityBuilder.create("terasMinotaurGroundSlamBerserker").pve().startCooldown(5))
        );
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.EVENT_TERAS_MINOTAUR;
    }

}
