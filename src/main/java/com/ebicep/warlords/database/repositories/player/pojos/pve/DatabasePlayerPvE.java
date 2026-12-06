package com.ebicep.warlords.database.repositories.player.pojos.pve;

import co.aikar.commands.CommandIssuer;
import com.ebicep.warlords.abilities.internal.Ability;
import com.ebicep.warlords.commands.debugcommands.misc.AdminCommand;
import com.ebicep.warlords.database.repositories.events.pojos.DatabaseGameEvent;
import com.ebicep.warlords.database.repositories.events.pojos.GameEventReward;
import com.ebicep.warlords.database.repositories.events.pojos.GameEvents;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGamePlayerResult;
import com.ebicep.warlords.database.repositories.games.pojos.pve.DatabaseGamePlayerPvEBase;
import com.ebicep.warlords.database.repositories.games.pojos.pve.DatabaseGamePvEBase;
import com.ebicep.warlords.database.repositories.games.pojos.pve.anomaly.DatabaseGamePlayerPvEAnomaly;
import com.ebicep.warlords.database.repositories.games.pojos.pve.anomaly.DatabaseGamePvEAnomaly;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.DatabaseGamePlayerPvEEvent;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.DatabaseGamePvEEvent;
import com.ebicep.warlords.database.repositories.games.pojos.pve.onslaught.DatabaseGamePlayerPvEOnslaught;
import com.ebicep.warlords.database.repositories.games.pojos.pve.onslaught.DatabaseGamePvEOnslaught;
import com.ebicep.warlords.database.repositories.games.pojos.pve.wavedefense.DatabaseGamePlayerPvEWaveDefense;
import com.ebicep.warlords.database.repositories.games.pojos.pve.wavedefense.DatabaseGamePvEWaveDefense;
import com.ebicep.warlords.database.repositories.masterworksfair.pojos.MasterworksFair;
import com.ebicep.warlords.database.repositories.player.PlayersCollections;
import com.ebicep.warlords.database.repositories.player.pojos.Stats;
import com.ebicep.warlords.database.repositories.player.pojos.TracksAbilityStats;
import com.ebicep.warlords.database.repositories.player.pojos.TracksMultiAbilityStats;
import com.ebicep.warlords.database.repositories.player.pojos.cache.PushedMultiPvEStats;
import com.ebicep.warlords.database.repositories.player.pojos.cache.PushedStatTotals;
import com.ebicep.warlords.database.repositories.player.pojos.cache.StatPushUp;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.pve.anomaly.AnomalyStatsWarlordsClasses;
import com.ebicep.warlords.database.repositories.player.pojos.pve.anomaly.DatabasePlayerAnomalyStats;
import com.ebicep.warlords.database.repositories.player.pojos.pve.events.*;
import com.ebicep.warlords.database.repositories.player.pojos.pve.onslaught.DatabasePlayerOnslaughtStats;
import com.ebicep.warlords.database.repositories.player.pojos.pve.onslaught.OnslaughtStatsWarlordsClasses;
import com.ebicep.warlords.database.repositories.player.pojos.pve.wavedefense.DatabasePlayerPvEWaveDefenseDifficultyStats;
import com.ebicep.warlords.database.repositories.player.pojos.pve.wavedefense.DatabasePlayerWaveDefenseStats;
import com.ebicep.warlords.database.repositories.player.pojos.pve.wavedefense.WaveDefenseStatsWarlordsClasses;
import com.ebicep.warlords.events.player.AddCurrencyEvent;
import com.ebicep.warlords.events.player.WeaponSalvageEvent;
import com.ebicep.warlords.game.GameMode;
import com.ebicep.warlords.game.option.pve.darkdescent.DarkDescentProgress;
import com.ebicep.warlords.game.option.pve.onslaught.PouchReward;
import com.ebicep.warlords.guilds.Guild;
import com.ebicep.warlords.guilds.GuildManager;
import com.ebicep.warlords.guilds.GuildPlayer;
import com.ebicep.warlords.player.general.Classes;
import com.ebicep.warlords.player.general.CustomScoreboard;
import com.ebicep.warlords.player.general.Specializations;
import com.ebicep.warlords.pve.Currencies;
import com.ebicep.warlords.pve.bountysystem.AbstractBounty;
import com.ebicep.warlords.pve.bountysystem.Bounty;
import com.ebicep.warlords.pve.bountysystem.BountyUtils;
import com.ebicep.warlords.pve.consumables.ConsumableManager;
import com.ebicep.warlords.pve.events.mastersworkfair.MasterworksFairEntry;
import com.ebicep.warlords.pve.events.mastersworkfair.MasterworksFairManager;
import com.ebicep.warlords.pve.events.supplydrop.SupplyDropEntry;
import com.ebicep.warlords.pve.items.ItemsManager;
import com.ebicep.warlords.pve.newitems.NewItem;
import com.ebicep.warlords.pve.newitems.NewItemsManager;
import com.ebicep.warlords.pve.newitems.gems.Gem;
import com.ebicep.warlords.pve.mobs.MobDrop;
import com.ebicep.warlords.pve.quests.Quests;
import com.ebicep.warlords.pve.rewards.types.BountyReward;
import com.ebicep.warlords.pve.rewards.types.CompensationReward;
import com.ebicep.warlords.pve.rewards.types.MasterworksFairReward;
import com.ebicep.warlords.pve.rewards.types.PatreonReward;
import com.ebicep.warlords.pve.upgrades.AutoUpgradeProfile;
import com.ebicep.warlords.pve.weapons.AbstractWeapon;
import com.ebicep.warlords.pve.weapons.menu.WeaponManagerMenu;
import com.ebicep.warlords.pve.weapons.weaponaddons.Salvageable;
import com.ebicep.warlords.pve.weapons.weapontypes.StarterWeapon;
import com.ebicep.warlords.util.chat.ChatChannels;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.java.Pair;
import org.bukkit.Bukkit;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class DatabasePlayerPvE implements MultiPvEStats<
        PvEStatsWarlordsClasses<
                DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>,
                DatabaseGamePlayerPvEBase,
                PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>,
                PvEStatsWarlordsSpecs<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>>>,
        DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>,
        DatabaseGamePlayerPvEBase,
        PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>,
        PvEStatsWarlordsSpecs<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>>>,
        TracksMultiAbilityStats,
        PushedMultiPvEStats {


    @Transient
    private DatabasePlayer databasePlayer;
    @Transient
    private final PushedStatTotals pushedStats = new PushedStatTotals();

    @Field("wave_defense_stats")
    private DatabasePlayerWaveDefenseStats waveDefenseStats = new DatabasePlayerWaveDefenseStats();
    @Field("onslaught_stats")
    private DatabasePlayerOnslaughtStats onslaughtStats = new DatabasePlayerOnslaughtStats();
    @Field("anomaly_stats")
    private DatabasePlayerAnomalyStats anomalyStats = new DatabasePlayerAnomalyStats();
    //EVENTS
    @Field("event_stats")
    private DatabasePlayerPvEEventStats eventStats = new DatabasePlayerPvEEventStats();

    //GENERAL

    //SUPPLY DROP
    @Field("supply_drop_rewards")
    private List<SupplyDropEntry> supplyDropEntries = new ArrayList<>();
    //MASTERWORKS FAIR
    @Field("masterworks_fair_submissions")
    private List<MasterworksFairEntry> masterworksFairEntries = new ArrayList<>();
    //REWARDS
    @Field("masterworks_fair_rewards")
    private List<MasterworksFairReward> masterworksFairRewards = new ArrayList<>();
    @Field("patreon_rewards")
    private List<PatreonReward> patreonRewards = new ArrayList<>();
    @Field("compensation_rewards")
    private List<CompensationReward> compensationRewards = new ArrayList<>();
    @Field("game_event_rewards")
    private List<GameEventReward> gameEventRewards = new ArrayList<>();
    @Field("pouch_rewards")
    private List<PouchReward> pouchRewards = new ArrayList<>();
    @Field("bounty_rewards")
    private List<BountyReward> bountyRewards = new ArrayList<>();
    //WEAPONS
    @Field("weapon_inventory")
    private List<AbstractWeapon> weaponInventory = new ArrayList<>();
    @Field("favorite_weapon_titles")
    private List<String> favoriteWeaponTitles = new ArrayList<>();
    //ITEMS
    @Field("item_manager")
    private ItemsManager itemsManager = new ItemsManager();
    @Field("new_item_manager")
    private NewItemsManager newItemsManager = new NewItemsManager();
    @Field("consumable_manager")
    private ConsumableManager consumableManager = new ConsumableManager();
    @Field("dark_descent_progress")
    private DarkDescentProgress darkDescentProgress = new DarkDescentProgress();

    //CURRENCIES
    private Map<Currencies, Long> currencies = new LinkedHashMap<>() {{
        for (Currencies value : Currencies.VALUES) {
            put(value, 0L);
        }
    }};
    //MOB DROPS
    @Field("mob_drops")
    private Map<MobDrop, Long> mobDrops = new LinkedHashMap<>();
    //GEMS
    @Field("gems")
    private Map<Gem, Long> gems = new LinkedHashMap<>();
    @Field("completed_tutorial")
    private boolean completedTutorial = false;
    //OLD
    @Deprecated
    @Field("quests_completed")
    private Map<Quests, Long> questsCompleted = new HashMap<>();
    //NEW BOUNTIES
    @Field("completed_bounties")
    private Map<Bounty, Long> completedBounties = new HashMap<>();
    @Field("bounties_completed")
    private int bountiesCompleted = 0; // can only get 2 extra for daily/weekly
    @Field("active_bounties")
    private List<AbstractBounty> activeBounties = new ArrayList<>();

    @Field("auto_upgrade_profiles")
    private Map<Specializations, List<AutoUpgradeProfile>> autoUpgradeProfiles = new HashMap<>();
    @Field("illusion_vendor_rewards_purchased")
    private Map<String, Long> illusionVendorRewardsPurchased = new HashMap<>();
    @Field("seasonal_vendor_rewards_purchased")
    private Map<String, Long> seasonalVendorRewardsPurchased = new HashMap<>();
    //MAGE
    //0=fireball
    //1=flameburst
    //etc
    @Field("alternative_masteries_unlocked")
    private Map<Specializations, Map<Integer, Instant>> alternativeMasteriesUnlocked = new HashMap<>();
    @Field("advent_calendar_claimed")
    private Map<Integer, Set<Integer>> adventCalendarClaimed = new HashMap<>(); // event year -> claimed days
    @Transient
    private Set<Ability<?>> alternativeMasteriesUnlockedAbilities = new HashSet<>();

    public void loadInCollection(PlayersCollections collection) {
        if (activeBounties.isEmpty()) {
            activeBounties.addAll(BountyUtils.getNewBounties(collection.name));
        }
        updateLocalAlternativeMasteriesUnlocked();
    }

    public void updateLocalAlternativeMasteriesUnlocked() {
        alternativeMasteriesUnlocked.forEach((specializations, integerInstantMap) -> {
            Ability<?>[] abilities = Ability.SPEC_ABILITIES.get(specializations);
            for (int i = 0; i < 5; i++) {
                if (integerInstantMap.containsKey(i)) {
                    alternativeMasteriesUnlockedAbilities.add(abilities[i]);
                }
            }
        });
    }

    @Override
    public void updateStats(
            DatabasePlayer databasePlayer,
            DatabaseGamePvEBase databaseGame,
            GameMode gameMode,
            DatabaseGamePlayerPvEBase gamePlayer,
            DatabaseGamePlayerResult result,
            int multiplier,
            PlayersCollections playersCollection
    ) {
        //COINS
        addCurrency(Currencies.COIN, gamePlayer.getCoinsGained() * multiplier);
        //GUILDS
        if (playersCollection == PlayersCollections.LIFETIME) {
            Pair<Guild, GuildPlayer> guildGuildPlayerPair = GuildManager.getGuildAndGuildPlayerFromPlayer(gamePlayer.getUuid());
            if (guildGuildPlayerPair != null) {
                Guild guild = guildGuildPlayerPair.getA();
                GuildPlayer guildPlayer = guildGuildPlayerPair.getB();
                guild.addCurrentCoins(gamePlayer.getGuildCoinsGained() * multiplier);
                guild.addExperience(gamePlayer.getGuildExpGained() * multiplier);
                guildPlayer.addCoins(gamePlayer.getGuildCoinsGained() * multiplier);
                guildPlayer.addExperience(gamePlayer.getGuildExpGained() * multiplier);
                guild.queueUpdate();
            }
        }
        //WEAPONS / ITEMS
        List<AbstractWeapon> weaponsFound = gamePlayer.getWeaponsFound();
        List<NewItem> newItemsFound = gamePlayer.getNewItemsFound();
        if (playersCollection == PlayersCollections.LIFETIME) {
            if (multiplier > 0) {
                int maxWeaponInventorySize = databasePlayer.isPatreon() ? WeaponManagerMenu.MAX_WEAPONS_PATREON : WeaponManagerMenu.MAX_WEAPONS;
                int currentWeaponInventorySize = (int) weaponInventory.stream().filter(abstractWeapon -> !(abstractWeapon instanceof StarterWeapon)).count();
                int weaponsFoundSize = weaponsFound.size();
                int newWeaponInventorySize = currentWeaponInventorySize + weaponsFoundSize;
                if (newWeaponInventorySize >= maxWeaponInventorySize) {
                    List<AbstractWeapon> weaponsToKeep = weaponsFound.subList(0, Math.max(0, maxWeaponInventorySize - currentWeaponInventorySize));
                    List<AbstractWeapon> weaponsToSalvage = weaponsFound.subList(Math.max(0, maxWeaponInventorySize - currentWeaponInventorySize),
                            weaponsFoundSize
                    );
                    weaponInventory.addAll(weaponsToKeep);
                    for (AbstractWeapon weapon : weaponsToSalvage) {
                        if (weapon instanceof Salvageable salvageable) {
                            AtomicInteger randomSalvageAmount = new AtomicInteger(salvageable.getSalvageAmount());
                            Bukkit.getPluginManager().callEvent(new WeaponSalvageEvent.Pre(databasePlayer.getUuid(), weapon, randomSalvageAmount));
                            addCurrency(Currencies.SYNTHETIC_SHARD, randomSalvageAmount.get() / 2);
                        }
                    }
                } else {
                    weaponInventory.addAll(weaponsFound);
                }
            } else {
                //need to search by uuid incase weapon got upgraded or changed
                for (AbstractWeapon weapon : weaponsFound) {
                    boolean removed = weaponInventory.removeIf(abstractWeapon -> abstractWeapon.getUUID().equals(weapon.getUUID()));
                    if (!removed && weapon instanceof Salvageable salvageable) {
                        MasterworksFair fair = MasterworksFairManager.currentFair;
                        if (!fair.getCommonPlayerEntries().removeIf(entry -> entry.getWeapon().getUUID().equals(weapon.getUUID())) &&
                                !fair.getRarePlayerEntries().removeIf(entry -> entry.getWeapon().getUUID().equals(weapon.getUUID())) &&
                                !fair.getEpicPlayerEntries().removeIf(entry -> entry.getWeapon().getUUID().equals(weapon.getUUID()))
                        ) {
                            ChatChannels.sendDebugMessage((CommandIssuer) null, gamePlayer.getName() + " - Subtracted currency");
                            subtractCurrency(Currencies.SYNTHETIC_SHARD,
                                    (salvageable.getMaxSalvageAmount() + salvageable.getMinSalvageAmount()) / 2
                            );
                        } else {
                            ChatChannels.sendDebugMessage((CommandIssuer) null, gamePlayer.getName() + " - Removed weapon from fair");
                        }
                    } else {
                        ChatChannels.sendDebugMessage((CommandIssuer) null, gamePlayer.getName() + " - Removed weapon from inventory");
                    }
                }
                for (NewItem item : newItemsFound) {
                    newItemsManager.getItemInventory().removeIf(newItem -> newItem.getUUID().equals(item.getUUID()));
                }
            }
        }

        getItemsManager().addBlessingsFound(gamePlayer.getBlessingsFound() * multiplier);
        //SPENDABLE
        addCurrency(Currencies.LEGEND_FRAGMENTS, gamePlayer.getLegendFragmentsGained() * multiplier);
        addCurrency(Currencies.ILLUSION_SHARD, gamePlayer.getIllusionShardGained() * multiplier);
        gamePlayer.getMobDropsGained().forEach((mob, integer) -> addMobDrops(mob, integer * multiplier));

        //UPDATE GAME MODE STATS
        boolean modeStatsUpdated = false;
        if (databaseGame instanceof DatabaseGamePvEEvent gamePvEEvent && gamePlayer instanceof DatabaseGamePlayerPvEEvent gamePlayerPvEEvent) {
            modeStatsUpdated = eventStats.updateModeStats(databasePlayer, gamePvEEvent, gameMode, gamePlayerPvEEvent, result, multiplier, playersCollection);
            addCurrency(gamePvEEvent.getEvent().currency, Math.min(((DatabaseGamePlayerPvEEvent) gamePlayer).getPoints(), gamePvEEvent.getPointLimit()) * multiplier);
        } else {
            if (GameMode.isWaveDefense(gameMode) && databaseGame instanceof DatabaseGamePvEWaveDefense gamePvEWaveDefense && gamePlayer instanceof DatabaseGamePlayerPvEWaveDefense gamePlayerPvEWaveDefense) {
                modeStatsUpdated = waveDefenseStats.updateModeStats(databasePlayer, gamePvEWaveDefense, gameMode, gamePlayerPvEWaveDefense, result, multiplier, playersCollection);
            } else if (gameMode == GameMode.ONSLAUGHT && databaseGame instanceof DatabaseGamePvEOnslaught gamePvEOnslaught && gamePlayer instanceof DatabaseGamePlayerPvEOnslaught gamePlayerPvEOnslaught) {
                modeStatsUpdated = onslaughtStats.updateModeStats(databasePlayer, gamePvEOnslaught, gameMode, gamePlayerPvEOnslaught, result, multiplier, playersCollection);
            } else if (gameMode == GameMode.ANOMALY && databaseGame instanceof DatabaseGamePvEAnomaly gamePvEAnomaly && gamePlayer instanceof DatabaseGamePlayerPvEAnomaly gamePlayerPvEAnomaly) {
                modeStatsUpdated = getAnomalyStats().updateModeStats(databasePlayer, gamePvEAnomaly, gameMode, gamePlayerPvEAnomaly, result, multiplier, playersCollection);
            } else {
                ChatUtils.MessageType.GAME.sendErrorMessage("Unable to update stats for " + databaseGame.getClass().getSimpleName() + " and " + gamePlayer.getClass()
                                                                                                                                                          .getSimpleName());
            }
        }
        if (modeStatsUpdated) {
            StatPushUp.applyPvE(pushedStats, gamePlayer, result, databaseGame, multiplier);
        }
    }

    @Override
    public PushedStatTotals pushedStats() {
        return pushedStats;
    }

    @Override
    public void warmPushedStats() {
        pushedStats.warm(() -> {
            pushedStats.fillGeneral(
                    MultiPvEStats.super.getKills(),
                    MultiPvEStats.super.getAssists(),
                    MultiPvEStats.super.getDeaths(),
                    MultiPvEStats.super.getWins(),
                    MultiPvEStats.super.getLosses(),
                    MultiPvEStats.super.getPlays(),
                    MultiPvEStats.super.getDamage(),
                    MultiPvEStats.super.getHealing(),
                    MultiPvEStats.super.getAbsorbed(),
                    MultiPvEStats.super.getExperience()
            );
            pushedStats.fillPvE(
                    MultiPvEStats.super.getTotalTimePlayed(),
                    MultiPvEStats.super.getMobKills(),
                    MultiPvEStats.super.getMobAssists(),
                    MultiPvEStats.super.getMobDeaths()
            );
            long[] classXp = new long[Classes.VALUES.length];
            for (Classes classes : Classes.VALUES) {
                classXp[classes.ordinal()] = MultiPvEStats.super.getStat(classes, Stats::getExperience, Long::sum, 0L);
            }
            pushedStats.fillClassExperience(classXp);
        });
    }

    @Override
    public int getKills() {
        return PushedMultiPvEStats.super.getKills();
    }

    @Override
    public int getAssists() {
        return PushedMultiPvEStats.super.getAssists();
    }

    @Override
    public int getDeaths() {
        return PushedMultiPvEStats.super.getDeaths();
    }

    @Override
    public int getWins() {
        return PushedMultiPvEStats.super.getWins();
    }

    @Override
    public int getLosses() {
        return PushedMultiPvEStats.super.getLosses();
    }

    @Override
    public int getPlays() {
        return PushedMultiPvEStats.super.getPlays();
    }

    @Override
    public long getDamage() {
        return PushedMultiPvEStats.super.getDamage();
    }

    @Override
    public long getHealing() {
        return PushedMultiPvEStats.super.getHealing();
    }

    @Override
    public long getAbsorbed() {
        return PushedMultiPvEStats.super.getAbsorbed();
    }

    @Override
    public long getExperience() {
        return PushedMultiPvEStats.super.getExperience();
    }

    @Override
    public long getClassExperience(Classes classes) {
        return pushedClassExperience(classes);
    }

    @Override
    public long getTotalTimePlayed() {
        return PushedMultiPvEStats.super.getTotalTimePlayed();
    }

    @Override
    public Map<String, Long> getMobKills() {
        return PushedMultiPvEStats.super.getMobKills();
    }

    @Override
    public Map<String, Long> getMobAssists() {
        return PushedMultiPvEStats.super.getMobAssists();
    }

    @Override
    public Map<String, Long> getMobDeaths() {
        return PushedMultiPvEStats.super.getMobDeaths();
    }

    public int treeWalkKills() {
        return MultiPvEStats.super.getKills();
    }

    public Map<String, Long> treeWalkMobKills() {
        return MultiPvEStats.super.getMobKills();
    }

    @Override
    public long getTotalMobKills() {
        return PushedMultiPvEStats.super.getTotalMobKills();
    }

    public long getMobKillCount(String mobName) {
        return pushedMobKillCount(mobName);
    }

    public long getMobDeathCount(String mobName) {
        return pushedMobDeathCount(mobName);
    }


    public void addCurrency(Currencies currency, Long amount) {
        if (AdminCommand.BYPASSED_PLAYER_CURRENCIES.contains(this)) {
            return;
        }
        if (!currencies.containsKey(currency)) {
            currencies.put(currency, 0L);
        }
        this.currencies.put(currency, this.currencies.get(currency) + amount);

        Bukkit.getServer().getPluginManager().callEvent(new AddCurrencyEvent(this, currency, amount));

        CustomScoreboard.reloadPvEScoreboard(this);

        if (amount >= 0) {
            return;
        }
        DatabaseGameEvent gameEvent = null;
        DatabaseGameEvent currentGameEvent = DatabaseGameEvent.currentGameEvent;
        if (currentGameEvent != null && currentGameEvent.getEvent().currency == currency) {
            gameEvent = currentGameEvent;
        } else {
            for (GameEvents events : GameEvents.VALUES) {
                if (events.currency == currency) {
                    if (DatabaseGameEvent.PREVIOUS_GAME_EVENTS.containsKey(events)) {
                        gameEvent = DatabaseGameEvent.PREVIOUS_GAME_EVENTS.get(events);
                    }
                    break;
                }
            }
        }
        if (gameEvent == null) {
            return;
        }
        GameEvents event = gameEvent.getEvent();
        Map<Long, ? extends EventMode> eventsStats = event.eventsStatsFunction.apply(eventStats);
        long epochSecond = gameEvent.getStartDateSecond();
        EventMode eventMode = eventsStats.get(epochSecond);
        if (eventMode == null) {
            // if here then event just started and currency is being cleared
            return;
        }
        //event mode
        eventMode.addEventPointsSpent(-amount);
    }

    public void addCurrency(Currencies currency, int amount) {
        this.addCurrency(currency, (long) amount);
    }

    public void subtractCurrency(Currencies currency, int amount) {
        this.subtractCurrency(currency, (long) amount);
    }

    public ItemsManager getItemsManager() {
        return itemsManager;
    }

    public NewItemsManager getNewItemsManager() {
        return newItemsManager;
    }

    public ConsumableManager getConsumableManager() {
        if (consumableManager == null) {
            consumableManager = new ConsumableManager();
        }
        return consumableManager;
    }

    public DarkDescentProgress getDarkDescentProgress() {
        if (darkDescentProgress == null) {
            darkDescentProgress = new DarkDescentProgress();
        }
        return darkDescentProgress;
    }

    public void addMobDrops(MobDrop mobDrop, long amount) {
        if (AdminCommand.BYPASSED_PLAYER_CURRENCIES.contains(this)) {
            return;
        }
        if (!this.mobDrops.containsKey(mobDrop)) {
            this.mobDrops.put(mobDrop, amount);
        } else {
            this.mobDrops.put(mobDrop, this.mobDrops.get(mobDrop) + amount);
        }
    }

    public void addGems(Gem gem, long amount) {
        if (AdminCommand.BYPASSED_PLAYER_CURRENCIES.contains(this)) {
            return;
        }
        this.gems.merge(gem, amount, Long::sum);
    }

    public long getGems(Gem gem) {
        if (AdminCommand.BYPASSED_PLAYER_CURRENCIES.contains(this)) {
            return Long.MAX_VALUE;
        }
        return this.gems.getOrDefault(gem, 0L);
    }

    public Map<Gem, Long> getGems() {
        return gems;
    }

    public void subtractCurrency(Currencies currency, Long amount) {
        this.addCurrency(currency, -amount);
    }

    public DatabasePlayer getDatabasePlayer() {
        return databasePlayer;
    }

    public void setDatabasePlayer(DatabasePlayer databasePlayer) {
        this.databasePlayer = databasePlayer;
    }

    public void setCurrency(Currencies currency, Long amount) {
        if (AdminCommand.BYPASSED_PLAYER_CURRENCIES.contains(this)) {
            return;
        }
        this.currencies.put(currency, amount);
    }

    public DatabasePlayerPvEWaveDefenseDifficultyStats getEasyStats() {
        return waveDefenseStats.getEasyStats();
    }

    public DatabasePlayerPvEWaveDefenseDifficultyStats getNormalStats() {
        return waveDefenseStats.getNormalStats();
    }

    public DatabasePlayerPvEWaveDefenseDifficultyStats getHardStats() {
        return waveDefenseStats.getHardStats();
    }

    public DatabasePlayerPvEWaveDefenseDifficultyStats getExtremeStats() {
        return waveDefenseStats.getExtremeStats();
    }

    public DatabasePlayerPvEWaveDefenseDifficultyStats getEndlessStats() {
        return waveDefenseStats.getEndlessStats();
    }

    public List<AbstractWeapon> getWeaponInventory() {
        return weaponInventory;
    }

    public List<String> getFavoriteWeaponTitles() {
        if (favoriteWeaponTitles == null) {
            favoriteWeaponTitles = new ArrayList<>();
        }
        return favoriteWeaponTitles;
    }

    public List<MasterworksFairEntry> getMasterworksFairEntries() {
        return masterworksFairEntries;
    }

    public void addMasterworksFairEntry(MasterworksFairEntry entry) {
        this.masterworksFairEntries.add(entry);
    }

    public List<SupplyDropEntry> getSupplyDropEntries() {
        return supplyDropEntries;
    }

    public void addSupplyDropEntry(SupplyDropEntry entry) {
        if (supplyDropEntries.size() > 25) {
            this.supplyDropEntries = supplyDropEntries.subList(Math.max(supplyDropEntries.size() - 25, 0), supplyDropEntries.size());
        }
        this.supplyDropEntries.add(entry);
    }

    public List<MasterworksFairReward> getMasterworksFairRewards() {
        return masterworksFairRewards;
    }

    public void addReward(MasterworksFairReward reward) {
        this.masterworksFairRewards.add(reward);
    }

    public Long getCurrencyValue(Currencies currency) {
        if (AdminCommand.BYPASSED_PLAYER_CURRENCIES.contains(this)) {
            return Long.MAX_VALUE;
        }
        return this.currencies.getOrDefault(currency, 0L);
    }

    public void addOneCurrency(Currencies currency) {
        this.addCurrency(currency, 1L);
    }

    public void subtractOneCurrency(Currencies currency) {
        this.subtractCurrency(currency, 1L);
    }

    public boolean isCompletedTutorial() {
        return completedTutorial;
    }

    public void setCompletedTutorial(boolean completedTutorial) {
        this.completedTutorial = completedTutorial;
    }

    public Map<Quests, Long> getQuestsCompleted() {
        return questsCompleted;
    }

    public Map<Bounty, Long> getCompletedBounties() {
        return completedBounties;
    }

    public int getBountiesCompleted() {
        return bountiesCompleted;
    }

    public void addBountiesCompleted() {
        this.bountiesCompleted++;
    }

    public List<AbstractBounty> getActiveBounties() {
        return activeBounties;
    }

    public List<AbstractBounty> getTrackableBounties() {
        return activeBounties.stream()
                             .filter(abstractBounty -> abstractBounty != null && abstractBounty.isStarted() && abstractBounty.getProgress() != null)
                             .toList();
    }

    public List<PatreonReward> getPatreonRewards() {
        return patreonRewards;
    }

    public List<CompensationReward> getCompensationRewards() {
        return compensationRewards;
    }

    public List<GameEventReward> getGameEventRewards() {
        return gameEventRewards;
    }

    public List<PouchReward> getPouchRewards() {
        return pouchRewards;
    }

    public List<BountyReward> getBountyRewards() {
        return bountyRewards;
    }

    public Map<Specializations, List<AutoUpgradeProfile>> getAutoUpgradeProfiles() {
        return autoUpgradeProfiles;
    }

    public DatabasePlayerPvEEventStats getEventStats() {
        return eventStats;
    }

    public long getMobDrops(MobDrop mobDrop) {
        if (AdminCommand.BYPASSED_PLAYER_CURRENCIES.contains(this)) {
            return Long.MAX_VALUE;
        }
        return this.mobDrops.getOrDefault(mobDrop, 0L);
    }

    public Map<MobDrop, Long> getMobDrops() {
        return mobDrops;
    }

    public Map<String, Long> getIllusionVendorRewardsPurchased() {
        return illusionVendorRewardsPurchased;
    }

    public DatabasePlayerWaveDefenseStats getWaveDefenseStats() {
        return waveDefenseStats;
    }

    public DatabasePlayerOnslaughtStats getOnslaughtStats() {
        return onslaughtStats;
    }

    public DatabasePlayerAnomalyStats getAnomalyStats() {
        if (anomalyStats == null) {
            anomalyStats = new DatabasePlayerAnomalyStats();
        }
        return anomalyStats;
    }

    public Map<Specializations, Map<Integer, Instant>> getAlternativeMasteriesUnlocked() {
        return alternativeMasteriesUnlocked;
    }

    public Set<Ability<?>> getAlternativeMasteriesUnlockedAbilities() {
        return alternativeMasteriesUnlockedAbilities;
    }

    public Map<Integer, Set<Integer>> getAdventCalendarClaimed() {
        return adventCalendarClaimed;
    }


    @Override
    public Collection<PvEStatsWarlordsClasses<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>, PvEStatsWarlordsSpecs<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>>>> getStats() {
        List<PvEStatsWarlordsClasses<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>, PvEStatsWarlordsSpecs<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>>>> stats = new ArrayList<>();
        for (WaveDefenseStatsWarlordsClasses stat : waveDefenseStats.getStats()) {
            stats.add((PvEStatsWarlordsClasses<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>, PvEStatsWarlordsSpecs<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>>>)
                    (Object) stat);
        }
        for (OnslaughtStatsWarlordsClasses stat : onslaughtStats.getStats()) {
            stats.add((PvEStatsWarlordsClasses<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>, PvEStatsWarlordsSpecs<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>>>)
                    (Object) stat);
        }
        for (AnomalyStatsWarlordsClasses stat : getAnomalyStats().getStats()) {
            stats.add((PvEStatsWarlordsClasses<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>, PvEStatsWarlordsSpecs<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>>>)
                    (Object) stat);
        }
        for (PvEEventStatsWarlordsClasses<DatabaseGamePvEEvent<DatabaseGamePlayerPvEEvent>, DatabaseGamePlayerPvEEvent, PvEEventStats<DatabaseGamePvEEvent<DatabaseGamePlayerPvEEvent>, DatabaseGamePlayerPvEEvent>, PvEEventStatsWarlordsSpecs<DatabaseGamePvEEvent<DatabaseGamePlayerPvEEvent>, DatabaseGamePlayerPvEEvent, PvEEventStats<DatabaseGamePvEEvent<DatabaseGamePlayerPvEEvent>, DatabaseGamePlayerPvEEvent>>> stat : eventStats.getStats()) {
            stats.add((PvEStatsWarlordsClasses<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>, PvEStatsWarlordsSpecs<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase, PvEStats<DatabaseGamePvEBase<DatabaseGamePlayerPvEBase>, DatabaseGamePlayerPvEBase>>>)
                    (Object) stat);
        }
        return stats;
    }

    @Override
    public Collection<TracksAbilityStats> getAllAbilityStats() {
        return List.of(waveDefenseStats, onslaughtStats, getAnomalyStats(), eventStats);
    }

    public Map<String, Long> getSeasonalVendorRewardsPurchased() {
        return seasonalVendorRewardsPurchased;
    }
}