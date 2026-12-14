package com.ebicep.warlords.player.ingame.clicks;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.bukkit.plugin.Plugin;

/**
 * Feeds each player's {@link ClickTracker}. Runs off the main thread and only observes.
 */
public class ClickPacketListener extends PacketAdapter {

    public ClickPacketListener(Plugin plugin) {
        super(plugin, ListenerPriority.MONITOR,
                PacketType.Play.Client.ARM_ANIMATION,
                PacketType.Play.Client.USE_ENTITY,
                PacketType.Play.Client.USE_ITEM,
                PacketType.Play.Client.USE_ITEM_ON,
                PacketType.Play.Client.BLOCK_DIG,
                PacketType.Play.Client.CLIENT_TICK_END
        );
    }

    @Override
    public void onPacketReceiving(PacketEvent event) {
        if (event.isPlayerTemporary() || !(Warlords.getPlayer(event.getPlayer().getUniqueId()) instanceof WarlordsPlayer warlordsPlayer)) {
            return;
        }
        ClickTracker tracker = warlordsPlayer.getClickTracker();
        long now = System.nanoTime() / 1_000_000;
        Object packet = event.getPacket().getHandle();
        if (packet instanceof ServerboundClientTickEndPacket) {
            tracker.tickEnd(now);
        } else if (packet instanceof ServerboundSwingPacket swing) {
            if (swing.getHand() == InteractionHand.MAIN_HAND) {
                tracker.swing(now);
            }
        } else if (packet instanceof ServerboundUseItemPacket useItem) {
            tracker.use(ClickTracker.UseType.USE_ITEM, useItem.getHand() == InteractionHand.MAIN_HAND, now);
        } else if (packet instanceof ServerboundUseItemOnPacket useItemOn) {
            tracker.use(ClickTracker.UseType.USE_ITEM_ON, useItemOn.getHand() == InteractionHand.MAIN_HAND, now);
        } else if (packet instanceof ServerboundInteractPacket interact) {
            interact.dispatch(new ServerboundInteractPacket.Handler() {
                @Override
                public void onInteraction(InteractionHand hand) {
                    tracker.use(ClickTracker.UseType.INTERACT, hand == InteractionHand.MAIN_HAND, now);
                }

                @Override
                public void onInteraction(InteractionHand hand, Vec3 location) {
                    tracker.use(ClickTracker.UseType.INTERACT_AT, hand == InteractionHand.MAIN_HAND, now);
                }

                @Override
                public void onAttack() {
                }
            });
        } else if (packet instanceof ServerboundPlayerActionPacket action) {
            if (action.getAction() == ServerboundPlayerActionPacket.Action.DROP_ITEM
                    || action.getAction() == ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS
            ) {
                tracker.drop(now);
            }
        }
    }

}
