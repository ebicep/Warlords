package com.ebicep.jda;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.commands.miscellaneouscommands.DiscordCommand;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.game.Team;
import com.ebicep.warlords.party.Party;
import com.ebicep.warlords.party.PartyManager;
import com.ebicep.warlords.party.PartyPlayer;
import com.ebicep.warlords.player.general.Specializations;
import com.ebicep.warlords.util.bukkit.ItemBuilder;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.java.Pair;
import com.ebicep.warlords.util.warlords.Utils;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.util.Ticks;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Unmodifiable;

import javax.annotation.Nonnull;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

public class BotListener extends ListenerAdapter implements Listener {

    private static BukkitTask onGoingBalance;

    @Override
    public void onMessageReceived(@Nonnull MessageReceivedEvent event) {
        if (BotManager.DISCORD_SERVERS.stream().noneMatch(discordServer -> Objects.equals(discordServer.getServer(), event.getGuild()))) {
            return;
        }
        Member member = event.getMember();
        Message message = event.getMessage();
        if (event.getChannelType() == ChannelType.PRIVATE) {
            parsePrivateLinkMessage(event, message);
        } else if (event.isFromGuild()) {
            readBalanceStatuses(event, message);
        }
    }

    private void parsePrivateLinkMessage(MessageReceivedEvent event, Message message) {
        if (event.getAuthor().isBot()) {
            return;
        }
        try {
            Long key = Long.parseLong(message.getContentRaw());
            if (DiscordCommand.playerLinkKeys.containsValue(key)) {
                UUID uuid = DiscordCommand.playerLinkKeys.getKey(key);
                DatabasePlayer databasePlayer = DatabaseManager.getPlayer(uuid);
                Long id = event.getAuthor().getIdLong();
                databasePlayer.setDiscordID(id);
                event.getChannel().asPrivateChannel()
                     .sendMessage("You linked **" + Bukkit.getOfflinePlayer(uuid).getName() + "** to your discord account (" + id + ").")
                     .queue();
                Player player = Bukkit.getOfflinePlayer(uuid).getPlayer();
                if (player != null) {
                    player.sendMessage(Component.text(
                            "Your account was linked to the discord account " + event.getAuthor().getAsTag() + " (" + id + ").",
                            NamedTextColor.GREEN
                    ));
                }

                BotManager.sendDebugMessage(
                        new EmbedBuilder()
                                .setColor(3066993)
                                .setTitle("Player Linked - " + id)
                                .setDescription("UUID: " + uuid + "\n" + "IGN: " + databasePlayer.getName() + "\n" + "KEY: " + key)
                                .build()
                );
                DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
            }
        } catch (Exception e) {
            ChatUtils.MessageType.DISCORD_BOT.sendErrorMessage(e);
        }
    }

    private void readBalanceStatuses(MessageReceivedEvent event, Message message) {
        Optional<String> parentChannelName = resolveParentChannelName(event);
        if (parentChannelName.isEmpty()) {
            return;
        }
        String channelName = parentChannelName.get();
        boolean fromThread = event.isFromThread();

        for (BotManager.DiscordServer discordServer : BotManager.DISCORD_SERVERS) {
            if (!fromThread && matchesChannel(discordServer, BotManager.BotChannel.TEAMS, channelName)) {
                readNewTeamPosted(message);
                return;
            }
            if (!matchesBalanceChannel(discordServer, channelName)) {
                continue;
            }
            if (fromThread) {
                BalanceThreadContext.setActiveBalanceThreadId(event.getChannel().getIdLong());
            } else {
                BalanceThreadContext.clearActiveBalanceThreadId();
            }
            readOnGoingBalance(message);
            return;
        }
    }

    private static Optional<String> resolveParentChannelName(MessageReceivedEvent event) {
        MessageChannel channel = event.getChannel();
        if (channel instanceof ThreadChannel threadChannel) {
            if (threadChannel.getParentChannel() != null) {
                return Optional.of(threadChannel.getParentChannel().getName());
            }
            if (threadChannel.getParentMessageChannel() != null) {
                return Optional.of(threadChannel.getParentMessageChannel().getName());
            }
            return Optional.empty();
        }
        if (channel instanceof TextChannel textChannel) {
            return Optional.of(textChannel.getName());
        }
        return Optional.empty();
    }

    private static boolean matchesChannel(BotManager.DiscordServer server, BotManager.BotChannel channel, String actualName) {
        return server.getChannelName(channel)
                     .map(configured -> configured.equalsIgnoreCase(actualName))
                     .orElse(false);
    }

    private void readNewTeamPosted(Message message) {
        if (!message.getEmbeds().isEmpty() && message.getEmbeds().get(0).getFields().size() >= 2) {
            cancelOnGoingBalance();
            MessageEmbed embed = message.getEmbeds().get(0);
            boolean isExperimental = embed.getTitle().contains("*");
            List<TeamBalance> blueTeam = new ArrayList<>();
            List<TeamBalance> redTeam = new ArrayList<>();
            @Unmodifiable List<MessageEmbed.Field> fields = embed.getFields();
            for (int i = 0; i < 2; i++) {
                MessageEmbed.Field field = fields.get(i);
                String fieldName = field.getName();
                String fieldValue = field.getValue();
                if (fieldName != null && fieldValue != null) {
                    for (String player : fieldValue.replace("```", "").split("\n")) {
                        if (player.indexOf('-') == -1) {
                            continue;
                        }
                        String name = player.substring(0, player.indexOf('-'));
                        String spec = player.substring(player.indexOf('-') + 1);
                        if (fieldName.contains("Blue Team")) {
                            blueTeam.add(new TeamBalance(name, spec));
                        } else {
                            redTeam.add(new TeamBalance(name, spec));
                        }
                    }
                }
            }
            AtomicBoolean resetMenu = new AtomicBoolean(true);
            for (int i = 0; i < 2; i++) {
                MessageEmbed.Field field = fields.get(i);
                String fieldName = field.getName();
                String fieldValue = field.getValue();
                String[] players;
                if (fieldName == null || fieldValue == null) {
                    continue;
                }
                boolean isBlueTeam = fieldName.contains("Blue Team");
                boolean isRedTeam = fieldName.contains("Red Team");
                players = fieldValue
                        .replace("```", "")
                        .replace(" ", "")
                        .split("\n");
                try {
                    Bukkit.getScheduler().callSyncMethod(Warlords.getInstance(), () -> {
                                for (String player : players) {
                                    if (player.indexOf('-') == -1) {
                                        continue;
                                    }
                                    String name = player.substring(0, player.indexOf('-'));
                                    String spec = player.substring(player.indexOf('-') + 1);
                                    OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayerIfCached(name);
                                    if (offlinePlayer == null) {
                                        continue;
                                    }
                                    Player targetPlayer = offlinePlayer.getPlayer();
                                    UUID uuid = offlinePlayer.getUniqueId();
                                    Pair<Party, PartyPlayer> partyPlayerPair = PartyManager.getPartyAndPartyPlayerFromAny(uuid);
                                    if (resetMenu.get()) {
                                        if (partyPlayerPair != null) {
                                            partyPlayerPair.getA().getRegularGamesMenu().reset();
                                        }
                                        resetMenu.set(false);
                                    }
                                    //includes offline players
                                    DatabaseManager.withPlayer(uuid, PlayersCollections.LIFETIME, databasePlayer -> {
                                        if (isBlueTeam) {
                                            databasePlayer.setWantedTeam(Team.BLUE);
                                        } else if (isRedTeam) {
                                            databasePlayer.setWantedTeam(Team.RED);
                                        }
                                        if (!spec.isEmpty()) {
                                            databasePlayer.setLastSpec(Specializations.getSpecFromName(spec));
                                            DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
                                        }
                                    });
                                    if (!spec.isEmpty()) {
                                        if (!isExperimental) {
                                            if (partyPlayerPair != null) {
                                                partyPlayerPair.getA()
                                                               .getRegularGamesMenu()
                                                               .addPlayer(isBlueTeam ? Team.BLUE : Team.RED, uuid, Specializations.getSpecFromName(spec));
                                            }
                                        }
                                    } else {
                                        if (!isExperimental) {
                                            if (partyPlayerPair != null) {
                                                partyPlayerPair.getA()
                                                               .getRegularGamesMenu()
                                                               .addPlayer(isBlueTeam ? Team.BLUE : Team.RED, uuid, Specializations.PYROMANCER);
                                            }
                                        }
                                    }
                                    if (!isExperimental) {
                                        if (partyPlayerPair != null && targetPlayer != null) {
                                            targetPlayer.getInventory().setItem(7,
                                                    new ItemBuilder((isBlueTeam ? Team.BLUE : Team.RED).getWool())
                                                            .name(Component.text("Team Builder", NamedTextColor.GREEN))
                                                            .get()
                                            );

                                        }
                                    }
                                    //only send messages to online
                                    if (targetPlayer != null) {
                                        targetPlayer.sendMessage(Component.text("---------------------------------------", NamedTextColor.DARK_BLUE));
                                        if (isBlueTeam) {
                                            targetPlayer.sendMessage(Component.text("You were automatically put into the ", NamedTextColor.GREEN)
                                                                              .append(Component.text("BLUE", NamedTextColor.BLUE, TextDecoration.BOLD))
                                                                              .append(Component.text(" team!", NamedTextColor.GREEN)));
                                        } else if (isRedTeam) {
                                            targetPlayer.sendMessage(Component.text("You were automatically put into the ", NamedTextColor.GREEN)
                                                                              .append(Component.text("RED", NamedTextColor.RED, TextDecoration.BOLD))
                                                                              .append(Component.text(" team!", NamedTextColor.GREEN)));
                                        }
                                        if (!spec.isEmpty()) {
                                            TextComponent subtitle = isBlueTeam ? Component.text("BLUE", NamedTextColor.BLUE, TextDecoration.BOLD)
                                                                                : isRedTeam ? Component.text("RED", NamedTextColor.RED, TextDecoration.BOLD)
                                                                                            : Component.empty();
                                            targetPlayer.showTitle(Title.title(
                                                    Component.text(spec, NamedTextColor.GREEN),
                                                    subtitle,
                                                    Title.Times.times(Ticks.duration(0), Ticks.duration(100), Ticks.duration(40))
                                            ));
                                            targetPlayer.sendMessage(Component.text("Your spec was automatically changed to ", NamedTextColor.GREEN)
                                                                              .append(getSpecComponent(spec))
                                                                              .append(Component.text("!", NamedTextColor.GREEN)));
                                        }
                                        targetPlayer.sendMessage("");
                                        targetPlayer.sendMessage(Component.text("Blue Team", NamedTextColor.DARK_BLUE).append(Component.text(" - ", NamedTextColor.DARK_GRAY)));
                                        blueTeam.forEach(s -> {
                                            targetPlayer.sendMessage(Component.text(s.name, s.name.contains(name) ? NamedTextColor.AQUA : NamedTextColor.BLUE)
                                                                              .append(Component.text(" - ", NamedTextColor.GRAY))
                                                                              .append(getSpecComponent(s.spec)));
                                        });
                                        targetPlayer.sendMessage(Component.text("Red Team", NamedTextColor.DARK_RED).append(Component.text(" - ", NamedTextColor.DARK_GRAY)));
                                        redTeam.forEach(s -> {
                                            targetPlayer.sendMessage(Component.text(s.name, s.name.contains(name) ? NamedTextColor.AQUA : NamedTextColor.RED)
                                                                              .append(Component.text(" - ", NamedTextColor.GRAY))
                                                                              .append(getSpecComponent(s.spec)));
                                        });
                                        targetPlayer.sendMessage(Component.text("---------------------------------------", NamedTextColor.DARK_BLUE));
                                    }
                                }
                                return null;
                            }
                    ).get();
                } catch (InterruptedException | ExecutionException e) {
                    ChatUtils.MessageType.DISCORD_BOT.sendErrorMessage(e);
                }
            }
        }
    }

    private static boolean matchesBalanceChannel(BotManager.DiscordServer server, String channelName) {
        return matchesChannel(server, BotManager.BotChannel.GS_TEAMS, channelName)
                || matchesChannel(server, BotManager.BotChannel.BOT_TEAMS, channelName);
    }

    private void readOnGoingBalance(Message message) {
        if (message.getContentRaw().contains(", Balance Cancelled")) {
            cancelOnGoingBalance();
            BalanceThreadContext.clearActiveBalanceThreadId();
            BalanceThreadContext.clearLatestBalanceThreadId();
        } else {
            Optional<MessageEmbed> balanceEmbed = message.getEmbeds().stream()
                                                         .filter(embed -> embed.getFields().size() >= 2)
                                                         .findFirst();
            if (balanceEmbed.isEmpty()) {
                return;
            }
            cancelOnGoingBalance();
            MessageEmbed embed = balanceEmbed.get();
            List<String> playerNames = new ArrayList<>();
            for (MessageEmbed.Field field : embed.getFields()) {
                String fieldName = field.getName();
                String fieldValue = field.getValue();
                if (fieldName != null && fieldValue != null) {
                    String[] players = fieldValue
                            .replace("```", "")
                            .replace(" ", "")
                            .split("\n");
                    if (fieldName.contains("Blue Team") || fieldName.contains("Red Team")) {
                        for (String player : players) {
                            if (player.indexOf('-') == -1) {
                                continue;
                            }
                            playerNames.add(player.substring(0, player.indexOf('-')));
                        }
                    }
                }
            }
            onGoingBalance = new BukkitRunnable() {
                int counter = 0;

                @Override
                public void run() {
                    if (counter % 2 == 0) {
                        playerNames.forEach(name -> {
                            Player player = Bukkit.getPlayer(name);
                            if (player != null) {
                                Random random = new Random();
                                TextComponent subtitle = random.nextInt(2) == 0 ?
                                                         Component.text("BLUE", NamedTextColor.BLUE) :
                                                         Component.text("RED", NamedTextColor.RED);
                                player.showTitle(Title.title(
                                        Component.text(Utils.SPECS_ORDERED[random.nextInt(Utils.SPECS_ORDERED.length)], NamedTextColor.GREEN),
                                        subtitle,
                                        Title.Times.times(Ticks.duration(0), Ticks.duration(5), Ticks.duration(0))
                                ));
                            }
                        });
                    }
                    //auto cancel after 15 seconds
                    if (counter++ > 20 * 15) {
                        this.cancel();
                    }
                }
            }.runTaskTimer(Warlords.getInstance(), 10, 0);
        }
    }

    private static void cancelOnGoingBalance() {
        if (onGoingBalance != null) {
            onGoingBalance.cancel();
        }
    }

    public static Component getSpecComponent(String spec) {
        Specializations specFromName = Specializations.getSpecFromName(spec.trim());
        return Component.text(spec, specFromName.specType.getTextColor());
    }

    private record TeamBalance(String name, String spec) {

    }

}
