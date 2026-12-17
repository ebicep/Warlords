package com.ebicep.warlords.pve.events.advent;

import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.events.pojos.GameEvents;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.menu.Menu;
import com.ebicep.warlords.menu.generalmenu.WarlordsNewHotbarMenu;
import com.ebicep.warlords.util.bukkit.ItemBuilder;
import com.ebicep.warlords.util.java.DateUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static com.ebicep.warlords.menu.Menu.*;

public class AdventCalendarMenu {

    public static final ItemStack MENU_ICON = new ItemBuilder(Material.CHEST)
            .name(Component.text("Advent Calendar", NamedTextColor.RED))
            .lore(Component.text("Claim a festive reward every day of December!", NamedTextColor.GRAY))
            .get();

    public static void open(Player player) {
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(player);
        Menu menu = new Menu("Advent Calendar", 9 * 6);
        int year = AdventCalendar.getEventYear();

        menu.setItem(4, 0,
                new ItemBuilder(Material.SPRUCE_SAPLING)
                        .name(Component.text("Christmas Advent Calendar " + year, NamedTextColor.RED, TextDecoration.BOLD))
                        .lore(
                                Component.text("A new door opens every day at 10:00 UTC.", NamedTextColor.GRAY),
                                Component.text("Missed days can be claimed until Jan 7.", NamedTextColor.GRAY),
                                Component.empty(),
                                AdventCalendar.isExpired() ?
                                Component.text("The calendar has closed.", NamedTextColor.RED) :
                                Component.text("Closes in: ", NamedTextColor.GRAY)
                                         .append(Component.text(DateUtil.getTimeTill(AdventCalendar.getEndInstant(year), true, true, true, false),
                                                 NamedTextColor.GREEN
                                         ))
                        )
                        .get(),
                ACTION_DO_NOTHING
        );

        // days 1-24 in a 6x4 grid, Christmas + New Year on the right
        for (AdventCalendarReward reward : AdventCalendarReward.VALUES) {
            int x;
            int y;
            if (reward == AdventCalendarReward.CHRISTMAS) {
                x = 8;
                y = 2;
            } else if (reward == AdventCalendarReward.NEW_YEAR) {
                x = 8;
                y = 3;
            } else {
                int index = reward.day - 1;
                x = 1 + index % 6;
                y = 1 + index / 6;
            }
            menu.setItem(x, y, getDayItem(databasePlayer, reward, year), (m, e) -> {
                if (AdventCalendar.claim(player, databasePlayer, reward)) {
                    open(player);
                } else {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 500, 1f);
                }
            });
        }

        menu.setItem(8, 4,
                new ItemBuilder(Material.ENDER_CHEST)
                        .name(Component.text("Christmas Advent Shop", NamedTextColor.GREEN))
                        .lore(
                                Component.text("Spend the event points you earned", NamedTextColor.GRAY),
                                Component.text("in the Christmas Advent Arena.", NamedTextColor.GRAY)
                        )
                        .get(),
                (m, e) -> GameEvents.CHRISTMAS_ADVENT.openShopMenu(player)
        );

        List<AdventCalendarReward> claimable = AdventCalendar.getClaimable(databasePlayer);
        menu.setItem(3, 5, MENU_BACK, (m, e) -> WarlordsNewHotbarMenu.PvEMenu.openPvEMenu(player));
        menu.setItem(4, 5, MENU_CLOSE, ACTION_CLOSE_MENU);
        if (!claimable.isEmpty()) {
            menu.setItem(5, 5, CLAIM_ALL, (m, e) -> {
                AdventCalendar.claim(player, databasePlayer, AdventCalendar.getClaimable(databasePlayer));
                open(player);
            });
        }

        menu.openForPlayer(player);
    }

    private static ItemStack getDayItem(DatabasePlayer databasePlayer, AdventCalendarReward reward, int year) {
        boolean special = reward == AdventCalendarReward.CHRISTMAS || reward == AdventCalendarReward.NEW_YEAR;
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Rewards:", NamedTextColor.GRAY));
        reward.rewards.forEach((spendable, amount) -> lore.add(spendable.getCostColoredName(amount, " - ")));
        lore.add(Component.empty());

        ItemBuilder itemBuilder;
        NamedTextColor nameColor;
        if (AdventCalendar.isClaimed(databasePlayer, reward)) {
            itemBuilder = new ItemBuilder(Material.GREEN_STAINED_GLASS_PANE);
            nameColor = NamedTextColor.GREEN;
            lore.add(Component.text("Claimed", NamedTextColor.GREEN));
        } else if (AdventCalendar.isExpired()) {
            itemBuilder = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE);
            nameColor = NamedTextColor.GRAY;
            lore.add(Component.text("Expired", NamedTextColor.DARK_GRAY));
        } else if (AdventCalendar.isUnlocked(reward)) {
            itemBuilder = new ItemBuilder(special ? Material.ENDER_CHEST : Material.CHEST).glow();
            nameColor = NamedTextColor.GOLD;
            lore.add(Component.text("Click to claim!", NamedTextColor.YELLOW));
        } else {
            itemBuilder = new ItemBuilder(Material.RED_STAINED_GLASS_PANE);
            nameColor = NamedTextColor.RED;
            Instant unlock = AdventCalendar.getUnlockInstant(year, reward.day);
            lore.add(Component.text("Unlocks in: ", NamedTextColor.GRAY)
                              .append(Component.text(DateUtil.getTimeTill(unlock, true, true, true, false), NamedTextColor.RED)));
        }
        return itemBuilder
                .name(Component.text(reward.getDisplayName(), nameColor).decoration(TextDecoration.BOLD, special))
                .lore(lore)
                .amount(Math.min(reward.day, 64))
                .get();
    }
}
