package com.ebicep.warlords.pve.events.advent;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

@CommandAlias("advent|adventcalendar")
public class AdventCalendarCommand extends BaseCommand {

    @Default
    @Description("Opens the Christmas Advent Calendar")
    public void open(Player player) {
        if (!AdventCalendar.isActive()) {
            player.sendMessage(Component.text("The Advent Calendar is only available from Dec 1 to Jan 7.", NamedTextColor.RED));
            return;
        }
        AdventCalendarMenu.open(player);
    }
}
