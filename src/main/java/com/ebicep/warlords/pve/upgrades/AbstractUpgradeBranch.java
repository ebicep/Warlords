package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.abilities.internal.Ability;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.Duration;
import com.ebicep.warlords.abilities.internal.HitBox;
import com.ebicep.warlords.abilities.internal.Splash;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.database.repositories.config.UpgradeTreesConfig;
import com.ebicep.warlords.database.DatabaseManager;
import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.database.repositories.player.pojos.pve.DatabasePlayerPvE;
import com.ebicep.warlords.events.player.ingame.pve.WarlordsUpgradeUnlockEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.RecordTimeElapsedOption;
import com.ebicep.warlords.menu.Menu;
import com.ebicep.warlords.player.general.Specializations;
import com.ebicep.warlords.player.general.settings.ChatSettings;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.Currencies;
import com.ebicep.warlords.pve.PvEUtils;
import com.ebicep.warlords.pve.Spendable;
import com.ebicep.warlords.util.bukkit.ItemBuilder;
import com.ebicep.warlords.util.bukkit.WordWrap;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.chat.DescriptionBuilder;
import com.ebicep.warlords.util.java.NumberFormat;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bson.Document;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import javax.annotation.Nullable;
import java.time.Instant;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.ebicep.warlords.menu.Menu.*;

public abstract class AbstractUpgradeBranch<T extends AbstractAbility> {

    private static final LinkedHashMap<Spendable, Long> ALTERNATIVE_MASTERY_COST = new LinkedHashMap<>() {{
        put(Currencies.ASCENDANT_SHARD, 1L);
    }};

    protected AbilityTree abilityTree;
    protected T ability;
    protected ItemStack itemStack;
    protected String itemName;

    protected List<Upgrade> treeA = new ArrayList<>();
    protected List<Upgrade> treeB = new ArrayList<>();
    protected Upgrade masterUpgrade = new Upgrade(
            "Name Placeholder",
            "Subname Placeholder",
            "Description Placeholder",
            999999999,
            () -> {

            }
    );
    protected Upgrade masterUpgrade2 = new Upgrade(
            "Name Placeholder",
            "Subname Placeholder",
            "Description Placeholder",
            999999999,
            () -> {

            }
    );

    private int maxUpgrades = 6;
    private int upgradesRequiredForMaster = 6;
    private int freeUpgrades = 0;

    public AbstractUpgradeBranch(AbilityTree abilityTree, T ability) {
        this.abilityTree = abilityTree;
        this.ability = ability;
        this.itemStack = abilityTree.getWarlordsPlayer().getItemStackForAbility(ability);
        this.itemName = ability.getName();
    }


    /**
     * Applies the config entry's "runOnce" stats, the changes every PvE player gets without buying anything.
     * Also called on branches that never had {@link #loadConfig()} called.
     */
    public void runOnce() {
        Document entry = getConfigEntry();
        if (entry == null) {
            return;
        }
        if (slots.isEmpty()) {
            registerAllSlots();
        }
        applyStats(UpgradeSlot.RUN_ONCE, getSlotValues(entry, "runOnce", getConfigKey()));
    }

    // ---------------------------------------------------------------------------------------------
    // Config (UPGRADE_TREES)
    // ---------------------------------------------------------------------------------------------

    private final Map<String, SlotDefinition> slots = new LinkedHashMap<>();
    /**
     * "add": 5 adds, "multiply": 2 doubles, "increase"/"reduce": 20 multiplies by 1.2/0.8, "set": 5 replaces the value
     */
    private static final List<String> STAT_OPERATIONS = List.of("add", "multiply", "increase", "reduce", "set");

    /**
     * @return this branch's key in the UPGRADE_TREES config
     */
    public String getConfigKey() {
        return ability.getUpgradeTreeKey();
    }

    /**
     * @return this branch's config entry with "extends" merged in, or null if it is missing
     */
    @Nullable
    public Document getConfigEntry() {
        return ConfigManager.UPGRADE_TREES_CONFIG.getEntry(getConfigKey());
    }

    /**
     * Builds the trees and master upgrades from config. Without a config entry the branch has no upgrades
     * and the ability keeps its own values. Called once after construction so subclass fields are set.
     */
    public final void loadConfig() {
        Document entry = getConfigEntry();
        if (entry == null) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + getConfigKey() + ": missing from the UPGRADE_TREES config, " + ability.getName() + " has no upgrades");
            return;
        }
        Document defaults = ConfigManager.UPGRADE_TREES_CONFIG.getDefaults();
        registerAllSlots();

        maxUpgrades = getInt(defaults, "maxUpgrades", maxUpgrades);
        upgradesRequiredForMaster = getInt(defaults, "upgradesRequiredForMaster", upgradesRequiredForMaster);
        int tierCost = getInt(defaults, "tierCost", UpgradeTreesConfig.DEFAULT_TIER_COST);
        int masterCost = getInt(defaults, "masterCost", UpgradeTreesConfig.DEFAULT_MASTER_COST);

        if (entry.containsKey("treeA")) {
            treeA.clear();
            buildTree(entry, "treeA", treeA, tierCost);
        }
        if (entry.containsKey("treeB")) {
            treeB.clear();
            buildTree(entry, "treeB", treeB, tierCost);
        }

        Document master = entry.get("master", Document.class);
        if (master != null) {
            masterUpgrade = buildMaster("master", master, masterCost, masterUpgrade, ability::getMasterDescriptionVariables);
        }
        Document master2 = entry.get("master2", Document.class);
        if (master2 != null) {
            masterUpgrade2 = buildMaster("master2", master2, masterCost, masterUpgrade2, ability::getMaster2DescriptionVariables);
        }
    }

    private void registerAllSlots() {
        slots.clear();
        registerDefaultSlots();
        registerSlots();
    }

    /**
     * Register slots that config can reference beyond the defaults (cooldownReduction, cooldown, energyCost, splashRadius, hitboxRadius, duration).
     * Use {@link #damageSlot}, {@link #healingSlot} and {@link #slot} with {@link UpgradeSlot#stat} for plain fields.
     * Values only "stats" and "runOnce" change use {@link #statSlot}, {@link #intStatSlot} and {@link #addSlot}, which have no tier name or line.
     */
    protected void registerSlots() {

    }

    /**
     * @param category tier name, or null to take the name from the next slot in the same tier
     * @param line     default tier description, {v} is replaced with the tier total and its sign, e.g. "+5" or "-5"
     */
    protected final void slot(String key, @Nullable UpgradeCategory category, @Nullable String line, Supplier<UpgradeSlot> slot) {
        slots.put(key, new SlotDefinition(category, line, slot));
    }

    /**
     * For values only "stats" and "runOnce" change, so there is no tier to name or describe.
     */
    protected final void slot(String key, Supplier<UpgradeSlot> slot) {
        slot(key, null, null, slot);
    }

    protected final void statSlot(String key, Supplier<Float> getter, Consumer<Float> setter) {
        slot(key, () -> UpgradeSlot.stat(getter, setter));
    }

    protected final void intStatSlot(String key, Supplier<Integer> getter, Consumer<Integer> setter) {
        slot(key, () -> UpgradeSlot.intStat(getter, setter));
    }

    /**
     * "add" adds a flat amount to the value(s).
     */
    protected final void addSlot(String key, FloatModifiable... values) {
        slot(key, () -> UpgradeSlot.modifier(List.of(values), FloatModifiable.ModifierType.ADDITIVE, 1));
    }

    protected final void damageSlot(String key, Value value) {
        slot(key, UpgradeCategory.DAMAGE, "{v}% Damage", () -> UpgradeSlot.modifier(values(value), FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f));
    }

    protected final void damageSlot(String key, Value.ValueHolder values) {
        slot(key, UpgradeCategory.DAMAGE, "{v}% Damage", () -> UpgradeSlot.modifier(values(values), FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f));
    }

    protected final void healingSlot(String key, Value.ValueHolder values) {
        slot(key, UpgradeCategory.HEALING, "{v}% Healing", () -> UpgradeSlot.modifier(values(values), FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f));
    }

    /**
     * Registers "projectileSpeed": +X% projectile speed.
     */
    protected final void projectileSpeedSlot(FloatModifiable projectileSpeed) {
        slot("projectileSpeed", UpgradeCategory.SPEED, "{v}% Projectile Speed", () -> UpgradeSlot.modifier(
                projectileSpeed,
                FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                .01f
        ));
    }

    /**
     * Registers a duration kept in ticks as a slot whose config values are seconds.
     */
    protected final void tickDurationSlot(String key, @Nullable UpgradeCategory category, @Nullable String line, Supplier<Integer> ticks, Consumer<Integer> setTicks) {
        slot(key, category, line, () -> UpgradeSlot.stat(() -> ticks.get() / 20f, seconds -> setTicks.accept(Math.round(seconds * 20))));
    }

    protected final void tickDurationSlot(String key, Supplier<Integer> ticks, Consumer<Integer> setTicks) {
        tickDurationSlot(key, null, null, ticks, setTicks);
    }

    /**
     * A master upgrade's effect when its name, description and cost come from config.
     * Runs after the config master's "stats".
     */
    protected static Upgrade masterEffect(Runnable effect) {
        return new Upgrade("Name Placeholder", "Subname Placeholder", "Description Placeholder", 999999999, effect);
    }

    protected final void healingSlot(String key, Value value) {
        slot(key, UpgradeCategory.HEALING, "{v}% Healing", () -> UpgradeSlot.modifier(values(value), FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f));
    }

    private static List<FloatModifiable> values(Value.ValueHolder holder) {
        List<FloatModifiable> values = new ArrayList<>();
        holder.getValues().forEach(value -> value.forEachValue(values::add));
        return values;
    }

    private static List<FloatModifiable> values(Value value) {
        List<FloatModifiable> values = new ArrayList<>();
        value.forEachValue(values::add);
        return values;
    }

    private void registerDefaultSlots() {
        // only for tiers, where positive means less cooldown
        slot("cooldownReduction", UpgradeCategory.COOLDOWN, "{v}% Cooldown Reduction", () -> UpgradeSlot.modifier(
                ability.getCooldown(),
                FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                -.01f
        ));
        // only for "stats" and "runOnce", which change the cooldown itself
        slot("cooldown", () -> UpgradeSlot.modifier(
                ability.getCooldown(),
                FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER,
                .01f
        ));
        slot("energyCost", UpgradeCategory.ENERGY, "{v} Energy Cost", () -> UpgradeSlot.modifier(
                ability.getEnergyCost(),
                FloatModifiable.ModifierType.ADDITIVE,
                1
        ));
        if (ability instanceof Splash splash) {
            slot("splashRadius", UpgradeCategory.SPLASH, "{v} Splash Radius", () -> UpgradeSlot.modifier(
                    splash.getSplashRadius(),
                    FloatModifiable.ModifierType.ADDITIVE,
                    1
            ));
        }
        if (ability instanceof HitBox hitBox) {
            slot("hitboxRadius", UpgradeCategory.HITBOX, "{v} Block Radius", () -> UpgradeSlot.modifier(
                    hitBox.getHitBoxRadius(),
                    FloatModifiable.ModifierType.ADDITIVE,
                    1
            ));
        }
        if (ability instanceof Duration duration) {
            // config values are seconds
            slot("duration", UpgradeCategory.DURATION, "{v}s Duration", () -> UpgradeSlot.modifier(
                    duration.getTickDuration(),
                    FloatModifiable.ModifierType.ADDITIVE,
                    20
            ));
        }
    }

    @Nullable
    private UpgradeSlot resolveSlot(String id, String key) {
        SlotDefinition definition = slots.get(key);
        if (definition == null) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + getConfigKey() + "." + id + ": unknown slot '" + key + "', known: " + slots.keySet());
            return null;
        }
        UpgradeSlot slot = definition.slot.get();
        slot.bindTo(id);
        return slot;
    }

    private void buildTree(Document entry, String treeKey, List<Upgrade> tree, int tierCost) {
        UpgradeTreeBuilder builder = UpgradeTreeBuilder.create(abilityTree, this);
        getSlotValues(entry, treeKey, getConfigKey()).forEach((key, value) -> {
            UpgradeSlot slot = resolveSlot(treeKey + "." + key, key);
            if (slot == null) {
                return;
            }
            SlotDefinition definition = slots.get(key);
            Document tier = UpgradeTierValues.toTier(value);
            String line = tier.containsKey("line") ? tier.getString("line") : definition.line;
            SortedMap<Integer, Float> totals = UpgradeTierValues.getTierTotals(tier);
            if (totals.isEmpty()) {
                ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + getConfigKey() + "." + treeKey + "." + key + ": needs a number, a list, \"value\", \"values\" or \"tier1\" to \"tier4\"");
            }
            totals.forEach((level, total) -> builder.addTierUpgrade(slot, definition.category, line, total, UpgradeTierValues.getFlat(tier, total), level));
        });
        builder.addTo(tree, tierCost);
    }

    private Upgrade buildMaster(String key, Document master, int cost, Upgrade javaUpgrade, Supplier<List<Object>> variables) {
        Runnable javaEffect = javaUpgrade.getOnUpgrade();
        String template = Objects.requireNonNullElse(master.getString("description"), "");
        if (template.isEmpty()) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + getConfigKey() + "." + key + ": missing description");
        }
        int placeholders = DescriptionBuilder.countVariablePlaceholders(template);
        int variableCount = variables.get().size();
        if (placeholders != variableCount) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + getConfigKey() + "." + key + ": " + placeholders + " placeholders, " + variableCount + " variables");
        }
        Document stats = getSlotValues(master, "stats", getConfigKey() + "." + key);
        return new Upgrade(
                Objects.requireNonNullElse(master.getString("name"), "ERROR"),
                ability.getName() + " - Master Upgrade",
                () -> DescriptionBuilder.fromTemplate(template, variables.get()),
                cost,
                () -> {
                    applyStats(key + ".stats", stats);
                    javaEffect.run();
                }
        );
    }

    /**
     * @return the slot name -> value map at the key, empty if it's missing or not a map
     */
    private static Document getSlotValues(Document parent, String key, String location) {
        Object value = parent.get(key);
        if (value instanceof Document slotValues) {
            return slotValues;
        }
        if (value != null) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + location + "." + key + ": expected {\"slot\": value}");
        }
        return new Document();
    }

    private void applyStats(String location, Document stats) {
        stats.forEach((slotKey, value) -> {
            if (!(value instanceof Document stat)) {
                ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + getConfigKey() + "." + location + "." + slotKey + ": expected an operation such as {\"add\": 5}");
                return;
            }
            UpgradeSlot slot = resolveSlot(location + "." + slotKey, slotKey);
            if (slot == null) {
                return;
            }
            for (String operation : STAT_OPERATIONS) {
                if (!(stat.get(operation) instanceof Number number)) {
                    continue;
                }
                float amount = number.floatValue();
                switch (operation) {
                    case "add" -> slot.add(amount);
                    case "multiply" -> slot.multiply(amount);
                    case "increase" -> slot.multiply(1 + amount / 100);
                    case "reduce" -> slot.multiply(1 - amount / 100);
                    case "set" -> slot.set(amount);
                }
            }
        });
    }

    private static int getInt(Document document, String key, int defaultValue) {
        return document.get(key) instanceof Number value ? value.intValue() : defaultValue;
    }

    /**
     * Passes the list of numbers at the path to the setter. If it's missing the ability keeps its own values.
     */
    protected final void setConfigFloats(String path, Consumer<List<Float>> setter) {
        if (UpgradeTreesConfig.getPath(getConfigEntry(), path) instanceof List<?> list) {
            setter.accept(new ArrayList<>(list.stream().map(value -> ((Number) value).floatValue()).toList()));
            return;
        }
        ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + getConfigKey() + "." + path + ": expected a list of numbers");
    }

    public void openUpgradeBranchMenu() {
        WarlordsPlayer warlordsPlayer = abilityTree.getWarlordsPlayer();
        if (!(warlordsPlayer.getEntity() instanceof Player player)) {
            return;
        }
        Menu menu = new Menu("Upgrades", 9 * 6);

        addBranchToMenu(menu, treeA, 2, 4);
        addBranchToMenu(menu, treeB, 6, 4);
        boolean hasSecondMaster = !masterUpgrade2.getName().equals("Name Placeholder");
        menu.setItem(
                hasSecondMaster ? 3 : 4,
                0,
                masterBranchItem(masterUpgrade, false).get(),
                (m, e) -> {
                    if (e.isLeftClick()) {
                        purchaseMasterUpgrade(warlordsPlayer, masterUpgrade, false);
                    } else if (!masterUpgrade.isUnlocked()) {
                        onAutoUpgrade(AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER, 0);
                    }
                }
        );
        if (hasSecondMaster) {
            DatabasePlayer databasePlayer = DatabaseManager.getPlayer(warlordsPlayer.getUuid());
            DatabasePlayerPvE pveStats = databasePlayer.getPveStats();
            Ability<?> abilityRegistry = Ability.getAbility(ability.getClass());
            Set<Ability<?>> alternativeMasteriesUnlockedAbilities = pveStats.getAlternativeMasteriesUnlockedAbilities();
            Map<Specializations, Map<Integer, Instant>> alternativeMasteriesUnlocked = pveStats.getAlternativeMasteriesUnlocked();
            int upgradeBranchIndex = abilityTree.getUpgradeBranches().indexOf(this);
            boolean unlocked = alternativeMasteriesUnlockedAbilities.contains(abilityRegistry);
            ItemBuilder masterBranchItem = masterBranchItem(masterUpgrade2, !unlocked);
            if (!unlocked) {
                masterBranchItem.name(
                        masterBranchItem.getName()
                                        .append(Component.text(" [LOCKED]", NamedTextColor.RED, TextDecoration.BOLD))
                );
                masterBranchItem.addLore(PvEUtils.getCostLore(ALTERNATIVE_MASTERY_COST, true));
            }
            menu.setItem(
                    5,
                    0,
                    masterBranchItem.get(),
                    (m, e) -> {
                        if (!unlocked) {
                            for (Map.Entry<Spendable, Long> spendableIntegerEntry : ALTERNATIVE_MASTERY_COST.entrySet()) {
                                Spendable spendable = spendableIntegerEntry.getKey();
                                Long cost = spendableIntegerEntry.getValue();
                                if (spendable.getFromPlayer(databasePlayer) < cost) {
                                    warlordsPlayer.sendMessage(Component.text("You need ", NamedTextColor.RED)
                                                                        .append(spendable.getCostColoredName(cost))
                                                                        .append(Component.text(" to permanently unlock this master upgrade.", NamedTextColor.RED))
                                    );
                                    warlordsPlayer.playSound(warlordsPlayer.getLocation(), Sound.ENTITY_VILLAGER_NO, 2, 0.5f);
                                    return;
                                }
                            }
                            Menu.openConfirmationMenu(player,
                                    "Confirm Purchase",
                                    3,
                                    Component.text("Permanently Unlock Mastery", NamedTextColor.GREEN),
                                    PvEUtils.getCostLore(ALTERNATIVE_MASTERY_COST, true),
                                    Component.text("Go Back", NamedTextColor.RED),
                                    Collections.emptyList(),
                                    (m2, e2) -> {
                                        ALTERNATIVE_MASTERY_COST.forEach((spendable, aLong) -> spendable.subtractFromPlayer(databasePlayer, aLong));
                                        alternativeMasteriesUnlocked.putIfAbsent(warlordsPlayer.getSpecClass(), new HashMap<>());
                                        alternativeMasteriesUnlocked.get(warlordsPlayer.getSpecClass()).put(upgradeBranchIndex, Instant.now());
                                        alternativeMasteriesUnlockedAbilities.add(abilityRegistry);
                                        DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
                                        openUpgradeBranchMenu();
                                    },
                                    (m2, e2) -> openUpgradeBranchMenu(),
                                    (m2) -> {
                                    }
                            );
                            return;
                        }
                        if (e.isLeftClick()) {
                            purchaseMasterUpgrade(warlordsPlayer, masterUpgrade2, false);
                        } else if (!masterUpgrade2.isUnlocked()) {
                            onAutoUpgrade(AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER2, 0);
                        }
                    }
            );
        }


        menu.setItem(4, 3,
                new ItemBuilder(Material.DIAMOND)
                        .name(Component.text("Insignia: ", NamedTextColor.GRAY)
                                       .append(Component.text("❂ " + NumberFormat.addCommas(warlordsPlayer.getCurrency()), NamedTextColor.GOLD)))
                        .lore(
                                Component.text("Upgrades Remaining: ", NamedTextColor.GRAY).append(Component.text(maxUpgrades, NamedTextColor.GREEN)),
                                Component.text("Free Upgrades Available: ", NamedTextColor.GRAY)
                                         .append(Component.text(getFreeUpgrades() + (abilityTree.canSpendGlobalFreeUpgrade() ? abilityTree.getFreeUpgrades() : 0), NamedTextColor.GREEN)),
                                Component.empty()
                        )
                        .addLore(WordWrap.wrap(Component.text("Note: Free Upgrades are only available for the first upgrade in each branch.", NamedTextColor.GRAY), 160))
                        .get(),
                ACTION_DO_NOTHING
        );

        menu.setItem(3, 5, MENU_BACK, (m, e) -> abilityTree.openAbilityTree());
        menu.setItem(4, 5, MENU_CLOSE, ACTION_CLOSE_MENU);
        menu.openForPlayer(player);
    }

    public void purchaseMasterUpgrade(WarlordsPlayer player, Upgrade upgrade, boolean autoUpgraded) {
        purchaseMasterUpgrade(player, upgrade, autoUpgraded, false);
    }

    public void purchaseMasterUpgrade(WarlordsPlayer player, Upgrade upgrade, boolean autoUpgraded, boolean force) {
        boolean isMasterUpgrade = masterUpgrade.equals(upgrade);
        boolean isMasterUpgrade2 = masterUpgrade2.equals(upgrade);
        if (!force) {
            if (isMasterUpgrade2) {
                DatabasePlayer databasePlayer = DatabaseManager.getPlayer(player.getUuid());
                boolean unlocked = databasePlayer.getPveStats().getAlternativeMasteriesUnlockedAbilities().contains(Ability.getAbility(ability.getClass()));
                if (!unlocked) {
                    player.sendMessage(Component.text("You have not unlocked this alternative mastery yet!", NamedTextColor.RED));
                    return;
                }
            }
            if (isMasterUpgrade && masterUpgrade2.isUnlocked() ||
                    isMasterUpgrade2 && masterUpgrade.isUnlocked()
            ) {
                player.sendMessage(Component.text("You already unlocked a master upgrade for this ability.", NamedTextColor.RED));
                return;
            }
            if (player.getAbilityTree().getMaxMasterUpgrades() <= 0) {
                player.sendMessage(Component.text("You cannot unlock this master upgrade, maximum master upgrades reached.", NamedTextColor.RED));
                return;
            }
            if (player.getCurrency() < upgrade.getCurrencyCost()) {
                player.sendMessage(Component.text("You do not have enough Insignia (❂) to buy this upgrade!", NamedTextColor.RED));
                return;
            }
            if (upgrade.isUnlocked()) {
                player.sendMessage(Component.text("You already unlocked this upgrade.", NamedTextColor.RED));
                return;
            }
        }

        if (!force && upgradesRequiredForMaster > 0) {
            String s = upgradesRequiredForMaster == 1 ? "" : "s";
            player.sendMessage(Component.text("You need to unlock " + upgradesRequiredForMaster + " more upgrade" + s + " before unlocking the master upgrade!",
                    NamedTextColor.RED
            ));
            return;
        }

        upgrade.getOnUpgrade().run();
        upgrade.setUnlocked(true);
        if (isMasterUpgrade) {
            ability.setPveMasterUpgrade(true);
        } else if (isMasterUpgrade2) {
            ability.setPveMasterUpgrade2(true);
        }

        abilityTree.setMaxMasterUpgrades(abilityTree.getMaxMasterUpgrades() - 1);
        player.subtractCurrency(upgrade.getCurrencyCost());
        Utils.playGlobalSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 500f, 0.8f);

        globalAnnouncement(player.getGame(), upgrade, ability, autoUpgraded);

        player.updateInventory(false);
        if (!autoUpgraded) {
            openUpgradeBranchMenu();
        }

        abilityTree.getUpgradeLog().add(new AbilityTree.UpgradeLog(
                        RecordTimeElapsedOption.getTicksElapsed(player.getGame()),
                        upgrade.getName(),
                        PlainTextComponentSerializer.plainText().serialize(upgrade.getDescription().stream().collect(Component.toComponent(Component.newline())))
                )
        );
    }

    private void onAutoUpgrade(AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType upgradeType, int upgradeIndex) {
        int branchIndex = abilityTree.getUpgradeBranches().indexOf(this);
        AutoUpgradeProfile autoUpgradeProfile = abilityTree.getAutoUpgradeProfile();
        boolean contains = autoUpgradeProfile
                .getAutoUpgradeEntries()
                .stream()
                .anyMatch(autoUpgradeEntry -> autoUpgradeEntry.getBranchIndex() == branchIndex &&
                        autoUpgradeEntry.getUpgradeType() == upgradeType &&
                        autoUpgradeEntry.getUpgradeIndex() == upgradeIndex
                );
        WarlordsPlayer player = abilityTree.getWarlordsPlayer();
        if (contains) {
            AutoUpgradeProfile.AutoUpgradeEntry lastEntry = autoUpgradeProfile
                    .getAutoUpgradeEntries()
                    .get(autoUpgradeProfile.getAutoUpgradeEntries().size() - 1);
            boolean isLastEntry = lastEntry.getBranchIndex() == branchIndex &&
                    lastEntry.getUpgradeType() == upgradeType &&
                    lastEntry.getUpgradeIndex() == upgradeIndex;
            if (isLastEntry) {
                //remove
                autoUpgradeProfile.getAutoUpgradeEntries().remove(autoUpgradeProfile.getAutoUpgradeEntries().size() - 1);
                openUpgradeBranchMenu();
            } else {
                //error message
                player.sendMessage(Component.text("You can only remove the last upgrade in the auto upgrade queue.", NamedTextColor.RED));
            }
        } else {
            //checks
            List<AutoUpgradeProfile.AutoUpgradeEntry> branchEntries = autoUpgradeProfile
                    .getAutoUpgradeEntries()
                    .stream()
                    .filter(autoUpgradeEntry -> autoUpgradeEntry.getUpgradeType() != AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER &&
                            autoUpgradeEntry.getUpgradeType() != AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER2 &&
                            autoUpgradeEntry.getBranchIndex() == branchIndex &&
                            !autoUpgradeEntry.getUpgradeType().getUpgradeFunction.apply(this).get(autoUpgradeEntry.getUpgradeIndex()).isUnlocked()
                    )
                    .toList();
            int branchUpgradesInQueue = branchEntries.size();
            if (upgradeType == AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER || upgradeType == AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER2) {
                if (upgradeType == AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER && autoUpgradeProfile.getAutoUpgradeEntries()
                                                                                                               .stream()
                                                                                                               .filter(entry -> entry.getBranchIndex() == branchIndex)
                                                                                                               .anyMatch(entry -> entry.getUpgradeType() == AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER2) ||
                        upgradeType == AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER2 && autoUpgradeProfile.getAutoUpgradeEntries()
                                                                                                                    .stream()
                                                                                                                    .filter(entry -> entry.getBranchIndex() == branchIndex)
                                                                                                                    .anyMatch(entry -> entry.getUpgradeType() == AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER)
                ) {
                    player.sendMessage(Component.text("You cannot queue this master upgrade, you already have a master upgrade queue for this ability.", NamedTextColor.RED));
                    return;
                }
                int masterUpgradesInQueue = (int) autoUpgradeProfile
                        .getAutoUpgradeEntries()
                        .stream()
                        .filter(autoUpgradeEntry -> autoUpgradeEntry.getUpgradeType() == AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER &&
                                !abilityTree.getUpgradeBranches().get(autoUpgradeEntry.getBranchIndex()).getMasterUpgrade().isUnlocked()
                        )
                        .filter(autoUpgradeEntry -> autoUpgradeEntry.getUpgradeType() == AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.MASTER2 &&
                                !abilityTree.getUpgradeBranches().get(autoUpgradeEntry.getBranchIndex()).getMasterUpgrade2().isUnlocked()
                        )
                        .count();
                if (masterUpgradesInQueue >= player.getAbilityTree().getMaxMasterUpgrades()) {
                    player.sendMessage(Component.text("You cannot queue this master upgrade, maximum master upgrades reached.", NamedTextColor.RED));
                    return;
                }
                if (upgradesRequiredForMaster - branchUpgradesInQueue > 0) {
                    player.sendMessage(Component.text("You cannot queue this master upgrade, you need to unlock or queue all upgrades first.", NamedTextColor.RED));
                    return;
                }
            } else {
                if (upgradeIndex != 0) {
                    if (!upgradeType.getUpgradeFunction.apply(this).get(upgradeIndex - 1).isUnlocked() &&
                            branchEntries.stream().noneMatch(autoUpgradeEntry -> autoUpgradeEntry.getUpgradeType() == upgradeType &&
                                    autoUpgradeEntry.getUpgradeIndex() == upgradeIndex - 1)
                    ) {
                        player.sendMessage(Component.text("You need to unlock or queue the previous upgrade first!", NamedTextColor.RED));
                        return;
                    }
                }
                if (branchUpgradesInQueue >= maxUpgrades) {
                    player.sendMessage(Component.text("You cannot queue this upgrade, maximum upgrades for this ability reached.", NamedTextColor.RED));
                    return;
                }
            }
            autoUpgradeProfile.addEntry(branchIndex, upgradeIndex, upgradeType);
            openUpgradeBranchMenu();
        }
        DatabasePlayer databasePlayer = DatabaseManager.getPlayer(player.getUuid());
        DatabaseManager.queueUpdatePlayerAsync(databasePlayer);
    }

    private void addBranchToMenu(Menu menu, List<Upgrade> tree, int x, int y) {
        WarlordsPlayer player = abilityTree.getWarlordsPlayer();
        for (int i = 0; i < tree.size(); i++) {
            Upgrade upgrade = tree.get(i);
            int finalI = i;
            menu.setItem(
                    x,
                    y - i,
                    branchItem(upgrade),
                    (m, e) -> {
                        if (e.isLeftClick()) {
                            purchaseUpgrade(tree, player, upgrade, finalI, false);
                        } else if (!upgrade.isUnlocked()) {
                            AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType upgradeType = null;
                            if (tree == treeA) {
                                upgradeType = AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.A;
                            } else if (tree == treeB) {
                                upgradeType = AutoUpgradeProfile.AutoUpgradeEntry.UpgradeType.B;
                            }
                            if (upgradeType != null) {
                                onAutoUpgrade(upgradeType, finalI);
                            }
                        }
                    }
            );
        }
    }

    public void purchaseUpgrade(List<Upgrade> tree, WarlordsPlayer player, Upgrade upgrade, int upgradeIndex, boolean autoUpgraded) {
        if (upgrade.isUnlocked()) {
            player.sendMessage(Component.text("You already unlocked this upgrade.", NamedTextColor.RED));
            return;
        }
        if (upgradeIndex != 0) {
            if (!tree.get(upgradeIndex - 1).isUnlocked()) {
                player.sendMessage(Component.text("You need to unlock the previous upgrade first!", NamedTextColor.RED));
                return;
            }
        }

        boolean branchFree = isBranchFreeUpgrade(upgrade);
        boolean isFree = branchFree || abilityTree.canSpendGlobalFreeUpgrade();
        if (player.getCurrency() < upgrade.getCurrencyCost() && !isFree) {
            player.sendMessage(Component.text("You do not have enough Insignia (❂) to buy this upgrade!", NamedTextColor.RED));
            return;
        }
        if (maxUpgrades <= 0) {
            player.sendMessage(Component.text("You cannot unlock this upgrade, maximum upgrades reached.", NamedTextColor.RED));
            return;
        }

        upgrade.getOnUpgrade().run();
        upgrade.setUnlocked(true);
        maxUpgrades--;
        upgradesRequiredForMaster--;

        if (isFree) {
            if (branchFree) {
                setFreeUpgrades(getFreeUpgrades() - 1);
            } else {
                abilityTree.setFreeUpgrades(abilityTree.getFreeUpgrades() - 1);
            }
        } else {
            player.subtractCurrency(upgrade.getCurrencyCost());
        }
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 500, 1.3f);

        Bukkit.getPluginManager().callEvent(new WarlordsUpgradeUnlockEvent(player, upgrade));
        globalAnnouncement(player.getGame(), upgrade, ability, autoUpgraded);
        new BukkitRunnable() {
            @Override
            public void run() {
                player.updateInventory(false);
            }
        }.runTaskLater(Warlords.getInstance(), 1);
        if (!autoUpgraded) {
            openUpgradeBranchMenu();
        }

        abilityTree.getUpgradeLog().add(new AbilityTree.UpgradeLog(
                        RecordTimeElapsedOption.getTicksElapsed(player.getGame()),
                        upgrade.getName(),
                        PlainTextComponentSerializer.plainText().serialize(upgrade.getDescription().stream().collect(Component.toComponent(Component.newline())))
                )
        );
    }

    private ItemBuilder masterBranchItem(Upgrade upgrade, boolean stopAtDescription) {
        ItemBuilder itemBuilder = new ItemBuilder(upgrade.isUnlocked() ? new ItemStack(Material.ORANGE_WOOL) : new ItemStack(Material.WHITE_WOOL))
                .name(Component.text(upgrade.getName(), NamedTextColor.GOLD, TextDecoration.BOLD));
        if (upgrade.getSubName() != null) {
            itemBuilder.addLore(
                    Component.text(upgrade.getSubName(), upgrade.isUnlocked() ? NamedTextColor.RED : NamedTextColor.DARK_GRAY),
                    Component.empty()
            );
        }
        for (Component component : upgrade.getDescription()) {
            itemBuilder.addLore(component.color(upgrade.isUnlocked() ? NamedTextColor.RED : NamedTextColor.DARK_GRAY));
        }
        if (stopAtDescription) {
            return itemBuilder;
        }
        itemBuilder.addLore(
                Component.empty(),
                Component.text("Cost: ", NamedTextColor.GRAY).append(Component.text("❂ " + upgrade.getCurrencyCost(), NamedTextColor.GOLD))
        );
        if (!upgrade.isUnlocked()) {
            Component position = abilityTree.getAutoUpgradeProfile().getPosition(abilityTree, upgrade);
            if (position != null) {
                itemBuilder.addLore(
                        Component.text("Auto Upgrade Position: ", NamedTextColor.GRAY).append(position),
                        Component.empty(),
                        Component.textOfChildren(
                                Component.text("RIGHT-CLICK", NamedTextColor.YELLOW, TextDecoration.BOLD),
                                Component.text(" to remove from auto upgrade queue.", NamedTextColor.GRAY)
                        )
                );
                itemBuilder.enchant(Enchantment.RESPIRATION, 1);
            } else {
                itemBuilder.addLore(
                        Component.empty(),
                        Component.textOfChildren(
                                Component.text("RIGHT-CLICK", NamedTextColor.YELLOW, TextDecoration.BOLD),
                                Component.text(" to add to auto upgrade queue.", NamedTextColor.GRAY)
                        )
                );
            }
        }
        return itemBuilder;
    }

    private ItemStack branchItem(Upgrade upgrade) {
        boolean unlocked = upgrade.isUnlocked();
        ItemBuilder itemBuilder = new ItemBuilder(unlocked ? new ItemStack(Material.ORANGE_WOOL) : new ItemStack(Material.LIGHT_GRAY_WOOL))
                .name(Component.text(upgrade.getName(), unlocked ? NamedTextColor.GOLD : NamedTextColor.RED))
                .lore(upgrade.getDescription(unlocked ? NamedTextColor.GREEN : NamedTextColor.GRAY));
        if (!unlocked) {
            boolean isFree = isBranchFreeUpgrade(upgrade) || abilityTree.canSpendGlobalFreeUpgrade();
            itemBuilder.addLore(Component.empty(),
                    Component.text("Cost: ", NamedTextColor.GRAY)
                             .append(Component.text("❂ " + upgrade.getCurrencyCost() + (isFree ? " (Free)" : ""), NamedTextColor.GOLD))
            );
        }
        if (!unlocked) {
            Component position = abilityTree.getAutoUpgradeProfile().getPosition(abilityTree, upgrade);
            if (position != null) {
                itemBuilder.addLore(
                        Component.text("Auto Upgrade Position: ", NamedTextColor.GRAY).append(position),
                        Component.empty(),
                        Component.textOfChildren(
                                Component.text("RIGHT-CLICK", NamedTextColor.YELLOW, TextDecoration.BOLD),
                                Component.text(" to remove from auto upgrade queue.", NamedTextColor.GRAY)
                        )
                );
                itemBuilder.enchant(Enchantment.RESPIRATION, 1);
            } else {
                itemBuilder.addLore(
                        Component.empty(),
                        Component.textOfChildren(
                                Component.text("RIGHT-CLICK", NamedTextColor.YELLOW, TextDecoration.BOLD),
                                Component.text(" to add to auto upgrade queue.", NamedTextColor.GRAY)
                        )
                );
            }
        }
        return itemBuilder.get();
    }

    private void globalAnnouncement(Game game, Upgrade upgrade, T ability, boolean autoUpgraded) {
        Component prefix = autoUpgraded ? AutoUpgradeProfile.AUTO_UPGRADE_PREFIX : Component.empty();
        game.forEachOnlinePlayer((p, t) -> {
            DatabasePlayer databasePlayer = DatabaseManager.getPlayer(p.getUniqueId(), true);
            if (databasePlayer.getChatUpgradeMode() != ChatSettings.ChatUpgrade.ALL) {
                return;
            }
            if (upgrade.equals(masterUpgrade) || upgrade.equals(masterUpgrade2)) {
                p.sendMessage(Component.textOfChildren(
                        prefix,
                        Component.text(abilityTree.getWarlordsPlayer().getName(), NamedTextColor.AQUA),
                        Component.text(" has unlocked ", NamedTextColor.YELLOW),
                        Component.textOfChildren(
                                Component.text(ability.getName() + " - ", NamedTextColor.GOLD),
                                Component.text(upgrade.getName(), NamedTextColor.RED, TextDecoration.BOLD),
                                Component.text("!", NamedTextColor.GOLD)
                        ).hoverEvent(HoverEvent.showText(Component.textOfChildren(
                                Component.text(upgrade.getName(), NamedTextColor.RED, TextDecoration.BOLD),
                                Component.newline(),
                                upgrade.getDescription(NamedTextColor.GREEN).stream().collect(Component.toComponent(Component.newline()))
                        )))
                ));
            } else {
                p.sendMessage(Component.textOfChildren(
                        prefix,
                        Component.text(abilityTree.getWarlordsPlayer().getName(), NamedTextColor.AQUA),
                        Component.text(" has unlocked ", NamedTextColor.YELLOW),
                        Component.text(ability.getName() + " - " + upgrade.getName() + "!", NamedTextColor.GOLD)
                                 .hoverEvent(HoverEvent.showText(Component.textOfChildren(
                                         Component.text(upgrade.getName(), NamedTextColor.GOLD),
                                         Component.newline(),
                                         upgrade.getDescription(NamedTextColor.GREEN).stream().collect(Component.toComponent(Component.newline()))
                                 )))
                ));
            }
        });
    }

    public T getAbility() {
        return ability;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public String getItemName() {
        return itemName;
    }

    public void updateInventory(WarlordsPlayer wp) {
        wp.updateInventory(false);
    }

    public int getMaxUpgrades() {
        return maxUpgrades;
    }

    public void setMaxUpgrades(int maxUpgrades) {
        this.maxUpgrades = maxUpgrades;
    }

    private boolean isBranchFreeUpgrade(Upgrade upgrade) {
        return getFreeUpgrades() > 0 && (treeA.indexOf(upgrade) == 0 || treeB.indexOf(upgrade) == 0);
    }

    public int getFreeUpgrades() {
        return freeUpgrades;
    }

    public void setFreeUpgrades(int freeUpgrades) {
        this.freeUpgrades = freeUpgrades;
        this.freeUpgrades = Math.min(2, this.freeUpgrades);
    }

    public List<Upgrade> getTreeA() {
        return treeA;
    }

    public List<Upgrade> getTreeB() {
        return treeB;
    }

    public Upgrade getMasterUpgrade() {
        return masterUpgrade;
    }

    public Upgrade getMasterUpgrade2() {
        return masterUpgrade2;
    }

    private record SlotDefinition(@Nullable UpgradeCategory category, @Nullable String line, Supplier<UpgradeSlot> slot) {
    }

}
