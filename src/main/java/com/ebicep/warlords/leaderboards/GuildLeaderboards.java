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
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.function.ToLongFunction;

public class GuildLeaderboards {

    private static final int MAX_PAGES = 5;
    private static final int GUILDS_PER_PAGE = 10;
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

        List<HologramDataText> pageHologramData = new ArrayList<>();
        int totalPages = Math.min(MAX_PAGES, (int) Math.ceil((double) sortedGuilds.size() / GUILDS_PER_PAGE));
        for (int i = 0; i < totalPages; i++) {
            pageHologramData.add(getPagedHologramData(event, sortedGuilds, i));
        }
        if (pageHologramData.isEmpty()) {
            return;
        }
        Hologram board = new Hologram.Builder(
                "guildEventLeaderboardPoints",
                EVENT_LEADERBOARD_LOCATION,
                p -> {
                    int page = GameLeaderboards.selection(p).getPage();
                    return pageHologramData.get(Math.min(page, pageHologramData.size() - 1));
                }
        ).setVisibility(VisibilityType.ALL).build();
        HologramManager.addHologram(board);
        EVENT_LEADERBOARDS.add(board);
        Bukkit.getOnlinePlayers().forEach(GuildLeaderboards::resetVisibility);
    }

    public static void resetVisibility(Player player) {
        EVENT_LEADERBOARDS.forEach(hologram -> HologramManager.refreshVisibility(player, hologram));
    }

    private static HologramDataText getPagedHologramData(GameEvents event, List<Guild> sortedGuilds, int page) {
        ComponentBuilder componentBuilder = ComponentBuilder.create("Guild Event Points", NamedTextColor.AQUA, TextDecoration.BOLD)
                                                            .newLine(event.name, NamedTextColor.GRAY);

        for (int i = page * GUILDS_PER_PAGE; i < (page + 1) * GUILDS_PER_PAGE && i < sortedGuilds.size(); i++) {
            Guild guild = sortedGuilds.get(i);
            componentBuilder.newLine((i + 1) + ". ", NamedTextColor.YELLOW)
                            .text(guild.getName(), NamedTextColor.AQUA)
                            .text(" - ", NamedTextColor.GRAY)
                            .text(NumberFormat.addCommas(guild.getEventStats()
                                                              .getOrDefault(event, new HashMap<>())
                                                              .getOrDefault(DatabaseGameEvent.currentGameEvent.getStartDateSecond(), 0L)), NamedTextColor.YELLOW);
        }
        return new HologramDataText.Builder<>(componentBuilder.build())
                .setBillboard(Display.Billboard.VERTICAL)
                .build();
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
