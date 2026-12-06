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
                  "base": {"treeA": [{"slot": "cooldown", "value": 5}], "masterCost": 1},
                  "child": {"extends": "base", "masterCost": 2}
                }}
                """));

        Document child = config.getEntry("child");
        assertEquals(2, child.getInteger("masterCost"));
        assertNotNull(child.get("treeA"));
        assertNull(config.getEntry("missing"));
    }

    @Test
    void defaultsAreReadAndVersionBumpsOnLoad() throws IOException {
        UpgradeTreesConfig config = loadRepoConfig();
        assertEquals(5000, config.getDefaults().getInteger("tierCost"));
        int version = config.getVersion();
        config.load(new Document());
        assertEquals(version + 1, config.getVersion());
        assertTrue(config.getDefaults().isEmpty());
    }

    @Test
    void valueShorthandScalesPerTier() {
        assertEquals(Map.of(1, 15f, 2, 30f, 3, 45f, 4, 60f), totals("{\"value\": 15}"));
    }

    @Test
    void valueWithLevelsScalesFromFirstLevel() {
        assertEquals(Map.of(4, 50f), totals("{\"value\": 50, \"levels\": [4]}"));
        assertEquals(Map.of(3, 2f, 4, 4f), totals("{\"value\": 2, \"levels\": [3, 4]}"));
    }

    @Test
    void explicitValuesListAndMap() {
        assertEquals(Map.of(1, 25f, 2, 50f, 3, 100f, 4, 150f), totals("{\"values\": [25, 50, 100, 150]}"));
        assertEquals(Map.of(4, 2f), totals("{\"values\": {\"4\": 2}}"));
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
        assertTrue(totals("{\"slot\": \"cooldown\"}").isEmpty());
    }

    @Test
    void modifierSlotReplacesRatherThanStacks() {
        FloatModifiable cooldown = new FloatModifiable(10);
        UpgradeSlot slot = UpgradeSlot.modifier(UpgradeCategory.COOLDOWN, "+{v}%", cooldown, FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, -.01f);
        slot.bindTo("treeB.cooldown");

        slot.applyTotal(5);
        assertEquals(9.5f, cooldown.getCalculatedValue(), 1e-4);
        slot.applyTotal(10);
        assertEquals(9f, cooldown.getCalculatedValue(), 1e-4);
    }

    @Test
    void slotsWithDifferentIdsDoNotOverwriteEachOther() {
        FloatModifiable energy = new FloatModifiable(70);
        UpgradeSlot a = UpgradeSlot.modifier(UpgradeCategory.ENERGY, "-{v}", energy, FloatModifiable.ModifierType.ADDITIVE, -1);
        UpgradeSlot b = UpgradeSlot.modifier(UpgradeCategory.ENERGY, "-{v}", energy, FloatModifiable.ModifierType.ADDITIVE, -1);
        a.bindTo("treeA.energy");
        b.bindTo("treeB.energy");

        a.applyTotal(5);
        b.applyTotal(10);
        assertEquals(55f, energy.getCalculatedValue(), 1e-4);
    }

    @Test
    void statSlotUsesBaseFromFirstTier() {
        float[] field = {35};
        UpgradeSlot slot = UpgradeSlot.intStat(UpgradeCategory.SHIELD, "+{v}%", () -> (int) field[0], v -> field[0] = v);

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
        UpgradeSlot slot = UpgradeSlot.stat(UpgradeCategory.HITBOX, "+{v}", () -> field[0], v -> field[0] = v);
        slot.applyTotal(1);
        slot.multiply(2);
        assertEquals(16f, field[0]);

        FloatModifiable cooldown = new FloatModifiable(40);
        UpgradeSlot cooldownSlot = UpgradeSlot.modifier(UpgradeCategory.COOLDOWN, "+{v}%", cooldown, FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, -.01f);
        cooldownSlot.bindTo("master.stats[0].cooldown");
        cooldownSlot.multiply(.75f);
        assertEquals(30f, cooldown.getCalculatedValue(), 1e-4);
    }

    @Test
    void upgradeTypeDescribesTotalsAndCanBeHidden() {
        UpgradeSlot slot = UpgradeSlot.stat(UpgradeCategory.LUCK, "+{v}% Proc Chance", () -> 0f, v -> {});
        UpgradeTypes.NamedUpgradeType type = (UpgradeTypes.NamedUpgradeType) UpgradeSlot.asUpgradeType(slot, slot.line());
        assertEquals("Fortune", type.getName());
        assertEquals("+16% Proc Chance", type.getDescription(16));
        assertEquals("+7.5% Proc Chance", type.getDescription(7.5));
        assertNull(UpgradeSlot.asUpgradeType(slot, null).getDescription(16));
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
                for (Document tier : entry.getList(tree, Document.class, List.of())) {
                    assertNotNull(tier.getString("slot"), key + "." + tree);
                    assertFalse(UpgradeTierValues.getTierTotals(tier).isEmpty(), key + "." + tree + " " + tier.toJson());
                }
            }
        }
    }

    private static SortedMap<Integer, Float> totals(String json) {
        return UpgradeTierValues.getTierTotals(Document.parse(json));
    }

}
