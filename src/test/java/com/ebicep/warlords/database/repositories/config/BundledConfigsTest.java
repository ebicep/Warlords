package com.ebicep.warlords.database.repositories.config;

import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BundledConfigsTest {

    private static final List<String> NAMESPACES = List.of("pve", "pvp");

    @Test
    void everyConfigIsBundled() throws IOException {
        for (ConfigManager.Config config : ConfigManager.CONFIGS) {
            Document repo = Document.parse(Files.readString(Path.of("config", config.getName() + ".json")));
            assertEquals(repo.get("data"), BundledConfigs.get(config.getName()), config.getName());
        }
    }

    @Test
    void schemaVersionHasToMatch() {
        assertEquals(3, BundledConfigs.getSchemaVersion(new Document("schemaVersion", 3)));
        assertEquals(1, BundledConfigs.getSchemaVersion(new Document()));
        assertFalse(BundledConfigs.hasSameSchema("GAME", new Document("schemaVersion", -1)));
    }

    @Test
    void loadedValuesWinOverBundledOnes() {
        AbilitiesConfig config = new AbilitiesConfig();
        config.load(Document.parse("""
                {"pve": {"guardianBeam": {"cooldown": 0, "shieldValues": []}}, "pvp": {"guardianBeam": {"cooldown": 5, "energyCost": 7}}}
                """));

        assertEquals(0f, config.getValue(NAMESPACES, "guardianBeam.cooldown", float.class));
        assertEquals(7f, config.getValue(NAMESPACES, "guardianBeam.energyCost", float.class));
        assertEquals(List.of(), config.getListValue(NAMESPACES, "guardianBeam.shieldValues", int.class));
        // optional values can be left out
        assertNull(config.getValue(NAMESPACES, "guardianBeam.name", String.class, null, true));
    }

    @Test
    void missingUpgradeSectionsAreAdded() {
        Document loadedMaster = Document.parse("{\"damage\": 5}");
        Map<String, Document> entries = new HashMap<>(Map.of("fireball", new Document("master", loadedMaster)));
        Document bundled = Document.parse("{\"treeA\": {}, \"master\": {\"damage\": 1}, \"master2\": {}, \"runOnce\": {}}");

        List<String> missing = UpgradeTreesConfig.addMissing(entries, Map.of("fireball", bundled, "frostbolt", bundled));

        assertEquals(List.of("fireball.master2", "fireball.treeA", "frostbolt"), missing.stream().sorted().toList());
        assertSame(loadedMaster, entries.get("fireball").get("master"));
        assertFalse(entries.get("fireball").containsKey("runOnce"));
        assertSame(bundled, entries.get("frostbolt"));
    }

}
