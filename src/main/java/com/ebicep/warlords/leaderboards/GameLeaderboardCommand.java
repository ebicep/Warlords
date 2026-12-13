package com.ebicep.warlords.leaderboards;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandHelp;
import co.aikar.commands.CommandIssuer;
import co.aikar.commands.annotation.*;
import com.ebicep.warlords.util.chat.ChatChannels;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

@CommandAlias("gameleaderboards|glb|leaderboard|lb")
@CommandPermission("warlords.leaderboard.interaction")
public class GameLeaderboardCommand extends BaseCommand {

    @Subcommand("status")
    @Description("Shows whether the leaderboards are running and which sync they show")
    public void status(CommandIssuer issuer) {
        GameLeaderboardSnapshot snapshot = GameLeaderboards.snapshot();
        ChatChannels.sendDebugMessage(issuer, Component.text(
                "Running: " + GameLeaderboards.isRunning()
                        + ", boards: " + (snapshot == null ? "none loaded" : snapshot.boardCount() + " from the sync at " + snapshot.updatedAt()),
                NamedTextColor.GREEN
        ));
    }

    @Subcommand("enable")
    @Description("Starts the leaderboards until restart")
    public void enable(CommandIssuer issuer) {
        GameLeaderboards.start();
        ChatChannels.sendDebugMessage(issuer, Component.text("Game leaderboards enabled until restart", NamedTextColor.GREEN));
    }

    @Subcommand("disable")
    @Description("Stops the leaderboards until restart")
    public void disable(CommandIssuer issuer) {
        GameLeaderboards.stop();
        ChatChannels.sendDebugMessage(issuer, Component.text("Game leaderboards disabled until restart", NamedTextColor.GREEN));
    }

    @Subcommand("reload")
    @Description("Loads the latest sync now instead of waiting for the next check")
    public void reload(CommandIssuer issuer) {
        if (!GameLeaderboards.isRunning()) {
            ChatChannels.sendDebugMessage(issuer, Component.text("Game leaderboards aren't running", NamedTextColor.RED));
            return;
        }
        GameLeaderboards.reload();
        ChatChannels.sendDebugMessage(issuer, Component.text("Reloading game leaderboards", NamedTextColor.GREEN));
    }

    @HelpCommand
    public void help(CommandIssuer issuer, CommandHelp help) {
        help.showHelp();
    }
}
