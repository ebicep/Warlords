package com.ebicep.warlords.database.repositories.config;

import com.ebicep.warlords.util.chat.ChatUtils;
import org.bson.Document;

import javax.annotation.Nullable;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Upgrade tree layouts and master upgrades for PvE ability branches.
 * <p>
 * Entries live under the "pve" namespace keyed by the ability's config field name (e.g. "fireball").
 * An entry may set "extends" to another entry's key to inherit every field it does not set itself.
 * "treeA" and "treeB" map slot names to tier values: {"cooldown": -5}, see {@link com.ebicep.warlords.pve.upgrades.UpgradeTierValues}.
 * "runOnce" and a master's "stats" map slot names to an operation: {"duration": {"add": 5}}.
 * Positive numbers raise a value and negative ones lower it, so less cooldown or energy cost is negative.
 * "defaults" holds the tierCost, masterCost, maxUpgrades and upgradesRequiredForMaster every ability uses.
 */
public class UpgradeTreesConfig implements ConfigManager.Config {

    public static final String NAMESPACE = "pve";
    public static final String DEFAULTS_KEY = "defaults";
    public static final int DEFAULT_TIER_COST = 5000;
    public static final int DEFAULT_MASTER_COST = 50000;

    private Document upgradeTreesConfig;
    /**
     * Incremented on every load so branches know to re-read values they cached
     */
    private int version = 0;

    @Override
    public String getName() {
        return "UPGRADE_TREES";
    }

    @Override
    public void load(Document doc) {
        this.upgradeTreesConfig = doc;
        this.version++;
    }

    @Override
    public Document getConfigDocument() {
        return this.upgradeTreesConfig;
    }

    public int getVersion() {
        return version;
    }

    /**
     * @return the entry with its "extends" chain merged in (own fields win), or null if there is no entry
     */
    @Nullable
    public Document getEntry(String key) {
        Document namespace = getNamespace();
        if (namespace == null) {
            return null;
        }
        Document merged = null;
        Set<String> seen = new LinkedHashSet<>();
        String current = key;
        while (current != null) {
            if (!seen.add(current)) {
                ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree extends cycle: " + String.join(" -> ", seen) + " -> " + current);
                break;
            }
            Document entry = namespace.get(current, Document.class);
            if (entry == null) {
                if (merged != null) {
                    ChatUtils.MessageType.CONFIG.sendErrorMessage("Upgrade tree " + key + " extends missing entry " + current);
                }
                break;
            }
            if (merged == null) {
                merged = new Document(entry);
            } else {
                for (var field : entry.entrySet()) {
                    merged.putIfAbsent(field.getKey(), field.getValue());
                }
            }
            current = entry.getString("extends");
        }
        if (merged != null) {
            merged.remove("extends");
        }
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
