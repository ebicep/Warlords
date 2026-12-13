package com.ebicep.warlords.events;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.ebicep.warlords.LobbyWorld;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.abilities.SoulShackle;
import com.ebicep.warlords.abilities.UndyingArmy;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractTimeWarp;
import com.ebicep.warlords.commands.debugcommands.misc.AdminCommand;
import com.ebicep.warlords.commands.debugcommands.misc.MuteCommand;
import com.ebicep.warlords.database.DatabaseHealth;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGameBase;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.general.FutureMessage;
import com.ebicep.warlords.events.player.DatabasePlayerFirstLoadEvent;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.pvp.MountOption;
import com.ebicep.warlords.game.GameAddon;
import com.ebicep.warlords.game.GameManager;
import com.ebicep.warlords.game.option.marker.FlagHolder;
import com.ebicep.warlords.game.state.PreLobbyState;
import com.ebicep.warlords.leaderboards.GuildLeaderboards;
import com.ebicep.warlords.menu.PlayerHotBarItemListener;
import com.ebicep.warlords.permissions.Permissions;
import com.ebicep.warlords.player.general.CustomScoreboard;
import com.ebicep.warlords.player.general.ExperienceManager;
import com.ebicep.warlords.player.general.settings.HotkeyMode;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.AbstractCooldown;
import com.ebicep.warlords.player.ingame.instances.InstanceBuilder;
import com.ebicep.warlords.player.ingame.instances.InstanceFlags;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.player.ingame.motionsystem.speed.BaseToWalkingSpeedValueModifier;
import com.ebicep.warlords.pve.mobs.flags.Unsilencable;
import com.ebicep.warlords.pve.weapons.AbstractWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.util.bukkit.HeadUtils;
import com.ebicep.warlords.util.bukkit.LocationUtils;
import com.ebicep.warlords.util.chat.ChatChannels;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.connection.PlayerLoginConnection;
import io.papermc.paper.event.connection.PlayerConnectionValidateLoginEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Instant;
import java.util.*;

public class WarlordsEvents implements Listener {

    @EventHandler
    public static void onPlayerPreLogin(AsyncPlayerPreLoginEvent event) {
        if (Bukkit.hasWhitelist() && Bukkit.getWhitelistedPlayers().stream().noneMatch(p -> p.getUniqueId().equals(event.getUniqueId()))) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_WHITELIST, Component.text("The server is currently under maintenance!"));
            return;
        }
        if (DatabaseManager.playerService == null && DatabaseManager.enabled) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, Component.text("Please wait!"));
            return;
        }
        if (!DatabaseManager.enabled) {
            return;
        }
        if (!DatabaseHealth.isOperational()) {
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, Component.text("Database unavailable, please try again later."));
            return;
        }
        UUID uuid = event.getUniqueId();
        try {
            for (PlayersCollections activeCollection : PlayersCollections.ACTIVE_COLLECTIONS) {
                DatabaseManager.loadPlayer(uuid, activeCollection, (databasePlayer) -> {
                            if (databasePlayer.getName() == null || !Objects.equals(databasePlayer.getName(), event.getName())) {
                                databasePlayer.setName(event.getName());
                                DatabaseManager.queueUpdatePlayerAsync(databasePlayer, activeCollection);
                            }
                        }
                );
            }
        } catch (Exception e) {
            DatabaseHealth.markUnhealthy(e);
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, Component.text("Database unavailable, please try again later."));
        }
    }

    @EventHandler
    public static void onValidateLogin(PlayerConnectionValidateLoginEvent event) {
        // Fires at login and again when configuration finishes, so this must stay free of side effects
        if (!event.isAllowed()) {
            return;
        }
        if (!DatabaseManager.enabled || DatabaseManager.playerService == null) {
            return;
        }
        PlayerProfile profile = null;
        if (event.getConnection() instanceof PlayerLoginConnection loginConnection) {
            profile = loginConnection.getAuthenticatedProfile();
        } else if (event.getConnection() instanceof PlayerConfigurationConnection configurationConnection) {
            profile = configurationConnection.getProfile();
        }
        if (profile == null || profile.getId() == null) {
            return;
        }
        if (!DatabaseHealth.isOperational()) {
            event.kickMessage(Component.text("Database unavailable, please try again later."));
            return;
        }
        if (!DatabaseManager.inCache(profile.getId(), PlayersCollections.LIFETIME)) {
            event.kickMessage(Component.text("Unable to load player data. Report this if this issue persists."));
        }
    }

    @EventHandler
    public static void onPlayerJoin(PlayerJoinEvent e) {
        Player player = e.getPlayer();
        WarlordsEntity wp = Warlords.getPlayer(player);
        if (wp != null) {
            wp.getGame().getState().onPlayerReJoinGame(player);
            e.joinMessage(Component.textOfChildren(
                            wp.getColoredNameBold(),
                            Component.text(" rejoined the game!", NamedTextColor.GOLD)
                    )
            );
        } else {
            player.setAllowFlight(true);
            e.joinMessage(Permissions.getPrefixWithColor(player, false)
                                     .append(Component.text(player.getName()))
                                     .append(Component.text(" joined the lobby!", NamedTextColor.GOLD))
            );
            ChatUtils.sendCenteredMessage(player, Component.text("-----------------------------------------------------", NamedTextColor.GRAY));
            ChatUtils.sendCenteredMessage(player, Component.textOfChildren(
                            Component.text("Welcome to Warlords 2.0 ", NamedTextColor.GOLD, TextDecoration.BOLD),
                            Component.text("(", NamedTextColor.GRAY),
                            Component.text(Warlords.VERSION, Warlords.VERSION_COLOR),
                            Component.text(")", NamedTextColor.GRAY)
                    )
            );

            ChatUtils.sendCenteredMessage(player,
                    Component.text("Developed by ", NamedTextColor.GOLD)
                             .append(Component.text("sumSmash", NamedTextColor.RED))
                             .append(Component.text(" & "))
                             .append(Component.text("Plikie", NamedTextColor.RED))
            );
            ChatUtils.sendCenteredMessage(player, Component.empty());
            ChatUtils.sendCenteredMessage(player, Component.text("More Information: ", NamedTextColor.GOLD));
            ChatUtils.sendCenteredMessage(player, Component.text("https://docs.flairy.me/index.html", NamedTextColor.RED)
                                                           .clickEvent(ClickEvent.openUrl("https://docs.flairy.me/index.html"))
            );
            ChatUtils.sendCenteredMessage(player, Component.text("https://ojagerl.nl/", NamedTextColor.RED)
                                                           .clickEvent(ClickEvent.openUrl("https://ojagerl.nl/"))
            );
            ChatUtils.sendCenteredMessage(player, Component.empty());
            ChatUtils.sendCenteredMessage(player,
                    Component.text("Discord: ", NamedTextColor.GOLD).append(Component.text("discord.gg/GWPAx9sEG7", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD)
                                                                                     .clickEvent(ClickEvent.openUrl("https://discord.gg/GWPAx9sEG7")))
            );
            ChatUtils.sendCenteredMessage(player,
                    Component.text("Resource Pack: ", NamedTextColor.GOLD).append(Component.text("https://bit.ly/wlresourcepack", NamedTextColor.GREEN, TextDecoration.BOLD)
                                                                                           .clickEvent(ClickEvent.openUrl("https://bit.ly/wlresourcepack")))
            );
            ChatUtils.sendCenteredMessage(player, Component.text("-----------------------------------------------------", NamedTextColor.GRAY));
        }

        CustomScoreboard customScoreboard = CustomScoreboard.getPlayerScoreboard(player);
        player.setScoreboard(customScoreboard.getScoreboard());
        joinInteraction(player, false);

        sendHeaderFooterToAll(false);
        Warlords.getGameManager().dropPlayerFromQueueOrGames(e.getPlayer());
    }

    public static void joinInteraction(Player player, boolean fromGame) {
        player.playerListName(null);
        AttributeInstance attribute = player.getAttribute(Attribute.ATTACK_SPEED);
        if (attribute != null) {
            attribute.setBaseValue(1024); // remove attack charge up / recoil
        }
        attribute = player.getAttribute(Attribute.MAX_ABSORPTION);
        if (attribute != null) {
            attribute.setBaseValue(Integer.MAX_VALUE); // give absorption capability
        }
        attribute = player.getAttribute(Attribute.SCALE);
        if (attribute != null) {
            attribute.setBaseValue(1.05);
        }
        attribute = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (attribute != null) {
            attribute.setBaseValue(0.42);
        }
        player.setWalkSpeed(BaseToWalkingSpeedValueModifier.BASE_PLAYER_WALK_SPEED);
        player.setFlySpeed(0.15f);
        UUID uuid = player.getUniqueId();
        Location rejoinPoint = Warlords.getRejoinPoint(uuid);
        boolean isSpawnWorld = Objects.requireNonNull(LobbyWorld.WORLD).equals(rejoinPoint.getWorld());
        boolean playerIsInWrongWorld = !player.getWorld().getName().equals(rejoinPoint.getWorld().getName());
        if ((!fromGame && isSpawnWorld) || playerIsInWrongWorld) {
            player.teleport(rejoinPoint);
        }
        if (playerIsInWrongWorld && isSpawnWorld) {
            player.sendMessage(Component.text("The game you were previously playing is no longer running!", NamedTextColor.RED));
        }
        if (playerIsInWrongWorld && !isSpawnWorld) {
            player.sendMessage(Component.text("The game started without you, but we still love you enough and you were warped into the game", NamedTextColor.RED));
        }
        if (isSpawnWorld) {
            player.removePotionEffect(PotionEffectType.BLINDNESS);
            player.removePotionEffect(PotionEffectType.SLOWNESS);
            player.removePotionEffect(PotionEffectType.ABSORPTION);

            List<BossBar> bossBars = new ArrayList<>();
            player.activeBossBars().forEach(bossBars::add);
            bossBars.forEach(player::hideBossBar);

            player.setGameMode(GameMode.ADVENTURE);
            player.setMaxHealth(20);
            player.setHealth(20);
            player.getInventory().clear();
            player.getInventory().setArmorContents(new ItemStack[]{null, null, null, null});
            player.resetTitle();
            PlayerHotBarItemListener.giveLobbyHotBar(player, fromGame);

            DatabasePlayer databasePlayer = DatabaseManager.getPlayer(uuid);
            if (fromGame) {
                ExperienceManager.checkForPrestige(player, uuid, databasePlayer);
            } else {
                databasePlayer.setLastLogin(Instant.now());
                HeadUtils.updateHead(player);
                //future messages
                Warlords.newChain()
                        .delay(20)
                        .async(() -> {
                            List<FutureMessage> futureMessages = databasePlayer.getFutureMessages();
                            if (!futureMessages.isEmpty()) {
                                futureMessages.forEach(futureMessage -> futureMessage.sendToPlayer(player));
                                futureMessages.clear();
                                DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
                            }
                        }).execute();

                Permissions.syncPermissionsToDatabase(player);
                DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
                Bukkit.getPluginManager().callEvent(new DatabasePlayerFirstLoadEvent(player, databasePlayer));
            }
            CustomScoreboard.applyLobbyPlayerNameToOthers(player);
            ExperienceManager.giveExperienceBar(player);
            // the boards show themselves on join, but the guild and game holograms still need setting
            new BukkitRunnable() {
                @Override
                public void run() {
                    GuildLeaderboards.resetVisibility(player);
                    DatabaseGameBase.setGameHologramVisibility(player);
                }
            }.runTaskLater(Warlords.getInstance(), 20);
            CustomScoreboard.getPlayerScoreboard(player).giveMainLobbyScoreboard();
        }

        WarlordsEntity wp1 = Warlords.getPlayer(player);
        WarlordsPlayer p = wp1 instanceof WarlordsPlayer ? (WarlordsPlayer) wp1 : null;
        if (p != null) {
            player.teleport(p.getLocation());
            p.updatePlayerReference(player);
        } else {
            player.setAllowFlight(true);
            player.playerListName(null);
        }

        Warlords.getInstance().hideAndUnhidePeople(player);
    }

    private static void sendHeaderFooterToAll(boolean left) {
        Bukkit.getOnlinePlayers().forEach(p -> {
            p.sendPlayerListHeaderAndFooter(
                    Component.textOfChildren(

                            Component.text("Welcome to ", NamedTextColor.AQUA),
                            Component.text("Warlords 2.0", NamedTextColor.YELLOW, TextDecoration.BOLD)
                    ),
                    Component.textOfChildren(
                            Component.text("warlordstwo.cloudplay.fun", NamedTextColor.RED, TextDecoration.BOLD),
                            Component.newline(),
                            Component.text("Players Online: ", NamedTextColor.GREEN),
                            Component.text(Bukkit.getOnlinePlayers().size() - (left ? 1 : 0), NamedTextColor.GRAY)
                    )
            );
        });
    }

    @EventHandler
    public static void onPlayerQuit(PlayerQuitEvent e) {
        WarlordsEntity wp1 = Warlords.getPlayer(e.getPlayer());
        WarlordsPlayer wp = wp1 instanceof WarlordsPlayer ? (WarlordsPlayer) wp1 : null;
        if (wp != null) {
            wp.updatePlayerReference(null);
            e.quitMessage(Component.textOfChildren(
                            wp.getColoredNameBold(),
                            Component.text(" left the game!", NamedTextColor.GOLD)
                    )
            );
        } else {
            e.quitMessage(Permissions.getPrefixWithColor(e.getPlayer(), false)
                                     .append(Component.text(e.getPlayer().getName()))
                                     .append(Component.text(" left the lobby!", NamedTextColor.GOLD))
            );
        }
        if (e.getPlayer().getVehicle() != null) {
            e.getPlayer().getVehicle().remove();
        }
        sendHeaderFooterToAll(true);

        for (GameManager.GameHolder holder : Warlords.getGameManager().getGames()) {
            Game game = holder.getGame();
            if (game != null
                    && game.hasPlayer(e.getPlayer().getUniqueId())
                    && ((game.isState(PreLobbyState.class) && !game.getAddons().contains(GameAddon.PRIVATE_GAME))
                    || game.getPlayerTeam(e.getPlayer().getUniqueId()) == null)
            ) {
                game.removePlayer(e.getPlayer().getUniqueId());
            }
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent e) {
        Entity attacker = e.getDamager();
        WarlordsEntity wpAttacker = Warlords.getPlayer(attacker);
        WarlordsEntity wpVictim = Warlords.getPlayer(e.getEntity());

        e.setCancelled(true);
        if (wpAttacker == null || wpVictim == null || !wpAttacker.isEnemyAlive(wpVictim) || wpAttacker.getGame().isFrozen()) {
            return;
        }
        if ((attacker instanceof Player && ((Player) attacker).getInventory().getHeldItemSlot() != 0) || wpAttacker.getHitCooldown() > 0) {
            return;
        }

        wpAttacker.setHitCooldown(wpAttacker.isInPve() ? wpAttacker.getPveHitCooldownValue() : wpAttacker.getBaseHitCooldownValue());
        Optional<WarlordsDamageHealingFinalEvent> finalEvent = Optional.empty();

        if (wpAttacker instanceof WarlordsNPC warlordsNPC) {
            if (!warlordsNPC.getCooldownManager().hasCooldown(SoulShackle.class) && !(warlordsNPC.getMob() instanceof Unsilencable)) {
                if (!(warlordsNPC.getMinMeleeDamage() == 0)) {
                    finalEvent = wpVictim.addInstance(InstanceBuilder
                            .melee()
                            .source(wpAttacker)
                            .min(warlordsNPC.getMinMeleeDamage())
                            .max(warlordsNPC.getMaxMeleeDamage())
                            .critChance(warlordsNPC.getMeleeCritChance())
                            .critMultiplier(warlordsNPC.getMeleeCritMultiplier())
                            .flags(InstanceFlags.NO_HIT_SOUND)
                    );
                }
            }
        } else {
            if (wpAttacker instanceof WarlordsPlayer warlordsPlayer && warlordsPlayer.getWeapon() != null) {
                AbstractWeapon weapon = warlordsPlayer.getWeapon();
                finalEvent = wpVictim.addInstance(InstanceBuilder
                        .melee()
                        .source(wpAttacker)
                        .min(weapon.getMeleeDamageMin())
                        .max(weapon.getMeleeDamageMax())
                        .critChance(weapon.getCritChance())
                        .critMultiplier(weapon.getCritMultiplier())
                        .flags(InstanceFlags.NO_HIT_SOUND)
                );
            } else {
                finalEvent = wpVictim.addInstance(InstanceBuilder
                        .melee()
                        .source(wpAttacker)
                        .min(132)
                        .max(179)
                        .critChance(25)
                        .critMultiplier(200)
                        .flags(InstanceFlags.NO_HIT_SOUND)
                );
            }
        }
        if (finalEvent.isPresent()) {
            final FloatModifiable energyPerHit = new FloatModifiable(wpAttacker.getEnergyPerHit().getCalculatedValue());
            for (AbstractCooldown<?> abstractCooldown : wpAttacker.getCooldownManager().getCooldownsDistinct()) {
                abstractCooldown.applyModifiers(Modifier.ENERGY_GAIN_PER_HIT, m -> m.apply(energyPerHit));
            }
            energyPerHit.refresh();
            wpAttacker.addEnergy(wpAttacker, null, energyPerHit.getCalculatedValue());
            wpAttacker.getMinuteStats().addMeleeHits();
        }
        wpVictim.updateHealth();
    }

    @EventHandler
    public void onPlayerItemConsume(PlayerItemConsumeEvent e) {
        if (e.getHand().equals(EquipmentSlot.HAND) || e.getPlayer().getInventory().getHeldItemSlot() == 0) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteractAtEntity(PlayerInteractAtEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Player player = e.getPlayer();
        WarlordsEntity wp = Warlords.getPlayer(player);

        if (wp == null || !wp.isAlive() || wp.getGame().isFrozen()) {
            return;
        }

        int heldItemSlot = player.getInventory().getHeldItemSlot();
        ItemStack itemHeld = player.getEquipment().getItemInMainHand();
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(wp.getUuid());

        if (heldItemSlot == 0 || databasePlayer.getHotkeyMode() == HotkeyMode.CLASSIC_MODE) {
            if (heldItemSlot == 8 && wp instanceof WarlordsPlayer warlordsPlayer) {
                AbstractWeapon weapon = warlordsPlayer.getWeapon();
                if (weapon instanceof AbstractLegendaryWeapon) {
                    ((AbstractLegendaryWeapon) weapon).activateAbility(warlordsPlayer, player, false);
                }
            } else {
                wp.getSpec().onRightClick(wp, player, heldItemSlot, false);
            }
        }

        // when egg
        if (heldItemSlot == 0 && itemHeld.getType().name().endsWith("_SPAWN_EGG")) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerSwingClickTrack(PlayerAnimationEvent e) {
        if (e.getAnimationType() == PlayerAnimationType.ARM_SWING && Warlords.getPlayer(e.getPlayer()) instanceof WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.incrementClicks();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRightClickTrack(PlayerInteractEvent e) {
        Action action = e.getAction();
        if (e.getHand() == EquipmentSlot.HAND
                && (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK)
                && Warlords.getPlayer(e.getPlayer()) instanceof WarlordsPlayer warlordsPlayer
        ) {
            warlordsPlayer.incrementClicks();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRightClickEntityTrack(PlayerInteractEntityEvent e) {
        if (!(e instanceof PlayerInteractAtEntityEvent)
                && e.getHand() == EquipmentSlot.HAND
                && Warlords.getPlayer(e.getPlayer()) instanceof WarlordsPlayer warlordsPlayer
        ) {
            warlordsPlayer.incrementClicks();
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        Action action = e.getAction();
        WarlordsEntity wp = Warlords.getPlayer(player);

        if (action == Action.RIGHT_CLICK_BLOCK || action == Action.RIGHT_CLICK_AIR) {
            ItemStack itemHeld = player.getEquipment().getItemInMainHand();
            int heldItemSlot = player.getInventory().getHeldItemSlot();
            if (wp != null && wp.isAlive() && !wp.getGame().isFrozen()) {
                if (itemHeld.getType().name().endsWith("_BANNER")) {
                    if (wp.getFlagDropCooldown() > 0) {
                        player.sendMessage(Component.text("You cannot drop the flag yet, please wait 3 seconds!", NamedTextColor.RED));
                    } else if (wp.getCooldownManager().hasCooldownExtends(AbstractTimeWarp.class)) {
                        player.sendMessage(Component.text("You cannot drop the flag with a Time Warp active!", NamedTextColor.RED));
                    } else {
                        FlagHolder.dropFlagForPlayer(wp, true);
                        wp.setFlagDropCooldown(5);
                    }
                    return;
                }
                switch (itemHeld.getType()) {
                    case BONE -> {
                        if (!itemHeld.equals(UndyingArmy.BONE)) {
                            break;
                        }
                        wp.addInstance(InstanceBuilder
                                .melee()
                                .source(wp)
                                .value(100000)
                        );
                    }
                    case COMPASS -> {
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 2);
                        wp.toggleTeamFlagCompass();
                    }
                    case GOLD_NUGGET -> {
                        player.playSound(player.getLocation(), Sound.BLOCK_SNOW_BREAK, 500, 2);
                        ((WarlordsPlayer) wp).getAbilityTree().openAbilityTree();
                    }
                    default -> {
                        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(wp.getUuid());
                        if (heldItemSlot == 0 || databasePlayer.getHotkeyMode() == HotkeyMode.CLASSIC_MODE) {
                            if (heldItemSlot == 8 && wp instanceof WarlordsPlayer warlordsPlayer) {
                                AbstractWeapon weapon = warlordsPlayer.getWeapon();
                                if (weapon instanceof AbstractLegendaryWeapon) {
                                    ((AbstractLegendaryWeapon) weapon).activateAbility(warlordsPlayer, player, false);
                                }
                            } else {
                                wp.getSpec().onRightClick(wp, player, heldItemSlot, false);
                            }
                        }
                    }
                }
            } else {
                Warlords.getGameManager().getPlayerGame(player.getUniqueId())
                        .flatMap(g -> g.getState(PreLobbyState.class))
                        .ifPresent(state -> state.interactEvent(player, heldItemSlot));
            }
        } else if (action == Action.LEFT_CLICK_BLOCK || action == Action.LEFT_CLICK_AIR) {
            if (action == Action.LEFT_CLICK_AIR) {

            }
        }
        if (!AdminCommand.BYPASS_INTERACT_CANCEL.contains(player.getUniqueId())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractAtEntityEvent e) {
        if (e.getRightClicked() instanceof Wolf) {
            e.setCancelled(true);
        }
        if (e.getRightClicked().getType() != EntityType.ARMOR_STAND) {
            return;
        }
        Player player = e.getPlayer();
        WarlordsEntity wp = Warlords.getPlayer(player);
        if (wp == null) {
            return;
        }
        int heldItemSlot = player.getInventory().getHeldItemSlot();
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(wp.getUuid());
        if (heldItemSlot == 0 || databasePlayer.getHotkeyMode() == HotkeyMode.CLASSIC_MODE) {
            if (heldItemSlot == 8 && wp instanceof WarlordsPlayer warlordsPlayer) {
                AbstractWeapon weapon = warlordsPlayer.getWeapon();
                if (weapon instanceof AbstractLegendaryWeapon) {
                    ((AbstractLegendaryWeapon) weapon).activateAbility(warlordsPlayer, player, false);
                }
            } else {
                wp.getSpec().onRightClick(wp, player, heldItemSlot, false);
            }
        }
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent e) {
        if (e.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE) {
            WarlordsEntity warlordsPlayer = Warlords.getPlayer(e.getPlayer().getUniqueId());
            if (warlordsPlayer == null) {
                return;
            }
            if (e.getPlayer().getGameMode() == GameMode.SPECTATOR) {
                e.setCancelled(true);
                e.getPlayer().setSpectatorTarget(null);
            }
        }
    }

    @EventHandler
    public void switchItemHeld(PlayerItemHeldEvent e) {
        int slot = e.getNewSlot();
        Player player = e.getPlayer();
        if (player.getInventory().getItem(slot) == null) {
            return;
        }
        WarlordsEntity wp = Warlords.getPlayer(player);
        if (wp == null) {
            return;
        }
        List<AbstractAbility> abilities = wp.getAbilities();
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(wp.getUuid());
        if (databasePlayer.getHotkeyMode() == HotkeyMode.NEW_MODE) {
            if (1 <= slot && slot <= 4 && slot < abilities.size()) {
                wp.getSpec().onRightClick(wp, player, slot, true);
            } else if (slot == 8 && wp instanceof WarlordsPlayer warlordsPlayer) {
                AbstractWeapon weapon = warlordsPlayer.getWeapon();
                if (weapon instanceof AbstractLegendaryWeapon) {
                    AbstractAbility ability = ((AbstractLegendaryWeapon) weapon).getAbility();
                    if (ability != null) {
                        ((AbstractLegendaryWeapon) weapon).activateAbility(warlordsPlayer, player, true);
                        e.setCancelled(true);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent e) {
        Entity vehicle = e.getPlayer().getVehicle();
        if (MountOption.isMount(vehicle) && !LocationUtils.isMountableZone(e.getPlayer().getLocation())) {
            vehicle.remove();
        }

        WarlordsEntity warlordsEntity = Warlords.getPlayer(e.getPlayer());
        if (warlordsEntity != null) {
            warlordsEntity.setCurrentVector(e.getTo().toVector().subtract(e.getFrom().toVector()).normalize().clone());
            //System.out.println(warlordsEntity.getCurrentVector());
        }
    }

    @EventHandler
    public void onPlayerJump(PlayerJumpEvent event) {
        Player player = event.getPlayer();
        WarlordsEntity warlordsEntity = Warlords.getPlayer(player);
        if (warlordsEntity != null) {
            warlordsEntity.getMinuteStats().addJumps();
        }
    }

    @EventHandler
    public void chat(AsyncChatEvent e) {
        Player player = e.getPlayer();
        UUID uuid = player.getUniqueId();
        if (MuteCommand.MUTED_PLAYERS.getOrDefault(uuid, false)) {
            e.setCancelled(true);
            return;
        }

        if (!ChatChannels.PLAYER_CHAT_CHANNELS.containsKey(uuid) || ChatChannels.PLAYER_CHAT_CHANNELS.get(uuid) == null) {
            ChatChannels.PLAYER_CHAT_CHANNELS.put(uuid, ChatChannels.ALL);
        }

        Component prefixWithColor = Permissions.getPrefixWithColor(player, false);
        if (Objects.requireNonNull(prefixWithColor.color()).value() == NamedTextColor.WHITE.value()) {
            ChatUtils.MessageType.WARLORDS.sendErrorMessage("Player has invalid rank or permissions have not been set up properly!");
        }

        ChatChannels channel = ChatChannels.PLAYER_CHAT_CHANNELS.getOrDefault(uuid, ChatChannels.ALL);
        ChatChannels.playerSendMessage(player, channel, e.message());
        e.setCancelled(true);
    }

    @EventHandler
    public void onPlayerVelocity(PlayerVelocityEvent event) {
        Player player = event.getPlayer();
        EntityDamageEvent lastDamage = player.getLastDamageCause();

        if ((!(lastDamage instanceof EntityDamageByEntityEvent))) {
            return;
        }

        if ((((EntityDamageByEntityEvent) lastDamage).getDamager() instanceof Player)) {
            event.setCancelled(true);
        }
    }

}
