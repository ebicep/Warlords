package com.ebicep.warlords.honorifics;

import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.menu.Menu;
import com.ebicep.warlords.permissions.Permissions;
import com.ebicep.warlords.player.general.ExperienceManager;
import com.ebicep.warlords.util.bukkit.ItemBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Lets players pick their prestige emblem and (supporters) bold their prestige prefix.
 */
public final class PrestigePrefixMenu {

    private PrestigePrefixMenu() {
    }

    /**
     * @param back reopens the menu this was opened from, or null to show no back button
     */
    public static void open(Player player, @Nullable Runnable back) {
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(player);
        HonorificProfile profile = HonorificManager.getProfile(player);
        boolean hasPatreon = Permissions.isPatreon(player);
        HonorificMenu.validatePatreonAccess(player, profile);
        int highestPrestige = HonorificManager.getHighestPrestige(databasePlayer);
        Menu menu = new Menu("Prestige Prefix", 9 * 5);

        menu.setItem(4, 0, new ItemBuilder(Material.NAME_TAG)
                .name(Component.text("Prestige Prefix Preview", NamedTextColor.GOLD))
                .lore(Component.text("Current: ", NamedTextColor.GRAY).append(getPreview(databasePlayer)),
                        Component.empty(),
                        Component.text("Emblems unlock from your highest", NamedTextColor.GRAY),
                        Component.text("prestige on any spec, but each spec", NamedTextColor.GRAY),
                        Component.text("only shows emblems it has reached.", NamedTextColor.GRAY))
                .get(), Menu.ACTION_DO_NOTHING);

        // Auto (null) + every emblem
        List<PrestigeEmblem> options = new ArrayList<>();
        options.add(null);
        options.addAll(List.of(PrestigeEmblem.VALUES));
        for (int i = 0; i < options.size(); i++) {
            PrestigeEmblem emblem = options.get(i);
            boolean unlocked = emblem == null || emblem.isUnlocked(highestPrestige);
            boolean selected = profile.getSelectedPrestigeEmblem() == emblem;
            ItemBuilder builder;
            List<Component> lore = new ArrayList<>();
            if (emblem == null) {
                builder = new ItemBuilder(Material.COMPASS)
                        .name(Component.text("Auto", NamedTextColor.AQUA));
                lore.add(Component.text("Show the best emblem each spec has reached.", NamedTextColor.GRAY));
            } else {
                int milestone = emblem.getMilestone();
                String symbol = emblem.getSymbol().isEmpty() ? "" : emblem.getSymbol() + " ";
                builder = new ItemBuilder(emblem.getIcon())
                        .name(Component.text(symbol + emblem.getDisplayName(), unlocked ? NamedTextColor.AQUA : NamedTextColor.GRAY));
                lore.add(Component.text("Preview: ", NamedTextColor.GRAY)
                        .append(ExperienceManager.getPrestigeLevelString(Math.max(milestone, 1), emblem, false)));
                if (milestone > 0) {
                    lore.add(Component.text("Unlocked at Prestige " + milestone + ".", NamedTextColor.GRAY));
                }
            }
            lore.add(Component.empty());
            if (selected) {
                lore.add(Component.text("SELECTED", NamedTextColor.GREEN, TextDecoration.BOLD));
            } else if (unlocked) {
                lore.add(Component.text("UNLOCKED", NamedTextColor.AQUA, TextDecoration.BOLD));
                lore.add(Component.text("Click to select", NamedTextColor.YELLOW));
            } else {
                lore.add(Component.text("LOCKED", NamedTextColor.RED, TextDecoration.BOLD));
                lore.add(Component.text("Reach Prestige " + emblem.getMilestone() + " on any spec", NamedTextColor.RED));
            }
            builder.lore(lore);
            if (selected) {
                builder.glow();
            }
            menu.setItem(1 + i % 7, 1 + i / 7, builder.get(), (m, event) -> {
                if (unlocked) {
                    if (profile.selectPrestigeEmblem(emblem, HonorificManager.getHighestPrestige(databasePlayer))) {
                        HonorificMenu.saveAndRefresh(player);
                    }
                } else {
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 0.7f);
                }
                open(player, back);
            });
        }

        boolean bold = profile.isBoldPrestigePrefix();
        List<Component> boldLore = new ArrayList<>();
        boldLore.add(Component.text("Make your prestige prefix bold.", NamedTextColor.GRAY));
        boldLore.add(Component.empty());
        boldLore.add(Component.text("SUPPORTER EXCLUSIVE", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        boldLore.add(Component.empty());
        if (hasPatreon) {
            boldLore.add(bold
                         ? Component.text("ENABLED", NamedTextColor.GREEN, TextDecoration.BOLD)
                         : Component.text("DISABLED", NamedTextColor.RED, TextDecoration.BOLD));
            boldLore.add(Component.text("Click to toggle", NamedTextColor.YELLOW));
        } else {
            boldLore.add(Component.text("Requires the Supporter rank", NamedTextColor.RED));
        }
        ItemBuilder boldItem = new ItemBuilder(Material.ANVIL)
                .name(Component.text("Bold Prefix", NamedTextColor.GREEN, TextDecoration.BOLD))
                .lore(boldLore);
        if (bold) {
            boldItem.glow();
        }
        menu.setItem(4, 3, boldItem.get(), (m, event) -> {
            if (Permissions.isPatreon(player)) {
                profile.setBoldPrestigePrefix(!profile.isBoldPrestigePrefix(), true);
                HonorificMenu.saveAndRefresh(player);
            } else {
                player.sendMessage(Component.text("A bold prestige prefix requires the Supporter rank.", NamedTextColor.RED));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 0.7f);
            }
            open(player, back);
        });

        if (back != null) {
            menu.setItem(3, 4, Menu.MENU_BACK, (m, event) -> back.run());
        }
        menu.setItem(4, 4, Menu.MENU_CLOSE, Menu.ACTION_CLOSE_MENU);
        menu.addBorder(Menu.GRAY_EMPTY_PANE, true);
        menu.openForPlayer(player);
    }

    public static Component getPreview(DatabasePlayer databasePlayer) {
        return ExperienceManager.getPrestigeLevelString(databasePlayer.getUuid(), databasePlayer.getLastSpec());
    }
}
