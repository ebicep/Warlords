package com.ebicep.warlords.database.repositories.config;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class ConfigManager {

    public static final List<String> DEFAULT_NAMESPACES = List.of("pvp", "pve", "weapon", "td");
    public static final List<String> PVE_NAMESPACES = List.of("pve", "pvp", "weapon", "td");
    public static final List<String> TD_NAMESPACES = List.of("td", "pve", "pvp", "weapon");
    public static final AbilitiesConfig ABILITIES_CONFIG = new AbilitiesConfig();
    public static final SpecBoostConfig SPEC_BOOST_CONFIG = new SpecBoostConfig();
    public static final SpecializationsConfig SPECIALIZATIONS_CONFIG = new SpecializationsConfig();
    public static final GameConfig GAME_CONFIG = new GameConfig();
    public static final MobsConfig MOBS_CONFIG = new MobsConfig();
    public static final NewItemsConfig NEW_ITEMS_CONFIG = new NewItemsConfig();
    public static final FeatureFlagsConfig FEATURE_FLAGS_CONFIG = new FeatureFlagsConfig();
    public static final WeaponsConfig WEAPONS_CONFIG = new WeaponsConfig();
    public static final UpgradeTreesConfig UPGRADE_TREES_CONFIG = UpgradeTreesConfig.withBundled();
    public static final Config[] CONFIGS = {ABILITIES_CONFIG, SPEC_BOOST_CONFIG, SPECIALIZATIONS_CONFIG, GAME_CONFIG, MOBS_CONFIG, NEW_ITEMS_CONFIG, FEATURE_FLAGS_CONFIG, WEAPONS_CONFIG, UPGRADE_TREES_CONFIG};
    public static final String COLLECTION_NAME = "Config";

    /**
     * @return the files or types of the configs that were rejected, which keep their previous version
     */
    public static List<String> loadConfigs(MongoDatabase warlordsDatabase) {
        ChatUtils.MessageType.CONFIG.sendMessage("Loading config from database...");
        // read everything first so losing the connection halfway changes nothing
        List<Document> docs = warlordsDatabase.getCollection(COLLECTION_NAME).find().into(new ArrayList<>());
        BundledConfigs.clearReported();
        List<String> rejected = new ArrayList<>();
        for (Document doc : docs) {
            if (!loadConfig(doc)) {
                rejected.add(String.valueOf(doc.get("type")));
            }
        }
        loadMissingConfigs();
        ChatUtils.MessageType.CONFIG.sendMessage("Finished loading config from database.");
        return rejected;
    }

    /**
     * Loads the bundled version of every config that has never been loaded.
     */
    private static void loadMissingConfigs() {
        for (Config config : CONFIGS) {
            Document bundled = config.getConfigDocument() == null ? BundledConfigs.get(config.getName()) : null;
            if (bundled != null) {
                ChatUtils.MessageType.CONFIG.sendErrorMessage("Config " + config.getName() + " was not loaded, using the bundled one");
                tryLoad(config, bundled);
            }
        }
    }

    /**
     * Loads the config if nothing is wrong with it, otherwise the previous version stays.
     *
     * @return false if it was rejected
     */
    private static boolean loadConfig(Document doc) {
        Object type = doc.get("type");
        for (Config config : CONFIGS) {
            if (type instanceof String name && config.getName().equalsIgnoreCase(name)) {
                if (!BundledConfigs.hasSameSchema(config.getName(), doc)) {
                    ChatUtils.MessageType.CONFIG.sendErrorMessage("Rejected config " + config.getName() + ": schemaVersion " + BundledConfigs.getSchemaVersion(doc) + " is for another version of the plugin");
                    return false;
                }
                return loadConfig(config, doc.get("data"));
            }
        }
        ChatUtils.MessageType.CONFIG.sendMessage("Skipped config with unknown type: " + type);
        return true;
    }

    private static boolean loadConfig(Config config, @Nullable Object data) {
        Document bundled = BundledConfigs.get(config.getName());
        List<String> problems = data instanceof Document document ? ConfigValidator.getProblems(document, bundled) : List.of("\"data\" is missing or not an object");
        if (!problems.isEmpty()) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Rejected config " + config.getName() + ": " + String.join(", ", problems));
            return false;
        }
        Document previous = config.getConfigDocument();
        if (tryLoad(config, (Document) data)) {
            ChatUtils.MessageType.CONFIG.sendMessage("Loaded config: " + config.getName());
            return true;
        }
        Document fallback = previous == null ? bundled : previous;
        if (fallback != null) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Config " + config.getName() + " failed to load, going back to the " + (previous == null ? "bundled" : "previous") + " one");
            tryLoad(config, fallback);
        }
        return false;
    }

    private static boolean tryLoad(Config config, Document data) {
        try {
            config.load(data);
            return true;
        } catch (RuntimeException e) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage(e);
            return false;
        }
    }

    /**
     * @return the files or types of the configs that were rejected, which keep their previous version
     */
    public static List<String> loadConfigsFromFolder() {
        BundledConfigs.clearReported();
        List<String> rejected = readConfigFolder();
        loadMissingConfigs();
        return rejected;
    }

    private static List<String> readConfigFolder() {
        List<String> rejected = new ArrayList<>();
        Path dirPath = Paths.get(Warlords.getInstance().getDataFolder().toString(), "config");
        if (!Files.isDirectory(dirPath)) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Config folder does not exist: " + dirPath);
            return rejected;
        }
        try (Stream<Path> paths = Files.list(dirPath)) {
            paths.filter(Files::isRegularFile)
                 .filter(p -> p.toString().toLowerCase().endsWith(".json"))
                 .forEach(path -> {
                     String fileName = path.getFileName().toString();
                     try {
                         if (!loadConfig(Document.parse(Files.readString(path)))) {
                             rejected.add(fileName);
                         }
                     } catch (IOException | RuntimeException e) { // invalid JSON is a RuntimeException
                         ChatUtils.MessageType.CONFIG.sendErrorMessage("Rejected config file " + fileName);
                         ChatUtils.MessageType.CONFIG.sendErrorMessage(e);
                         rejected.add(fileName);
                     }
                 });
        } catch (IOException e) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage(e);
        }
        return rejected;
    }

    public static <T> T getAbilityConfigValue(List<String> namespaces, String key, Class<T> fieldType) {
        return ABILITIES_CONFIG.getValue(namespaces, key, fieldType);
    }

    public static <T> List<T> getAbilityConfigListValue(List<String> namespaces, String key, Class<T> fieldType) {
        return ABILITIES_CONFIG.getListValue(namespaces, key, fieldType);
    }

    public static <T> T getSpecBoostConfigValue(List<String> namespaces, String key, Class<T> fieldType) {
        return SPEC_BOOST_CONFIG.getValue(namespaces, key, fieldType);
    }

    public static <T> T getSpecBoostConfigValue(List<String> namespaces, String key, Class<T> fieldType, boolean optionalField) {
        return SPEC_BOOST_CONFIG.getValue(namespaces, key, fieldType, optionalField);
    }

    public static <T> T getSpecBoostConfigValue(List<String> namespaces, String key, Class<T> fieldType, T defaultValue, boolean optionalField) {
        return SPEC_BOOST_CONFIG.getValue(namespaces, key, fieldType, defaultValue, optionalField);
    }

    public static <T> List<T> getSpecBoostConfigListValue(List<String> namespaces, String key, Class<T> fieldType) {
        return SPEC_BOOST_CONFIG.getListValue(namespaces, key, fieldType);
    }

    public static <T> List<T> getSpecBoostConfigListValue(List<String> namespaces, String key, Class<T> fieldType, boolean optionalField) {
        return SPEC_BOOST_CONFIG.getListValue(namespaces, key, fieldType, optionalField);
    }

    public static <T> T getSpecsConfigValue(List<String> namespaces, String key, Class<T> fieldType) {
        return SPECIALIZATIONS_CONFIG.getValue(namespaces, key, fieldType);
    }

    public static <T> List<T> getSpecsConfigListValue(List<String> namespaces, String key, Class<T> fieldType) {
        return SPECIALIZATIONS_CONFIG.getListValue(namespaces, key, fieldType);
    }

    public static <T> T getGameConfigValue(List<String> namespaces, String key, Class<T> fieldType) {
        return GAME_CONFIG.getValue(namespaces, key, fieldType);
    }

    public static <T> T getGameConfigValue(List<String> namespaces, String key, Class<T> fieldType, T defaultValue) {
        return GAME_CONFIG.getValue(namespaces, key, fieldType, defaultValue);
    }

    public static <T> T getNewItemsConfigValue(List<String> namespaces, String key, Class<T> fieldType) {
        return NEW_ITEMS_CONFIG.getValue(namespaces, key, fieldType);
    }

    public static <T> List<T> getNewItemsConfigListValue(List<String> namespaces, String key, Class<T> fieldType) {
        return NEW_ITEMS_CONFIG.getListValue(namespaces, key, fieldType);
    }

    public static <T> Map<String, T> getNewItemsConfigMapValue(List<String> namespaces, String key, Class<T> valueType) {
        return NEW_ITEMS_CONFIG.getMapValue(namespaces, key, valueType);
    }

    public interface Config {

        String getName();

        void load(Document doc);

        Document getConfigDocument();

        default <T> T getValue(List<String> namespaces, String key, Class<T> fieldType) {
            return getValue(namespaces, key, fieldType, false);
        }

        default <T> T getValue(List<String> namespaces, String key, Class<T> fieldType, T defaultValue) {
            return getValue(namespaces, key, fieldType, defaultValue, false);
        }

        default <T> T getValue(List<String> namespaces, String key, Class<T> fieldType, boolean optionalField) {
            return getValue(namespaces, key, fieldType, ConfigUtils.defaultValue(fieldType), optionalField);
        }

        /**
         * @param optionalField whether the value can be left out of the config, which then gives the default value instead of the bundled one
         */
        default <T> T getValue(List<String> namespaces, String key, Class<T> fieldType, T defaultValue, boolean optionalField) {
            Document document = getConfigDocument();
            T value = document == null ? null : ConfigUtils.getValue(document, namespaces, key, fieldType, null, true);
            if (value != null) {
                return value;
            }
            if (document != null && optionalField) {
                return defaultValue;
            }
            return ConfigUtils.getValue(BundledConfigs.getForMissing(this, namespaces, key), namespaces, key, fieldType, defaultValue, optionalField);
        }

        default <T> List<T> getListValue(List<String> namespaces, String key, Class<T> itemType) {
            return getListValue(namespaces, key, itemType, false);
        }

        default <T> List<T> getListValue(List<String> namespaces, String key, Class<T> itemType, boolean optionalField) {
            return ConfigUtils.getListValue(getDocumentWith(namespaces, key, optionalField), namespaces, key, itemType, optionalField);
        }

        default <T> Map<String, T> getMapValue(List<String> namespaces, String key, Class<T> valueType) {
            return getMapValue(namespaces, key, valueType, false);
        }

        default <T> Map<String, T> getMapValue(List<String> namespaces, String key, Class<T> valueType, boolean optionalField) {
            return ConfigUtils.getMapValue(getDocumentWith(namespaces, key, optionalField), namespaces, key, valueType, optionalField);
        }

        /**
         * @return the loaded config, or the bundled one if a required list or map is missing. An empty one isn't missing.
         */
        private Document getDocumentWith(List<String> namespaces, String key, boolean optionalField) {
            Document document = getConfigDocument();
            if (document != null && (optionalField || namespaces.stream().anyMatch(namespace -> UpgradeTreesConfig.getPath(document, namespace + "." + key) != null))) {
                return document;
            }
            return BundledConfigs.getForMissing(this, namespaces, key);
        }

    }

}
