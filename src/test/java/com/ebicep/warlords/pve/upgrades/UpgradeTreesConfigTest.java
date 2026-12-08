package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.database.repositories.config.UpgradeTreesConfig;
import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

import static org.junit.jupiter.api.Assertions.*;

class UpgradeTreesConfigTest {

    private static UpgradeTreesConfig loadRepoConfig() throws IOException {
        Document file = Document.parse(Files.readString(Path.of("config", "UPGRADE_TREES.json")));
        assertEquals("UPGRADE_TREES", file.getString("type"));
        UpgradeTreesConfig config = new UpgradeTreesConfig();
        config.load(file.get("data", Document.class));
        return config;
    }

    @Test
    void extendsInheritsTreesFromParent() throws IOException {
        UpgradeTreesConfig config = loadRepoConfig();
        Document parent = config.getEntry("arcaneShield");
        Document child = config.getEntry("arcaneShieldPyromancer");

        assertNotNull(child);
        assertEquals(parent.get("treeA"), child.get("treeA"));
        assertEquals(parent.get("treeB"), child.get("treeB"));
        assertFalse(child.containsKey("extends"));
    }

    @Test
    void ownFieldsWinOverParent() {
        UpgradeTreesConfig config = new UpgradeTreesConfig();
        config.load(Document.parse("""
                {"pve": {
                  "base": {"treeA": {"cooldownReduction": {"addPercent": 5}}, "treeB": {"energyCost": {"add": -1}}},
                  "child": {"extends": "base", "treeB": {"energyCost": {"add": -2}}}
                }}
                """));

        Document child = config.getEntry("child");
        assertEquals(new Document("energyCost", new Document("add", -2)), child.get("treeB"));
        assertNotNull(child.get("treeA"));
        assertNull(config.getEntry("missing"));
    }

    @Test
    void masterNumbersAreReadByPath() {
        UpgradeTreesConfig config = new UpgradeTreesConfig();
        config.load(Document.parse("""
                {"pve": {
                  "base": {"master": {"name": "A", "stats": {"energyCost": {"add": -5}}, "slowPercent": 25, "damage": {"min": 1.5, "max": 2}}},
                  "child": {"extends": "base"}
                }}
                """));

        assertEquals(25, config.getMasterNumber("child", "master.slowPercent"));
        assertEquals(1.5f, config.getMasterNumber("base", "master.damage.min"));
    }

    @Test
    void loadReplacesEverything() throws IOException {
        UpgradeTreesConfig config = loadRepoConfig();
        assertEquals(5000, config.getDefaults().getInteger("tierCost"));
        assertNotNull(config.getEntry("fireball"));
        config.load(new Document());
        assertNull(config.getEntry("fireball"));
        assertTrue(config.getDefaults().isEmpty());
    }

    @Test
    void numberScalesPerTier() {
        assertEquals(Map.of(1, 15f, 2, 30f, 3, 45f, 4, 60f), totals("{\"add\": 15}"));
        assertEquals(Map.of(1, 7.5f, 2, 15f, 3, 22.5f, 4, 30f), totals("{\"addPercent\": 7.5}"));
    }

    @Test
    void explicitTotalsAsListOrTiers() {
        assertEquals(Map.of(1, 25f, 2, 50f, 3, 100f, 4, 150f), totals("{\"add\": [25, 50, 100, 150]}"));
        assertEquals(Map.of(4, 2f), totals("{\"add\": {\"tier4\": 2}, \"unscaled\": true}"));
        assertEquals(Map.of(3, 5f, 4, 10f), totals("{\"addPercent\": {\"tier3\": 5, \"tier4\": 10}}"));
        assertEquals(Map.of(1, 0.5f), totals("{\"add\": [0.5]}"));
    }

    @Test
    void unscaledIsThePartBonusesDoNotScale() {
        assertEquals(0, UpgradeTierValues.getUnscaled(Document.parse("{\"add\": 5}"), 10));
        assertEquals(2, UpgradeTierValues.getUnscaled(Document.parse("{\"add\": 5, \"unscaled\": 2}"), 10));
        assertEquals(10, UpgradeTierValues.getUnscaled(Document.parse("{\"add\": 5, \"unscaled\": true}"), 10));
    }

    @Test
    void tierNeedsOneOperation() {
        assertNull(UpgradeTierValues.getOperation(Document.parse("{\"unscaled\": true}")));
        assertNull(UpgradeTierValues.getOperation(Document.parse("{\"add\": 5, \"addPercent\": 5}")));
        assertTrue(totals("{\"add\": \"5\"}").isEmpty());
    }

    @Test
    void tierLineFollowsTheOperationAndCanBeHidden() {
        assertEquals("+16% Proc Chance", describe("{v}% Proc Chance", false, 16));
        assertEquals("-2.5 Energy Cost", describe("{v} Energy Cost", false, -2.5f));
        assertEquals("+5 Energy Cost", describe("{v} Energy Cost", false, 5));
        assertEquals("+2s Duration", describe("{v}s Duration", false, 2));
        assertEquals("+10% Duration", describe("{v}s Duration", true, 10));
        assertEquals("+7.5% Damage", describe("{v} Damage", true, 7.5f));
        assertEquals("-5% Cooldown Reduction", describe("{v} Cooldown Reduction", true, -5));
        assertEquals("+15% Knockback\n+15% Cone range", describe("{v} Knockback\n{v} Cone range", true, 15));
        assertNull(describe(null, false, 16));
    }

    private static String describe(String line, boolean percent, float total) {
        return new UpgradeTreeBuilder.TierEntry(UpgradeSlot.stat(() -> 0f, v -> {}), null, line, percent, total).getDescription();
    }

    @Test
    void repoConfigTiersAllParse() throws IOException {
        UpgradeTreesConfig config = loadRepoConfig();
        Document namespace = config.getConfigDocument().get(UpgradeTreesConfig.NAMESPACE, Document.class);
        for (String key : namespace.keySet()) {
            if (key.equals(UpgradeTreesConfig.DEFAULTS_KEY)) {
                continue;
            }
            Document entry = config.getEntry(key);
            for (String tree : List.of("treeA", "treeB")) {
                entry.get(tree, new Document()).forEach((slot, value) -> {
                    String location = key + "." + tree + "." + slot;
                    Document tier = assertInstanceOf(Document.class, value, location);
                    String operation = UpgradeTierValues.getOperation(tier);
                    assertNotNull(operation, location);
                    assertFalse(UpgradeTierValues.getTierTotals(tier.get(operation)).isEmpty(), location);
                });
            }
            assertStatsHaveOneOperation(key + ".runOnce", entry.get("runOnce", new Document()));
            for (String masterKey : List.of("master", "master2")) {
                assertStatsHaveOneOperation(key + "." + masterKey, entry.get(masterKey, new Document()).get("stats", new Document()));
            }
        }
    }

    private static void assertStatsHaveOneOperation(String location, Document stats) {
        stats.forEach((slot, value) -> {
            Document stat = assertInstanceOf(Document.class, value, location + "." + slot);
            assertEquals(1, stat.size(), location + "." + slot);
            assertTrue(List.of("add", "addPercent", "multiply", "set").containsAll(stat.keySet()), location + "." + slot);
        });
    }

    private static SortedMap<Integer, Float> totals(String json) {
        Document tier = Document.parse(json);
        return UpgradeTierValues.getTierTotals(tier.get(UpgradeTierValues.getOperation(tier)));
    }

}
