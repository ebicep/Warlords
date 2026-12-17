package com.ebicep.warlords.game.option.pve.wavedefense.events.modes;

import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.Option;
import com.ebicep.warlords.game.option.marker.scoreboard.ScoreboardHandler;
import com.ebicep.warlords.game.option.marker.scoreboard.SimpleScoreboardHandler;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.chat.ChatUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class GlacialDefianceOption implements Option {

    private int snowmenKilled = 0;
    private int bossesKilled = 0;

    @Override
    public void register(@Nonnull Game game) {
        SimpleScoreboardHandler scoreboard = new SimpleScoreboardHandler(5, "wave") {
            @Nonnull
            @Override
            public List<Component> computeLines(@Nullable WarlordsPlayer player) {
                return List.of(Component.text("Snowmen Killed: ").append(Component.text(snowmenKilled, NamedTextColor.AQUA)));
            }
        };
        game.registerGameMarker(ScoreboardHandler.class, scoreboard);
        game.registerEvents(new Listener() {
            @EventHandler(ignoreCancelled = true)
            public void onDeath(WarlordsDeathEvent event) {
                if (!(event.getWarlordsEntity() instanceof WarlordsNPC npc) || npc.getMob() == null || event.getKiller() == npc) {
                    return;
                }
                Mob mob = npc.getMob().getMobRegistry();
                if (mob == Mob.SNOWMAN || mob == Mob.FRENZIED_SNOWMAN || mob == Mob.VOLATILE_SNOWMAN) {
                    snowmenKilled++;
                } else if (mob == Mob.ABOMINABLE_SNOWMAN) {
                    bossesKilled++;
                } else {
                    return;
                }
                scoreboard.markChanged();
            }
        });
    }

    @Override
    public void sendEventStatsMessage(@Nonnull Game game, @Nonnull Player player) {
        ChatUtils.sendMessage(player,
                true,
                Component.text("Snowmen Killed: ", NamedTextColor.WHITE)
                         .append(Component.text(snowmenKilled, NamedTextColor.GOLD))
        );
        ChatUtils.sendMessage(player,
                true,
                Component.text("Abominable Snowmen Killed: ", NamedTextColor.WHITE)
                         .append(Component.text(bossesKilled, NamedTextColor.GOLD))
        );
    }

}
