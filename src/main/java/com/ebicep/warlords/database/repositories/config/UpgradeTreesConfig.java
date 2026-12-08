package com.ebicep.warlords.database.repositories.config;

import com.ebicep.warlords.util.chat.ChatUtils;
import org.bson.Document;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Upgrade tree layouts and master upgrades for PvE ability branches.
 * <p>
 * Entries live under the "pve" namespace keyed by the ability's config field name (e.g. "fireball").
 * An entry may set "extends" to another entry's key to inherit every field it does not set itself.
 * "treeA", "treeB", "runOnce" and a master's "stats" map slot names to an operation, which also decides how lore shows it:
 * <pre>
 * {"add": 5}          +5   flat, before percents
 * {"addPercent": 5}   +5%  sums with every other percent
 * {"multiply": 2}     2x   multiplies everything, not for tiers, shown as +100% for cooldown
 * {"set": 5}               replaces the value, not for tiers
 * </pre>
 * "runOnce" is for changes relative to the PvP value. A value that is just different in PvE goes in the "pve" namespace of the ABILITIES config.
 * Values that are percents themselves, like a proc chance, use "add" to go from 20% to 25%.
 * Tier amounts can differ per tier, see {@link com.ebicep.warlords.pve.upgrades.UpgradeTierValues}.
 * Positive numbers raise a value and negative ones lower it, so a cheaper energy cost is negative and more cooldown reduction is positive.
 * "defaults" holds the tierCost, masterCost, maxUpgrades and upgradesRequiredForMaster every ability uses.
 * Entries, trees, masters and master numbers that are missing are taken from the bundled config.
 */
public class UpgradeTreesConfig implements ConfigManager.Config {

    public static final String NAMESPACE = "pve";
    public static final String DEFAULTS_KEY = "defaults";
    public static final int DEFAULT_TIER_COST = 5000;
    public static final int DEFAULT_MASTER_COST = 50000;
    private static final Set<String> NON_NUMBER_FIELDS = Set.of("name", "description", "stats");

    private static final List<String> REQUIRED_SECTIONS = List.of("treeA", "treeB", "master", "master2");

    /**
     * Where missing values come from, or null to leave them missing
     */
    @Nullable
    private final UpgradeTreesConfig bundled;
    private Document upgradeTreesConfig;
    /**
     * Every entry with its "extends" chain merged in, replaced on every load
     */
    private Map<String, Document> entries = Map.of();
    /**
     * Every number the code reads from each entry's master upgrades by dot path, e.g. "master2.damage.min", replaced on every load
     */
    private Map<String, Map<String, Float>> masterNumbers = Map.of();
    /**
     * Numbers already reported as missing, so one read every tick doesn't spam
     */
    private final Set<String> reportedNumbers = ConcurrentHashMap.newKeySet();

    public UpgradeTreesConfig() {
        this(null);
    }

    private UpgradeTreesConfig(@Nullable UpgradeTreesConfig bundled) {
        this.bundled = bundled;
    }

    static UpgradeTreesConfig withBundled() {
        UpgradeTreesConfig bundled = new UpgradeTreesConfig();
        bundled.load(BundledConfigs.get(bundled.getName()));
        return new UpgradeTreesConfig(bundled);
    }

    @Override
    public String getName() {
        return "UPGRADE_TREES";
    }

    @Override
    public void load(Document doc) {
        this.upgradeTreesConfig = doc;
        Map<String, Document> entries = new HashMap<>();
        Document namespace = getNamespace();
        if (namespace != null) {
            namespace.forEach((key, value) -> {
                if (value instanceof Document) {
                    entries.put(key, mergeEntry(namespace, key));
                }
            });
        }
        List<String> missing = bundled == null ? List.of() : addMissing(entries, bundled.entries);
        if (!missing.isEmpty()) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade trees missing from config, using the bundled ones: " + String.join(", ", missing));
        }
        Map<String, Map<String, Float>> masterNumbers = new HashMap<>();
        entries.forEach((key, entry) -> {
            Map<String, Float> numbers = new HashMap<>();
            for (String masterKey : List.of("master", "master2")) {
                if (entry.get(masterKey) instanceof Document master) {
                    master.forEach((name, value) -> {
                        if (!NON_NUMBER_FIELDS.contains(name)) {
                            addNumbers(key, masterKey + "." + name, value, numbers);
                        }
                    });
                }
            }
            masterNumbers.put(key, numbers);
        });
        this.entries = entries;
        this.masterNumbers = masterNumbers;
        this.reportedNumbers.clear();
    }

    /**
     * @return the entries and sections that were missing
     */
    static List<String> addMissing(Map<String, Document> entries, Map<String, Document> bundledEntries) {
        List<String> missing = new ArrayList<>();
        bundledEntries.forEach((key, bundledEntry) -> {
            Document entry = entries.putIfAbsent(key, bundledEntry);
            if (entry == null) {
                missing.add(key);
                return;
            }
            for (String section : REQUIRED_SECTIONS) {
                if (bundledEntry.containsKey(section) && entry.putIfAbsent(section, bundledEntry.get(section)) == null) {
                    missing.add(key + "." + section);
                }
            }
        });
        return missing;
    }

    private static void addNumbers(String key, String path, @Nullable Object value, Map<String, Float> numbers) {
        switch (value) {
            case Number number -> numbers.put(path, number.floatValue());
            case Document range -> range.forEach((name, bound) -> addNumbers(key, path + "." + name, bound, numbers));
            case null, default -> ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + key + "." + path + ": expected a number");
        }
    }

    /**
     * @param path dot path such as "master2.damage.min"
     * @return the number, or the bundled one if it's missing, which is reported once per load
     */
    public float getMasterNumber(String key, String path) {
        Float number = masterNumbers.getOrDefault(key, Map.of()).get(path);
        if (number != null) {
            return number;
        }
        float bundledNumber = bundled == null ? 0 : bundled.masterNumbers.getOrDefault(key, Map.of()).getOrDefault(path, 0f);
        if (reportedNumbers.add(key + "." + path)) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + key + "." + path + ": missing number, using " + bundledNumber);
        }
        return bundledNumber;
    }

    @Override
    public Document getConfigDocument() {
        return this.upgradeTreesConfig;
    }

    /**
     * @return the entry with its "extends" chain merged in (own fields win), or null if there is no entry
     */
    @Nullable
    public Document getEntry(String key) {
        return entries.get(key);
    }

    private static Document mergeEntry(Document namespace, String key) {
        Document merged = new Document();
        Set<String> seen = new LinkedHashSet<>();
        String current = key;
        while (current != null) {
            if (!seen.add(current)) {
                ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree extends cycle: " + String.join(" -> ", seen) + " -> " + current);
                break;
            }
            if (!(namespace.get(current) instanceof Document entry)) {
                ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + key + " extends missing entry " + current);
                break;
            }
            entry.forEach(merged::putIfAbsent);
            current = entry.getString("extends");
        }
        merged.remove("extends");
        return merged;
    }

    /**
     * @return the value at a dot path such as "master2.damage.min", or null if any part is missing
     */
    @Nullable
    public static Object getPath(@Nullable Document document, String path) {
        Object current = document;
        for (String part : path.split("\\.")) {
            if (!(current instanceof Document parent)) {
                return null;
            }
            current = parent.get(part);
        }
        return current;
    }

    public Document getDefaults() {
        Document namespace = getNamespace();
        Document defaults = namespace == null ? null : namespace.get(DEFAULTS_KEY, Document.class);
        return defaults == null ? new Document() : defaults;
    }

    @Nullable
    private Document getNamespace() {
        if (upgradeTreesConfig == null) {
            return null;
        }
        return upgradeTreesConfig.get(NAMESPACE, Document.class);
    }

}
