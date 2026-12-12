package com.ebicep.warlords.pve.mobs.spider;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.BasicMob;
import org.bukkit.Location;

public class ArachnoVenari extends AbstractMob implements BasicMob {

    public ArachnoVenari(Location spawnLocation) {
        super(spawnLocation);
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.ARACHNO_VENARI;
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);

    }

}
