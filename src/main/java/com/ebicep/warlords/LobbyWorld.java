package com.ebicep.warlords;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * The main lobby's world and spawn. Don't use before worlds are loaded.
 */
public final class LobbyWorld {

    public static final World WORLD = Bukkit.getWorld("MainLobby");
    public static final Location SPAWN = new Location(WORLD, 11.5, 81, 149.5, 0, 0);

    private LobbyWorld() {
    }

}
