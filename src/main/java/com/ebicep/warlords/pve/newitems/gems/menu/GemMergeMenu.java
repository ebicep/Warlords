package com.ebicep.warlords.pve.newitems.gems.menu;

import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.menu.Menu;
import com.ebicep.warlords.pve.PvEUtils;
import com.ebicep.warlords.pve.Spendable;
import com.ebicep.warlords.pve.newitems.NewItemsUtils;
import com.ebicep.warlords.pve.newitems.gems.Gem;
import com.ebicep.warlords.pve.newitems.gems.GemTier;
import com.ebicep.warlords.util.bukkit.ItemBuilder;
import com.ebicep.warlords.util.bukkit.WordWrap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Merging works by placing {@link GemTier#MERGE_AMOUNT} identical gemstones into the merge slots. Placed gems are only
 * reserved by this menu and are not taken from the player until the merge is confirmed, so closing the menu loses nothing.
 */
public class GemMergeMenu {

    private static final int FIRST_MERGE_SLOT_COLUMN = 2;
    private static final int MERGE_SLOT_ROW = 1;
    private static final int RESULT_COLUMN = 6;
    private static final int GEM_LIST_START_ROW = 3;
    private static final int GEM_LIST_ROWS = 2;
    private static final int NAV_ROW = 5;
    private static final List<Component> PLACE_HINT = List.of(Component.textOfChildren(
            Component.text("CLICK ", NamedTextColor.YELLOW, TextDecoration.BOLD),
            Component.text("to place into a merge slot", NamedTextColor.GRAY)
    ));

    public static void open(Player player) {
        open(player, null);
    }

    /**
     * @param onBack where the back button leads, or null to close the menu instead
     */
    public static void open(Player player, @Nullable Runnable onBack) {
        open(player, onBack, new Gem[GemTier.MERGE_AMOUNT], 0);
    }

    private static void open(Player player, @Nullable Runnable onBack, Gem[] mergeSlots, int page) {
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(player);
        dropUnownedGems(databasePlayer, mergeSlots);
        Menu menu = new Menu("Merge Gemstones", 9 * 6);

        for (int i = 0; i < mergeSlots.length; i++) {
            int slotIndex = i;
            Gem placed = mergeSlots[i];
            if (placed == null) {
                menu.setItem(FIRST_MERGE_SLOT_COLUMN + i, MERGE_SLOT_ROW, emptyMergeSlotItem(i), Menu.ACTION_DO_NOTHING);
            } else {
                menu.setItem(FIRST_MERGE_SLOT_COLUMN + i, MERGE_SLOT_ROW,
                        GemInventoryMenu.gemItem(placed, List.of(Component.textOfChildren(
                                Component.text("CLICK ", NamedTextColor.YELLOW, TextDecoration.BOLD),
                                Component.text("to take this gemstone out", NamedTextColor.GRAY)
                        ))),
                        (m, e) -> {
                            mergeSlots[slotIndex] = null;
                            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 2, 0.8f);
                            open(player, onBack, mergeSlots, page);
                        }
                );
            }
        }

        menu.setItem(FIRST_MERGE_SLOT_COLUMN + mergeSlots.length, MERGE_SLOT_ROW,
                new ItemBuilder(Material.ARROW).name(Component.text("Merges into", NamedTextColor.GRAY)).get(),
                Menu.ACTION_DO_NOTHING
        );

        Gem input = getPlacedGem(mergeSlots);
        boolean full = countPlaced(mergeSlots) == mergeSlots.length;
        menu.setItem(RESULT_COLUMN, MERGE_SLOT_ROW, resultItem(input), Menu.ACTION_DO_NOTHING);
        menu.setItem(RESULT_COLUMN, MERGE_SLOT_ROW + 1, mergeButton(input, full), (m, e) -> {
            if (input == null || !full) {
                player.sendMessage(Component.text("Place " + GemTier.MERGE_AMOUNT + " identical gemstones to merge them!", NamedTextColor.RED));
                return;
            }
            LinkedHashMap<Spendable, Long> cost = input.getMergeCost();
            if (cost == null || !PvEUtils.hasEnough(player, databasePlayer, cost, "to merge these gemstones")) {
                return;
            }
            openConfirmation(player, databasePlayer, input, cost, onBack, mergeSlots, page);
        });

        Map<Gem, Integer> reserved = new EnumMap<>(Gem.class);
        for (Gem gem : mergeSlots) {
            if (gem != null) {
                reserved.merge(gem, 1, Integer::sum);
            }
        }
        List<Gem> available = GemInventoryMenu.expandOwned(databasePlayer, reserved);
        GemInventoryMenu.renderPage(menu, available, GEM_LIST_START_ROW, GEM_LIST_ROWS, NAV_ROW, page, PLACE_HINT,
                (gem, m, e) -> {
                    if (place(player, mergeSlots, gem)) {
                        player.playSound(player.getLocation(), Sound.BLOCK_STONE_BUTTON_CLICK_ON, 2, 1.5f);
                        open(player, onBack, mergeSlots, page);
                    }
                },
                newPage -> open(player, onBack, mergeSlots, newPage)
        );

        if (onBack == null) {
            menu.setItem(4, NAV_ROW, Menu.MENU_CLOSE, Menu.ACTION_CLOSE_MENU);
        } else {
            menu.setItem(4, NAV_ROW, Menu.MENU_BACK, (m, e) -> onBack.run());
        }
        menu.openForPlayer(player);
    }

    /**
     * @return whether the gem was placed
     */
    private static boolean place(Player player, Gem[] mergeSlots, Gem gem) {
        if (gem.getMergeResult() == null) {
            player.sendMessage(Component.text(gem.getName() + " is already the highest tier!", NamedTextColor.RED));
            return false;
        }
        Gem placed = getPlacedGem(mergeSlots);
        if (placed != null && placed != gem) {
            player.sendMessage(Component.text("All merge slots must hold the same gemstone!", NamedTextColor.RED));
            return false;
        }
        for (int i = 0; i < mergeSlots.length; i++) {
            if (mergeSlots[i] == null) {
                mergeSlots[i] = gem;
                return true;
            }
        }
        player.sendMessage(Component.text("The merge slots are full!", NamedTextColor.RED));
        return false;
    }

    /**
     * Clears placed gems the player no longer owns enough of, e.g. after socketing one elsewhere.
     */
    private static void dropUnownedGems(DatabasePlayer databasePlayer, Gem[] mergeSlots) {
        Map<Gem, Integer> counted = new EnumMap<>(Gem.class);
        for (int i = 0; i < mergeSlots.length; i++) {
            Gem gem = mergeSlots[i];
            if (gem == null) {
                continue;
            }
            int used = counted.merge(gem, 1, Integer::sum);
            if (used > gem.getFromPlayer(databasePlayer)) {
                mergeSlots[i] = null;
            }
        }
    }

    @Nullable
    private static Gem getPlacedGem(Gem[] mergeSlots) {
        for (Gem gem : mergeSlots) {
            if (gem != null) {
                return gem;
            }
        }
        return null;
    }

    private static int countPlaced(Gem[] mergeSlots) {
        int count = 0;
        for (Gem gem : mergeSlots) {
            if (gem != null) {
                count++;
            }
        }
        return count;
    }

    private static ItemStack emptyMergeSlotItem(int slot) {
        return new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE)
                .name(Component.text("Merge Slot " + (slot + 1), NamedTextColor.GRAY))
                .lore(WordWrap.wrap(Component.text("Click a gemstone below to place it here. All " + GemTier.MERGE_AMOUNT +
                        " slots must hold the same gemstone.", NamedTextColor.GRAY), 160))
                .get();
    }

    private static ItemStack resultItem(@Nullable Gem input) {
        if (input == null || input.getMergeResult() == null) {
            return new ItemBuilder(Material.BARRIER)
                    .name(Component.text("No Result", NamedTextColor.RED))
                    .lore(WordWrap.wrap(Component.text("Place gemstones into the merge slots to see what they merge into.",
                            NamedTextColor.GRAY
                    ), 160))
                    .get();
        }
        return input.getMergeResult().getDisplayItem();
    }

    private static ItemStack mergeButton(@Nullable Gem input, boolean full) {
        List<Component> lore = new ArrayList<>();
        if (input == null) {
            lore.addAll(WordWrap.wrap(Component.text("Place " + GemTier.MERGE_AMOUNT + " identical gemstones to merge them into the next tier.",
                    NamedTextColor.GRAY
            ), 160));
        } else {
            lore.addAll(WordWrap.wrap(Component.text("Merge " + GemTier.MERGE_AMOUNT + "x ", NamedTextColor.GRAY)
                                               .append(input.getColoredName())
                                               .append(Component.text(" into ", NamedTextColor.GRAY))
                                               .append(input.getMergeResult().getColoredName())
                                               .append(Component.text(".", NamedTextColor.GRAY)), 160));
        }
        lore.addAll(PvEUtils.getCostLore(Gem.MERGE_COST, true));
        lore.add(Component.empty());
        if (full) {
            lore.add(Component.text("Click to merge", NamedTextColor.YELLOW));
        } else {
            lore.add(Component.text("Fill all " + GemTier.MERGE_AMOUNT + " merge slots first", NamedTextColor.RED));
        }
        return new ItemBuilder(full ? Material.ANVIL : Material.CHIPPED_ANVIL)
                .name(Component.text("Merge Gemstones", full ? NamedTextColor.GREEN : NamedTextColor.GRAY))
                .lore(lore)
                .get();
    }

    private static void openConfirmation(
            Player player,
            DatabasePlayer databasePlayer,
            Gem gem,
            LinkedHashMap<Spendable, Long> cost,
            @Nullable Runnable onBack,
            Gem[] mergeSlots,
            int page
    ) {
        Gem result = gem.getMergeResult();
        List<Component> confirmLore = new ArrayList<>(WordWrap.wrap(
                Component.text("Merge into ", NamedTextColor.GRAY)
                         .append(result.getColoredName())
                         .append(Component.text(".", NamedTextColor.GRAY)),
                160
        ));
        confirmLore.addAll(PvEUtils.getCostLore(cost, true));

        Menu.openConfirmationMenu(player,
                "Confirm Merge",
                3,
                confirmLore,
                Menu.GO_BACK,
                (m, e) -> {
                    if (!PvEUtils.hasEnough(player, databasePlayer, cost, "to merge these gemstones")) {
                        return;
                    }
                    cost.forEach((spendable, amount) -> spendable.subtractFromPlayer(databasePlayer, amount));
                    result.addToPlayer(databasePlayer, 1);
                    DatabaseManager.queueUpdatePlayerAsync(databasePlayer);

                    NewItemsUtils.sendItemMessage(player, Component.text("You merged ", NamedTextColor.GRAY)
                                                                   .append(Component.text(GemTier.MERGE_AMOUNT + "x ", NamedTextColor.GRAY))
                                                                   .append(gem.getColoredName())
                                                                   .append(Component.text(" into ", NamedTextColor.GRAY))
                                                                   .append(result.getColoredName())
                    );
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 500, 2);
                    open(player, onBack, new Gem[GemTier.MERGE_AMOUNT], page);
                },
                (m, e) -> open(player, onBack, mergeSlots, page),
                (m) -> m.setItem(4, 1, result.getDisplayItem(), Menu.ACTION_DO_NOTHING)
        );
    }

}
