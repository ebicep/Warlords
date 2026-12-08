package com.ebicep.warlords.database.repositories.config;

import com.ebicep.warlords.util.chat.ChatUtils;
import org.bson.Document;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The repo's config/*.json from when the plugin was built, so they always have what this version of the code reads.
 * Used for whatever the loaded configs are missing.
 */
public final class BundledConfigs {

    private static final Map<String, Optional<Document>> FILES = new ConcurrentHashMap<>();

    /**
     * Problems already reported since the last load, so values read often don't spam
     */
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private BundledConfigs() {
    }

    static void clearReported() {
        REPORTED.clear();
    }

    /**
     * @return the config's bundled "data", after reporting why it's needed
     */
    @Nullable
    static Document getForMissing(ConfigManager.Config config, List<String> namespaces, String key) {
        String problem = config.getConfigDocument() == null ? " read before it was loaded" : " is missing (" + String.join(",", namespaces) + ") (" + key + ")";
        if (REPORTED.add(config.getName() + problem)) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage("Config " + config.getName() + problem + ", using the bundled one");
        }
        return get(config.getName());
    }

    /**
     * @param name a config's {@link ConfigManager.Config#getName()}
     * @return the config's "data", or null if the plugin was built without it
     */
    @Nullable
    public static Document get(String name) {
        return getFile(name).map(file -> file.get("data", Document.class)).orElse(null);
    }

    /**
     * A config's "schemaVersion" goes up when values are renamed, moved or change meaning, so a plugin without those changes doesn't load it.
     *
     * @return whether this version of the plugin can read the config
     */
    static boolean hasSameSchema(String name, Document file) {
        return getFile(name).map(bundled -> getSchemaVersion(bundled) == getSchemaVersion(file)).orElse(true);
    }

    static int getSchemaVersion(Document file) {
        return file.get("schemaVersion") instanceof Number version ? version.intValue() : 1;
    }

    private static Optional<Document> getFile(String name) {
        return FILES.computeIfAbsent(name, BundledConfigs::read);
    }

    private static Optional<Document> read(String name) {
        try (InputStream inputStream = BundledConfigs.class.getResourceAsStream("/config/" + name + ".json")) {
            if (inputStream != null) {
                return Optional.of(Document.parse(new String(inputStream.readAllBytes(), StandardCharsets.UTF_8)));
            }
            ChatUtils.MessageType.CONFIG.sendErrorMessage("The plugin has no bundled " + name + " config");
        } catch (IOException | RuntimeException e) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage(e);
        }
        return Optional.empty();
    }

}
