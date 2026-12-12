package com.ebicep.warlords.commands.debugcommands.misc;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandIssuer;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Subcommand;
import com.ebicep.jda.BotManager;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseHealth;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.general.TournamentStats;
import com.ebicep.warlords.util.chat.ChatChannels;
import com.ebicep.warlords.util.chat.ChatUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.List;

@CommandAlias("tournament")
@CommandPermission("group.administrator")
public class TournamentCommand extends BaseCommand {

    @Subcommand("print")
    public void printStats(CommandIssuer issuer, PlayersCollections collection) {
        if (!DatabaseHealth.isOperational()) {
            ChatChannels.sendDebugMessage(issuer, Component.text("The database is unavailable", NamedTextColor.RED));
            return;
        }
        Warlords.newChain()
                .asyncFirst(() -> {
                    try {
                        return findTournamentPlayers(collection);
                    } catch (Exception e) {
                        ChatUtils.MessageType.WARLORDS.sendErrorMessage(e);
                        return null;
                    }
                })
                .syncLast(tournamentPlayers -> {
                    if (tournamentPlayers == null) {
                        ChatChannels.sendDebugMessage(issuer, Component.text("Could not load tournament stats", NamedTextColor.RED));
                        return;
                    }
                    printStats(issuer, tournamentPlayers);
                })
                .execute();
    }

    /**
     * @return everyone who played in the current tournament, most wins first. Only their name and tournament stats are loaded, so never save them.
     */
    private static List<DatabasePlayer> findTournamentPlayers(PlayersCollections collection) {
        Query query = new Query();
        query.fields().include("uuid", "name", "tournament_stats");
        List<DatabasePlayer> tournamentPlayers = new ArrayList<>();
        DatabaseManager.playerService.forEach(query, collection, databasePlayer -> {
            if (databasePlayer.getTournamentStats().getCurrentTournamentStats().getPlays() > 0) {
                tournamentPlayers.add(databasePlayer);
            }
        });
        tournamentPlayers.sort((o1, o2) -> Integer.compare(
                o2.getTournamentStats().getCurrentTournamentStats().getWins(),
                o1.getTournamentStats().getCurrentTournamentStats().getWins()
        ));
        return tournamentPlayers;
    }

    private static void printStats(CommandIssuer issuer, List<DatabasePlayer> sortedTournamentWins) {
        StringBuilder sb = new StringBuilder();
        // POS. NAME - W/L - K/A/D
        // 1. sumSmash - 5/2 - 150/10/20
        for (int i = 0; i < sortedTournamentWins.size(); i++) {
            DatabasePlayer databasePlayer = sortedTournamentWins.get(i);
            TournamentStats.DatabasePlayerTournamentStats tournamentStats = databasePlayer.getTournamentStats().getCurrentTournamentStats();
            sb.append((i + 1)).append(". ").append(databasePlayer.getName()).append(" - ")
              .append(tournamentStats.getWins()).append("/").append(tournamentStats.getLosses()).append(" - ")
              .append(tournamentStats.getKills()).append("/").append(tournamentStats.getAssists()).append("/").append(tournamentStats.getDeaths())
              .append("\n");
        }
        issuer.sendMessage(sb.toString());
        System.out.println(sb);
        Warlords.newChain()
                .async(() -> BotManager.sendDebugMessage(sb.toString()))
                .execute();
    }

}
