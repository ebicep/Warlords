package com.ebicep.warlords.pve.mobs.zombie;

import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.ChampionMob;
import org.bukkit.Location;

public class DesecratedPaladin extends AbstractMob implements ChampionMob {

    public DesecratedPaladin(Location spawnLocation) {
        super(spawnLocation);
    }


    @Override
    public Mob getMobRegistry() {
        return Mob.DESECRATED_PALADIN;
    }

}
