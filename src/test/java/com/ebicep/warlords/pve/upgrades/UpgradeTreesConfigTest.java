package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.database.repositories.config.UpgradeTreesConfig;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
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
                  "base": {"treeA": {"cooldown": 5}, "treeB": {"energy": 1}},
                  "child": {"extends": "base", "treeB": {"energy": 2}}
                }}
                """));

        Document child = config.getEntry("child");
        assertEquals(new Document("energy", 2), child.get("treeB"));
        assertNotNull(child.get("treeA"));
        assertNull(config.getEntry("missing"));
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
    void valueShorthandScalesPerTier() {
        assertEquals(Map.of(1, 15f, 2, 30f, 3, 45f, 4, 60f), totals("{\"value\": 15}"));
    }

    @Test
    void bareNumberIsValueShorthand() {
        assertEquals(totals("{\"value\": 7.5}"), UpgradeTierValues.getTierTotals(UpgradeTierValues.toTier(7.5)));
    }

    @Test
    void explicitTotalsAsListOrTiers() {
        assertEquals(Map.of(1, 25f, 2, 50f, 3, 100f, 4, 150f), totals("{\"values\": [25, 50, 100, 150]}"));
        assertEquals(totals("{\"values\": [2, 4, 6, 16]}"), UpgradeTierValues.getTierTotals(UpgradeTierValues.toTier(List.of(2, 4, 6, 16))));
        assertEquals(Map.of(4, 2f), totals("{\"tier4\": 2, \"flat\": true}"));
        assertEquals(Map.of(3, 5f, 4, 10f), totals("{\"tier3\": 5, \"tier4\": 10}"));
        assertEquals(Map.of(1, 0.5f), totals("{\"values\": [0.5]}"));
    }

    @Test
    void flatIsThePartBonusesDoNotScale() {
        assertEquals(0, UpgradeTierValues.getFlat(Document.parse("{\"value\": 5}"), 10));
        assertEquals(2, UpgradeTierValues.getFlat(Document.parse("{\"value\": 5, \"flat\": 2}"), 10));
        assertEquals(10, UpgradeTierValues.getFlat(Document.parse("{\"value\": 5, \"flat\": true}"), 10));
    }

    @Test
    void missingValueGivesNoTiers() {
        assertTrue(totals("{\"flat\": true}").isEmpty());
    }

    @Test
    void modifierSlotReplacesRatherThanStacks() {
        FloatModifiable cooldown = new FloatModifiable(10);
        UpgradeSlot slot = UpgradeSlot.modifier(cooldown, FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f);
        slot.bindTo("treeB.cooldown");

        slot.applyTotal(-5);
        assertEquals(9.5f, cooldown.getCalculatedValue(), 1e-4);
        slot.applyTotal(-10);
        assertEquals(9f, cooldown.getCalculatedValue(), 1e-4);
    }

    @Test
    void slotsWithDifferentIdsDoNotOverwriteEachOther() {
        FloatModifiable energy = new FloatModifiable(70);
        UpgradeSlot a = UpgradeSlot.modifier(energy, FloatModifiable.ModifierType.ADDITIVE, 1);
        UpgradeSlot b = UpgradeSlot.modifier(energy, FloatModifiable.ModifierType.ADDITIVE, 1);
        a.bindTo("treeA.energy");
        b.bindTo("treeB.energy");

        a.applyTotal(-5);
        b.applyTotal(-10);
        assertEquals(55f, energy.getCalculatedValue(), 1e-4);
    }

    @Test
    void statSlotUsesBaseFromFirstTier() {
        float[] field = {35};
        UpgradeSlot slot = UpgradeSlot.intStat(() -> (int) field[0], v -> field[0] = v);

        slot.applyTotal(2.5f);
        assertEquals(37, field[0]);
        slot.applyTotal(5f);
        assertEquals(40, field[0]);
        slot.applyTotal(7.5f);
        assertEquals(42, field[0]);
    }

    @Test
    void masterAddAndMultiplyStackOnTiers() {
        float[] field = {7};
        UpgradeSlot slot = UpgradeSlot.stat(() -> field[0], v -> field[0] = v);
        slot.applyTotal(1);
        slot.multiply(2);
        assertEquals(16f, field[0]);

        FloatModifiable cooldown = new FloatModifiable(40);
        UpgradeSlot cooldownSlot = UpgradeSlot.modifier(cooldown, FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f);
        cooldownSlot.bindTo("master.stats[0].cooldown");
        cooldownSlot.multiply(.75f);
        assertEquals(30f, cooldown.getCalculatedValue(), 1e-4);
    }

    @Test
    void tierLineDescribesTotalsAndCanBeHidden() {
        UpgradeSlot slot = UpgradeSlot.stat(() -> 0f, v -> {});
        assertEquals("+16% Proc Chance", new UpgradeTreeBuilder.TierEntry(slot, null, "{v}% Proc Chance", 16).getDescription());
        assertEquals("+7.5% Proc Chance", new UpgradeTreeBuilder.TierEntry(slot, null, "{v}% Proc Chance", 7.5f).getDescription());
        assertEquals("-2.5 Energy Cost", new UpgradeTreeBuilder.TierEntry(slot, null, "{v} Energy Cost", -2.5f).getDescription());
        assertEquals("+5 Energy Cost", new UpgradeTreeBuilder.TierEntry(slot, null, "{v} Energy Cost", 5).getDescription());
        assertEquals("+5% Cooldown Reduction", new UpgradeTreeBuilder.TierEntry(slot, null, "{v}% Cooldown Reduction", 5).getDescription());
        assertEquals("-5% Cooldown Reduction", new UpgradeTreeBuilder.TierEntry(slot, null, "{v}% Cooldown Reduction", -5).getDescription());
        assertNull(new UpgradeTreeBuilder.TierEntry(slot, null, null, 16).getDescription());
    }

    @Test
    void runOnceAndMasterStatsStack() {
        FloatModifiable damage = new FloatModifiable(100);
        UpgradeSlot runOnce = UpgradeSlot.modifier(damage, FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f);
        UpgradeSlot master = UpgradeSlot.modifier(damage, FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f);
        runOnce.bindTo(UpgradeSlot.RUN_ONCE + "[0].damage");
        master.bindTo("master2.stats[0].damage");

        UpgradeSlot tier = UpgradeSlot.modifier(damage, FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f);
        tier.bindTo("treeA.damage");

        runOnce.multiply(1.3f);
        tier.applyTotal(30);
        assertEquals(160f, damage.getCalculatedValue(), 1e-3);
        master.multiply(2);
        assertEquals(320f, damage.getCalculatedValue(), 1e-3);
    }

    @Test
    void addIsFlatOnPercentSlots() {
        FloatModifiable cooldown = new FloatModifiable(40);
        UpgradeSlot slot = UpgradeSlot.modifier(cooldown, FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, .01f);
        slot.bindTo("runOnce.cooldown");
        slot.add(-6);
        assertEquals(34f, cooldown.getCalculatedValue(), 1e-4);
    }

    @Test
    void setReplacesTheBaseAndKeepsModifiers() {
        FloatModifiable radius = new FloatModifiable(10);
        UpgradeSlot slot = UpgradeSlot.modifier(radius, FloatModifiable.ModifierType.ADDITIVE, 1);
        slot.bindTo("treeA[0].radius");
        slot.applyTotal(2);
        slot.set(15);
        assertEquals(17f, radius.getCalculatedValue(), 1e-4);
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
                entry.get(tree, new Document()).forEach((slot, value) ->
                        assertFalse(UpgradeTierValues.getTierTotals(UpgradeTierValues.toTier(value)).isEmpty(), key + "." + tree + "." + slot));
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
            assertTrue(List.of("add", "multiply", "set").containsAll(stat.keySet()), location + "." + slot);
        });
    }

    private static SortedMap<Integer, Float> totals(String json) {
        return UpgradeTierValues.getTierTotals(Document.parse(json));
    }

}
