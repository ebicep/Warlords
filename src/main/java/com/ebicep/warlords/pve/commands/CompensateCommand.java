package com.ebicep.warlords.pve.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseHealth;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.pve.DatabasePlayerPvE;
import com.ebicep.warlords.menu.Menu;
import com.ebicep.warlords.pve.Currencies;
import com.ebicep.warlords.pve.Spendable;
import com.ebicep.warlords.pve.mobs.MobDrop;
import com.ebicep.warlords.pve.rewards.types.CompensationReward;
import com.ebicep.warlords.util.bukkit.Colors;
import com.ebicep.warlords.util.bukkit.ItemBuilder;
import com.ebicep.warlords.util.chat.ChatChannels;
import com.ebicep.warlords.util.chat.ChatUtils;
import de.rapha149.signgui.SignGUI;
import de.rapha149.signgui.exception.SignGUIVersionException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.ebicep.warlords.menu.Menu.ACTION_CLOSE_MENU;
import static com.ebicep.warlords.menu.Menu.MENU_CLOSE;

@CommandAlias("compensate")
@CommandPermission("group.administrator")
public class CompensateCommand extends BaseCommand {

    /**
     * More than this doesn't fit on screen, and items can't have over 256 lines of lore
     */
    private static final int MAX_LISTED_PLAYERS = 25;

    public static void openCompensateMenu(Player player, LinkedHashMap<Spendable, Long> compensation, List<CompensatedPlayer> compensatedPlayers) {
        if (compensatedPlayers == null || compensatedPlayers.isEmpty()) {
            ChatChannels.sendDebugMessage(player, Component.text("No players to compensate!", NamedTextColor.RED));
            return;
        }
        Menu menu = new Menu("Compensate", 9 * 6);

        int row = 0;
        int col = 0;
        List<Spendable> spendables = new ArrayList<>(List.of(Currencies.VALUES));
        spendables.add(MobDrop.ZENITH_STAR);
        for (Spendable currency : spendables) {
            menu.setItem(col, row,
                    new ItemBuilder(currency.getItem())
                            .name(Component.text(currency.getName(), currency.getTextColor()))
                            .lore(Component.text(compensation.getOrDefault(currency, 0L), NamedTextColor.GREEN))
                            .get(),
                    (m, e) -> {
                        String[] text = new String[]{"", "", "", ""};
                        String[] currencyNameSplit = currency.getName().split(" ");
                        System.arraycopy(currencyNameSplit, 0, text, 1, currencyNameSplit.length);
                        try {
                            SignGUI.builder()
                                   .setLines(text)
                                   .setHandler((p, lines) -> {
                                       String amount = lines.getLine(0);
                                       try {
                                           int amountInt = Integer.parseInt(amount);
                                           compensation.put(currency, (long) amountInt);
                                       } catch (Exception exception) {
                                           p.sendMessage(Component.text("Invalid Amount", NamedTextColor.RED));
                                       }
                                       new BukkitRunnable() {
                                           @Override
                                           public void run() {
                                               openCompensateMenu(p, compensation, compensatedPlayers);
                                           }
                                       }.runTaskLater(Warlords.getInstance(), 1);
                                       return null;
                                   }).build().open(player);
                        } catch (SignGUIVersionException ex) {
                            ChatUtils.MessageType.WARLORDS.sendErrorMessage(ex);
                        }
                    }
            );

            if (++col >= 9) {
                col = 0;
                row++;
            }
        }

        menu.setItem(3, 5,
                new ItemBuilder(Material.PLAYER_HEAD)
                        .name(Component.text("Player", NamedTextColor.GREEN))
                        .lore(Component.text(compensatedPlayers.size() == 1 ?
                                             compensatedPlayers.get(0).name() :
                                             "All " + compensatedPlayers.size() + " Players", NamedTextColor.AQUA
                        ))
                        .get(),
                (m, e) -> {
                    try {
                        SignGUI.builder()
                               .setLines("", "Enter", "Player", "Name")
                               .setHandler((p, lines) -> {
                                   String playerName = lines.getLine(0);
                                   for (CompensatedPlayer compensatedPlayer : compensatedPlayers) {
                                       if (compensatedPlayer.name().equalsIgnoreCase(playerName)) {
                                           new BukkitRunnable() {
                                               @Override
                                               public void run() {
                                                   openCompensateMenu(player, compensation, List.of(compensatedPlayer));
                                               }
                                           }.runTaskLater(Warlords.getInstance(), 1);
                                           return null;
                                       }
                                   }
                                   ChatChannels.sendDebugMessage(player,
                                           Component.text(playerName, NamedTextColor.AQUA).append(Component.text(" was not found for compensation", NamedTextColor.RED))
                                   );
                                   return null;
                               }).build().open(player);
                    } catch (SignGUIVersionException ex) {
                        ChatUtils.MessageType.WARLORDS.sendErrorMessage(ex);
                    }
                }
        );
        menu.setItem(4, 5, MENU_CLOSE, ACTION_CLOSE_MENU);
        menu.setItem(5, 5,
                new ItemBuilder(Material.CHEST)
                        .name(Component.text("All Players", NamedTextColor.GREEN))
                        .lore(getPlayerListLore(compensatedPlayers))
                        .get(),
                (m, e) -> {
                    openCompensateMenu(player, compensation, new ArrayList<>(compensatedPlayers));
                }
        );
        menu.setItem(8, 5,
                new ItemBuilder(Colors.GREEN.wool)
                        .name(Component.text("Confirm Compensate", NamedTextColor.GREEN))
                        .lore(compensation.entrySet()
                                          .stream()
                                          .map(currenciesValues -> Component.text(" - ", NamedTextColor.GRAY)
                                                                            .append(currenciesValues.getKey().getCostColoredName(currenciesValues.getValue())))
                                          .toArray(net.kyori.adventure.text.TextComponent[]::new))
                        .addLore(
                                Component.empty(),
                                Component.textOfChildren(
                                        Component.text("CLICK ", NamedTextColor.YELLOW, TextDecoration.BOLD),
                                        Component.text("to directly give through the Rewards Inventory", NamedTextColor.GREEN)
                                ),
                                Component.textOfChildren(
                                        Component.text("SHIFT-CLICK ", NamedTextColor.YELLOW, TextDecoration.BOLD),
                                        Component.text("to directly give rewards", NamedTextColor.GREEN)
                                )
                        )
                        .get(),
                (m, e) -> {
                    if (!e.isShiftClick()) {
                        try {
                            SignGUI.builder()
                                   .setLines("", "Enter Reward", "Title", "Blank to Cancel")
                                   .setHandler((p, lines) -> {
                                       String title = lines.getLine(0);
                                       if (title.isEmpty()) {
                                           ChatChannels.sendDebugMessage(player, Component.text("Blank title, compensation cancelled", NamedTextColor.RED));
                                           return null;
                                       }
                                       new BukkitRunnable() {
                                           @Override
                                           public void run() {
                                               compensate(player, compensation, compensatedPlayers, title);
                                           }
                                       }.runTaskLater(Warlords.getInstance(), 1);
                                       return null;
                                   }).build().open(player);
                        } catch (SignGUIVersionException ex) {
                            ChatUtils.MessageType.WARLORDS.sendErrorMessage(ex);
                        }
                    } else {
                        compensate(player, compensation, compensatedPlayers, null);
                    }
                }
        );
        menu.openForPlayer(player);
    }

    private static List<Component> getPlayerListLore(List<CompensatedPlayer> compensatedPlayers) {
        List<Component> lore = new ArrayList<>();
        compensatedPlayers.stream()
                          .limit(MAX_LISTED_PLAYERS)
                          .forEach(compensatedPlayer -> lore.add(Component.text(" - ", NamedTextColor.GRAY)
                                                                          .append(Component.text(compensatedPlayer.name(), NamedTextColor.AQUA))));
        int unlisted = compensatedPlayers.size() - lore.size();
        if (unlisted > 0) {
            lore.add(Component.text(" ... and " + unlisted + " more", NamedTextColor.GRAY));
        }
        return lore;
    }

    public static void compensate(Player player, LinkedHashMap<Spendable, Long> compensation, List<CompensatedPlayer> compensatedPlayers, String title) {
        // first, so it can't be confirmed again while the players load
        player.closeInventory();
        Query query = new Query(Criteria.where("uuid").in(compensatedPlayers.stream().map(CompensatedPlayer::uuid).toList()));
        runWithDatabase(player,
                () -> DatabaseManager.loadPlayers(query, PlayersCollections.LIFETIME),
                databasePlayers -> {
                    if (databasePlayers.isEmpty()) {
                        ChatChannels.sendDebugMessage(player, Component.text("No players to compensate!", NamedTextColor.RED));
                        return;
                    }
                    compensateLoaded(player, compensation, databasePlayers, title);
                }
        );
    }

    private static void compensateLoaded(Player player, LinkedHashMap<Spendable, Long> compensation, List<DatabasePlayer> compensatedPlayers, String title) {
        ChatUtils.MessageType.WARLORDS.sendMessage(compensation.toString());
        ChatUtils.MessageType.WARLORDS.sendMessage(compensatedPlayers.toString());
        if (compensatedPlayers.size() == 1) {
            DatabasePlayer databasePlayer = compensatedPlayers.get(0);
            DatabasePlayerPvE pveStats = databasePlayer.getPveStats();
            if (title == null) {
                compensation.forEach((spendable, amount) -> spendable.addToPlayer(databasePlayer, amount));
            } else {
                pveStats.getCompensationRewards().add(new CompensationReward(compensation, title));
            }
            ChatChannels.playerSendMessage(player,
                    ChatChannels.DEBUG,
                    Component.text("Compensated ", NamedTextColor.GREEN)
                             .append(Component.text(String.valueOf(databasePlayer.getName()), NamedTextColor.AQUA))
                             .append(Component.text(title == null ? " directly" : " through the Rewards Inventory"))
                             .hoverEvent(HoverEvent.showText(
                                     compensation.entrySet()
                                                 .stream()
                                                 .map(currenciesValues ->
                                                         Component.text(" - ", NamedTextColor.GRAY)
                                                                  .append(currenciesValues.getKey().getCostColoredName(currenciesValues.getValue())))
                                                 .collect(Component.toComponent(Component.newline()))))
            );
            DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
        } else {
            for (DatabasePlayer databasePlayer : compensatedPlayers) {
                DatabasePlayerPvE pveStats = databasePlayer.getPveStats();
                if (title == null) {
                    compensation.forEach((spendable, amount) -> spendable.addToPlayer(databasePlayer, amount));
                } else {
                    pveStats.getCompensationRewards().add(new CompensationReward(compensation, title));
                }
                DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
            }
            ChatChannels.sendDebugMessage(player,
                    Component.text("All ", NamedTextColor.GREEN)
                             .append(Component.text(compensatedPlayers.size() + " players ", NamedTextColor.AQUA))
                             .append(Component.text("were given compensation" + (title == null ? " directly" : " through the Rewards Inventory")))
            );
        }
    }

    @Default
    public void openCompensateMenu(Player player) {
        ChatChannels.sendDebugMessage(player, Component.text("Finding players...", NamedTextColor.GREEN));
        runWithDatabase(player,
                CompensateCommand::findRecentPlayers,
                recentPlayers -> openCompensateMenu(player, new LinkedHashMap<>(), recentPlayers)
        );
    }

    /**
     * @return everyone who logged in within the last 30 days
     */
    private static List<CompensatedPlayer> findRecentPlayers() {
        Query query = new Query(Criteria.where("last_login").gt(Instant.now().minus(30, ChronoUnit.DAYS)));
        query.fields().include("uuid", "name");
        List<CompensatedPlayer> recentPlayers = new ArrayList<>();
        DatabaseManager.playerService.forEach(query, PlayersCollections.LIFETIME, databasePlayer -> {
            UUID uuid = databasePlayer.getUuid();
            if (uuid != null) {
                recentPlayers.add(new CompensatedPlayer(uuid, Objects.requireNonNullElse(databasePlayer.getName(), uuid.toString())));
            }
        });
        return recentPlayers;
    }

    /**
     * Runs the query off the main thread and gives its result to the action on the main thread, or tells the player that it failed.
     */
    private static <T> void runWithDatabase(Player player, Supplier<T> query, Consumer<T> action) {
        if (!DatabaseHealth.isOperational()) {
            ChatChannels.sendDebugMessage(player, Component.text("The database is unavailable", NamedTextColor.RED));
            return;
        }
        Warlords.newChain()
                .asyncFirst(() -> {
                    try {
                        return query.get();
                    } catch (Exception e) {
                        ChatUtils.MessageType.WARLORDS.sendErrorMessage(e);
                        return null;
                    }
                })
                .syncLast(result -> {
                    if (result == null) {
                        ChatChannels.sendDebugMessage(player, Component.text("Could not load players, nobody was compensated", NamedTextColor.RED));
                        return;
                    }
                    action.accept(result);
                })
                .execute();
    }

    /**
     * Someone to compensate, whose data is only loaded once the compensation is confirmed.
     */
    public record CompensatedPlayer(UUID uuid, String name) {
    }

}
