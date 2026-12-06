package com.ebicep.warlords.pve.newitems.gems.menu;

import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.menu.Menu;
import com.ebicep.warlords.pve.newitems.gems.Gem;
import com.ebicep.warlords.pve.newitems.gems.GemTier;
import com.ebicep.warlords.pve.newitems.gems.GemType;
import com.ebicep.warlords.util.bukkit.ItemBuilder;
import com.ebicep.warlords.util.bukkit.WordWrap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * Shows gems the way items are shown: every owned gem gets its own slot, so owning 3 of a gem fills 3 slots.
 * Gems are still stored as counts, they are only expanded here.
 */
public class GemInventoryMenu {

    @FunctionalInterface
    public interface GemClickHandler {
        void onClick(Gem gem, Menu menu, InventoryClickEvent event);
    }

    /**
     * Opens the gem inventory for browsing only.
     */
    public static void open(Player player, @Nullable Runnable onBack) {
        open(player, "Gemstones", gem -> true, Collections.emptyList(), (gem, m, e) -> {}, onBack, 0);
    }

    /**
     * @param filter    which gems are listed
     * @param clickHint lore added under each gem, describing what clicking it does
     * @param onClick   called with the clicked gem
     * @param onBack    where the back button leads, or null to close the menu instead
     */
    public static void open(
            Player player,
            String title,
            Predicate<Gem> filter,
            List<Component> clickHint,
            GemClickHandler onClick,
            @Nullable Runnable onBack,
            int page
    ) {
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(player);
        List<Gem> gems = expandOwned(databasePlayer, Collections.emptyMap(), filter);

        Menu menu = new Menu(title, 9 * 6);
        if (gems.isEmpty()) {
            menu.setItem(4, 2,
                    new ItemBuilder(Material.BARRIER)
                            .name(Component.text("No Gemstones", NamedTextColor.RED))
                            .lore(WordWrap.wrap(Component.text("You do not own any gemstones. Gemstones are earned from raid reward caches.",
                                    NamedTextColor.GRAY
                            ), 160))
                            .get(),
                    Menu.ACTION_DO_NOTHING
            );
        }
        renderPage(menu, gems, 0, 5, 5, page, clickHint, onClick,
                newPage -> open(player, title, filter, clickHint, onClick, onBack, newPage)
        );

        if (onBack == null) {
            menu.setItem(4, 5, Menu.MENU_CLOSE, Menu.ACTION_CLOSE_MENU);
        } else {
            menu.setItem(4, 5, Menu.MENU_BACK, (m, e) -> onBack.run());
        }
        menu.openForPlayer(player);
    }

    public static List<Gem> expandOwned(DatabasePlayer databasePlayer, Map<Gem, Integer> reserved) {
        return expandOwned(databasePlayer, reserved, gem -> true);
    }

    /**
     * The returned list is a read-only view that holds one count per gem rather than one entry per gem, so large gem
     * counts cost no extra memory. Only the page being shown is ever looked up.
     *
     * @param reserved gems to leave out, e.g. ones already placed in another slot of a menu
     * @param filter   which gems are listed
     * @return one entry per owned gem, grouped by type and highest tier first
     */
    public static List<Gem> expandOwned(DatabasePlayer databasePlayer, Map<Gem, Integer> reserved, Predicate<Gem> filter) {
        List<Gem> runGems = new ArrayList<>();
        List<Long> runEnds = new ArrayList<>();
        long total = 0;
        for (GemType type : GemType.VALUES) {
            for (int tierIndex = GemTier.VALUES.length - 1; tierIndex >= 0; tierIndex--) {
                Gem gem = Gem.of(type, GemTier.VALUES[tierIndex]);
                if (!filter.test(gem)) {
                    continue;
                }
                long amount = databasePlayer.getPveStats().getGems(gem) - reserved.getOrDefault(gem, 0);
                if (amount <= 0) {
                    continue;
                }
                total = Math.min(total + Math.min(amount, Integer.MAX_VALUE), Integer.MAX_VALUE);
                runGems.add(gem);
                runEnds.add(total);
            }
        }
        int size = (int) total;
        return new AbstractList<>() {
            @Override
            public Gem get(int index) {
                if (index < 0 || index >= size) {
                    throw new IndexOutOfBoundsException(index);
                }
                for (int run = 0; run < runEnds.size(); run++) {
                    if (index < runEnds.get(run)) {
                        return runGems.get(run);
                    }
                }
                throw new IndexOutOfBoundsException(index);
            }

            @Override
            public int size() {
                return size;
            }
        };
    }

    /**
     * Places one page of gems into the given rows, with previous/next page buttons on the navigation row.
     */
    static void renderPage(
            Menu menu,
            List<Gem> gems,
            int startRow,
            int rowCount,
            int navRow,
            int page,
            List<Component> clickHint,
            GemClickHandler onClick,
            IntConsumer openPage
    ) {
        int perPage = rowCount * 9;
        int lastPage = Math.max(0, (gems.size() - 1) / perPage);
        int currentPage = Math.max(0, Math.min(page, lastPage));
        int start = currentPage * perPage;
        for (int i = 0; i < perPage && start + i < gems.size(); i++) {
            Gem gem = gems.get(start + i);
            menu.setItem(i % 9, startRow + i / 9, gemItem(gem, clickHint), (m, e) -> onClick.onClick(gem, m, e));
        }
        if (currentPage > 0) {
            menu.setItem(0, navRow, pageButton("Previous Page", currentPage), (m, e) -> openPage.accept(currentPage - 1));
        }
        if (currentPage < lastPage) {
            menu.setItem(8, navRow, pageButton("Next Page", currentPage + 2), (m, e) -> openPage.accept(currentPage + 1));
        }
    }

    static ItemStack gemItem(Gem gem, List<Component> extraLore) {
        ItemBuilder builder = new ItemBuilder(gem.getDisplayItem());
        if (!extraLore.isEmpty()) {
            builder.addLore(Component.empty());
            builder.addLore(extraLore);
        }
        return builder.get();
    }

    private static ItemStack pageButton(String name, int targetPage) {
        return new ItemBuilder(Material.ARROW)
                .name(Component.text(name, NamedTextColor.GREEN))
                .lore(Component.text("Page " + targetPage, NamedTextColor.YELLOW))
                .get();
    }

}
