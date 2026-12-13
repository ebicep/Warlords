package com.ebicep.warlords.leaderboards;

import com.ebicep.holograms.Hologram;
import com.ebicep.holograms.HologramDataText;
import com.ebicep.holograms.HologramManager;
import com.ebicep.holograms.VisibilityType;
import com.ebicep.warlords.LobbyWorld;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import com.ebicep.warlords.database.repositories.events.pojos.GameEvents;
import com.ebicep.warlords.guilds.Guild;
import com.ebicep.warlords.guilds.GuildManager;
import com.ebicep.warlords.util.bukkit.ComponentBuilder;
import com.ebicep.warlords.util.java.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.function.ToLongFunction;

public class GuildLeaderboards {

    public static final Location EVENT_LEADERBOARD_LOCATION = new Location(LobbyWorld.WORLD, -2539.5, 55, 737.5);
    public static final List<Hologram> EVENT_LEADERBOARDS = new ArrayList<>();

    public static void clearEventBoards() {
        EVENT_LEADERBOARDS.forEach(Hologram::deleteHologram);
        EVENT_LEADERBOARDS.clear();
    }

    public static void resetEventBoards() {
        clearEventBoards();
        if (!Warlords.hologramsEnabled) {
            return;
        }
        DatabaseGameEvent currentGameEvent = DatabaseGameEvent.currentGameEvent;
        if (currentGameEvent == null) {
            return;
        }
        GameEvents event = currentGameEvent.getEvent();
        long startDateSecond = currentGameEvent.getStartDateSecond();

        List<Guild> sortedGuilds = new ArrayList<>(GuildManager.GUILDS);
        sortedGuilds.sort((o1, o2) -> o2.getEventStats().getOrDefault(event, new HashMap<>()).getOrDefault(startDateSecond, 0L)
                                        .compareTo(o1.getEventStats().getOrDefault(event, new HashMap<>()).getOrDefault(startDateSecond, 0L)));

        if (sortedGuilds.isEmpty()) {
            return;
        }
        List<Component> rows = sortedGuilds.stream()
                                           .<Component>map(guild -> ComponentBuilder
                                                   .create(guild.getName(), NamedTextColor.AQUA)
                                                   .text(" - ", NamedTextColor.GRAY)
                                                   .text(NumberFormat.addCommas(guild.getEventStats()
                                                                                     .getOrDefault(event, new HashMap<>())
                                                                                     .getOrDefault(startDateSecond, 0L)), NamedTextColor.YELLOW)
                                                   .build())
                                           .toList();
        HologramDataText[] pages = GameLeaderboardSnapshot.pages("Guild Event Points", event.name, rows);
        // the later pages are blank, so they show the last one with a guild on it
        int lastPage = (Math.min(rows.size(), GameLeaderboardSnapshot.PAGES * GameLeaderboardSnapshot.PLAYERS_PER_PAGE) - 1)
                / GameLeaderboardSnapshot.PLAYERS_PER_PAGE;
        Hologram board = new Hologram.Builder(
                "guildEventLeaderboardPoints",
                EVENT_LEADERBOARD_LOCATION,
                p -> pages[Math.min(GameLeaderboards.selection(p).getPage(), lastPage)]
        ).setVisibility(VisibilityType.ALL).build();
        HologramManager.addHologram(board);
        EVENT_LEADERBOARDS.add(board);
        Bukkit.getOnlinePlayers().forEach(GuildLeaderboards::resetVisibility);
    }

    public static void resetVisibility(Player player) {
        EVENT_LEADERBOARDS.forEach(hologram -> HologramManager.refreshVisibility(player, hologram));
    }

    public static Component getLeaderboardList(String leaderboardName, ToLongFunction<Guild> valueFunction) {
        // a list, not a sorted set, so guilds with the same value are all shown
        List<Guild> leaderboard = new ArrayList<>(GuildManager.GUILDS);
        leaderboard.sort(Comparator.comparingLong(valueFunction).reversed());

        TextComponent.Builder componentBuilder = Component.text("Guild " + leaderboardName + " Leaderboards", NamedTextColor.GREEN)
                                                          .append(Component.newline())
                                                          .toBuilder();

        int index = 0;
        for (Guild guild : leaderboard) {
            componentBuilder.append(Component.text(index + 1 + ". ", NamedTextColor.GRAY))
                            .append(Component.text(guild.getName(), NamedTextColor.GOLD))
                            .append(Component.text(" - ", NamedTextColor.GRAY))
                            .append(Component.text(NumberFormat.addCommaAndRound(valueFunction.applyAsLong(guild))))
                            .append(Component.newline());
            index++;
        }

        return componentBuilder.build();
    }

}
