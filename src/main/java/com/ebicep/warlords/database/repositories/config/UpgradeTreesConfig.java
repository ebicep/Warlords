package com.ebicep.warlords.database.repositories.config;

import com.ebicep.warlords.util.chat.ChatUtils;
import org.bson.Document;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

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
 * Values that are percents themselves, like a proc chance, use "add" to go from 20% to 25%.
 * Tier amounts can differ per tier, see {@link com.ebicep.warlords.pve.upgrades.UpgradeTierValues}.
 * Positive numbers raise a value and negative ones lower it, so a cheaper energy cost is negative and more cooldown reduction is positive.
 * "defaults" holds the tierCost, masterCost, maxUpgrades and upgradesRequiredForMaster every ability uses.
 */
public class UpgradeTreesConfig implements ConfigManager.Config {

    public static final String NAMESPACE = "pve";
    public static final String DEFAULTS_KEY = "defaults";
    public static final int DEFAULT_TIER_COST = 5000;
    public static final int DEFAULT_MASTER_COST = 50000;

    private Document upgradeTreesConfig;
    /**
     * Every entry with its "extends" chain merged in, replaced on every load
     */
    private Map<String, Document> entries = Map.of();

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
        this.entries = entries;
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
