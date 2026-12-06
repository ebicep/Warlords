package com.ebicep.warlords.pve.events.advent;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.events.player.DatabasePlayerFirstLoadEvent;
import com.ebicep.warlords.pve.Spendable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.*;
import java.util.*;

/**
 * Advent calendar timing + claiming. Day N unlocks Dec N 10:00 UTC (server reset), everything stays claimable
 * until Jan 8 10:00 UTC (end of the Jan 7 game day). Claims are keyed by event year (the December's year).
 */
public class AdventCalendar implements Listener {

    private static final int RESET_HOUR = 10;

    /**
     * @return the event year for the current moment: in January the event belongs to the previous year
     */
    public static int getEventYear() {
        return getEventYear(Instant.now());
    }

    public static int getEventYear(Instant instant) {
        // shift by reset hour so Jan 1 before 10 UTC still counts as previous game day (still previous year anyway)
        LocalDate date = instant.atOffset(ZoneOffset.UTC).minusHours(RESET_HOUR).toLocalDate();
        return date.getMonth() == Month.DECEMBER ? date.getYear() : date.getYear() - 1;
    }

    public static Instant getUnlockInstant(int year, int day) {
        return OffsetDateTime.of(year, 12, day, RESET_HOUR, 0, 0, 0, ZoneOffset.UTC).toInstant();
    }

    public static Instant getEndInstant(int year) {
        return OffsetDateTime.of(year + 1, 1, 8, RESET_HOUR, 0, 0, 0, ZoneOffset.UTC).toInstant();
    }

    public static boolean isActive() {
        int year = getEventYear();
        Instant now = Instant.now();
        return !now.isBefore(getUnlockInstant(year, 1)) && now.isBefore(getEndInstant(year));
    }

    public static boolean isUnlocked(AdventCalendarReward reward) {
        return !Instant.now().isBefore(getUnlockInstant(getEventYear(), reward.day));
    }

    public static boolean isExpired() {
        return !Instant.now().isBefore(getEndInstant(getEventYear()));
    }

    public static Set<Integer> getClaimedDays(DatabasePlayer databasePlayer) {
        return databasePlayer.getPveStats()
                             .getAdventCalendarClaimed()
                             .getOrDefault(getEventYear(), Collections.emptySet());
    }

    public static boolean isClaimed(DatabasePlayer databasePlayer, AdventCalendarReward reward) {
        return getClaimedDays(databasePlayer).contains(reward.day);
    }

    public static boolean isClaimable(DatabasePlayer databasePlayer, AdventCalendarReward reward) {
        return isActive() && isUnlocked(reward) && !isClaimed(databasePlayer, reward);
    }

    public static List<AdventCalendarReward> getClaimable(DatabasePlayer databasePlayer) {
        List<AdventCalendarReward> claimable = new ArrayList<>();
        for (AdventCalendarReward reward : AdventCalendarReward.VALUES) {
            if (isClaimable(databasePlayer, reward)) {
                claimable.add(reward);
            }
        }
        return claimable;
    }

    /**
     * @return true if claimed
     */
    public static boolean claim(Player player, DatabasePlayer databasePlayer, AdventCalendarReward reward) {
        return claim(player, databasePlayer, Collections.singletonList(reward));
    }

    /**
     * Claims every given reward that is still claimable, then saves once and sends one summary.
     *
     * @return true if at least one reward was claimed
     */
    public static boolean claim(Player player, DatabasePlayer databasePlayer, List<AdventCalendarReward> rewards) {
        LinkedHashMap<Spendable, Long> total = new LinkedHashMap<>();
        List<AdventCalendarReward> claimed = new ArrayList<>();
        Set<Integer> claimedDays = databasePlayer.getPveStats()
                                                 .getAdventCalendarClaimed()
                                                 .computeIfAbsent(getEventYear(), k -> new HashSet<>());
        for (AdventCalendarReward reward : rewards) {
            if (!isActive() || !isUnlocked(reward) || claimedDays.contains(reward.day)) {
                continue;
            }
            claimedDays.add(reward.day);
            claimed.add(reward);
            reward.rewards.forEach((spendable, amount) -> {
                spendable.addToPlayer(databasePlayer, amount);
                total.merge(spendable, amount, Long::sum);
            });
        }
        if (claimed.isEmpty()) {
            return false;
        }
        DatabaseManager.queueUpdatePlayerAsync(databasePlayer);

        String claimedName = claimed.size() == 1 ? claimed.get(0).getDisplayName() : claimed.size() + " days";
        player.sendMessage(Component.text("Advent Calendar", NamedTextColor.RED, TextDecoration.BOLD)
                                    .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                                    .append(Component.text("You claimed ", NamedTextColor.GREEN))
                                    .append(Component.text(claimedName, NamedTextColor.GOLD))
                                    .append(Component.text(" and received:", NamedTextColor.GREEN)));
        total.forEach((spendable, amount) -> player.sendMessage(Component.text(" + ", NamedTextColor.DARK_GRAY)
                                                                         .append(spendable.getCostColoredName(amount))));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 500, 2f);
        return true;
    }

    @EventHandler
    public void onDatabasePlayerFirstLoad(DatabasePlayerFirstLoadEvent event) {
        if (!isActive()) {
            return;
        }
        Player player = event.getPlayer();
        DatabasePlayer databasePlayer = event.getDatabasePlayer();
        int claimable = getClaimable(databasePlayer).size();
        if (claimable == 0) {
            return;
        }
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    return;
                }
                player.sendMessage(Component.text("Advent Calendar", NamedTextColor.RED, TextDecoration.BOLD)
                                            .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                                            .append(Component.text("You have ", NamedTextColor.GREEN))
                                            .append(Component.text(claimable, NamedTextColor.GOLD))
                                            .append(Component.text(" unclaimed day" + (claimable == 1 ? "" : "s") + "! ", NamedTextColor.GREEN))
                                            .append(Component.text("[Open]", NamedTextColor.YELLOW, TextDecoration.BOLD))
                                            .hoverEvent(HoverEvent.showText(Component.text("Click to open the Advent Calendar", NamedTextColor.GRAY)))
                                            .clickEvent(ClickEvent.runCommand("/advent")));
            }
        }.runTaskLater(Warlords.getInstance(), 40);
    }
}
