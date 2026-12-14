package com.ebicep.warlords.player.ingame.clicks;

import com.ebicep.jda.BotManager;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.util.chat.ChatUtils;

import java.util.*;

/**
 * Click report of one game, sent to console and Discord only.
 */
public class ClickReport {

    private static final int FLAG_PEAK = 20;
    private static final double FLAG_SUSTAINED = 15;
    private static final int DISCORD_MESSAGE_LIMIT = 2000;
    private static final String CODE_BLOCK_START = "```\n";
    private static final String CODE_BLOCK_END = "\n```";

    private record Entry(String name, ClickTracker.Stats stats) {

        boolean flagged() {
            return isFlagged(stats.left()) || isFlagged(stats.right());
        }

        double highestSustained() {
            return Math.max(stats.left().sustained(), stats.right().sustained());
        }

    }

    public static void send(Game game, List<WarlordsPlayer> players) {
        List<Entry> entries = players.stream()
                                     .map(wp -> new Entry(wp.getName(), wp.getClickTracker().getStats()))
                                     .filter(entry -> entry.stats().left().clicks() > 0 || entry.stats().right().clicks() > 0)
                                     .sorted(Comparator.comparing(Entry::flagged)
                                                       .thenComparingDouble(Entry::highestSustained)
                                                       .reversed())
                                     .toList();
        if (entries.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>();
        lines.add("Game " + game.getGameId() + " | " + game.getGameMode().getName() + " | " + game.getMap().getMapName());
        entries.forEach(entry -> lines.add(formatLine(entry.name(), entry.stats())));

        ChatUtils.MessageType.ANTI_CHEAT.sendMessage(String.join("\n", lines));
        sendToDiscord(lines);
    }

    static boolean isFlagged(ClickTracker.Side side) {
        return side.peak() >= FLAG_PEAK || side.sustained() >= FLAG_SUSTAINED;
    }

    static String formatLine(String name, ClickTracker.Stats stats) {
        StringBuilder line = new StringBuilder();
        if (isFlagged(stats.left()) || isFlagged(stats.right())) {
            line.append("⚠ ");
        }
        line.append(name);
        appendSide(line, "L", stats.left());
        appendSide(line, "R", stats.right());
        if (stats.lowAccuracy()) {
            line.append("  (low accuracy)");
        }
        return line.toString();
    }

    private static void appendSide(StringBuilder line, String label, ClickTracker.Side side) {
        if (side.clicks() == 0) {
            return;
        }
        String variation = side.variation().isPresent() ? String.format(Locale.US, "%.1f", side.variation().getAsDouble()) : "-";
        line.append(String.format(Locale.US, "  %s: peak %d | 5s %.1f | active %.1f | %,d clicks | variation %s",
                label, side.peak(), side.sustained(), side.activeCps(), side.clicks(), variation
        ));
    }

    /**
     * Joins the lines into code blocks that each fit in one Discord message.
     */
    static List<String> toDiscordMessages(List<String> lines) {
        int limit = DISCORD_MESSAGE_LIMIT - CODE_BLOCK_START.length() - CODE_BLOCK_END.length();
        List<String> messages = new ArrayList<>();
        StringBuilder block = new StringBuilder();
        for (String line : lines) {
            if (!block.isEmpty() && block.length() + 1 + line.length() > limit) {
                messages.add(CODE_BLOCK_START + block + CODE_BLOCK_END);
                block.setLength(0);
            }
            if (!block.isEmpty()) {
                block.append('\n');
            }
            block.append(line);
        }
        if (!block.isEmpty()) {
            messages.add(CODE_BLOCK_START + block + CODE_BLOCK_END);
        }
        return messages;
    }

    private static void sendToDiscord(List<String> lines) {
        if (BotManager.jda == null) {
            return;
        }
        BotManager.DiscordServer admin = BotManager.getServer("admin");
        if (admin == null) {
            return;
        }
        admin.getChannel(BotManager.BotChannel.ANTI_CHEAT)
             .ifPresent(textChannel -> toDiscordMessages(lines).forEach(message -> textChannel.sendMessage(message).queue()));
    }

}
