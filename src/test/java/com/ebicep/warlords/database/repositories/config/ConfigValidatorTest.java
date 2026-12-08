package com.ebicep.warlords.database.repositories.config;

import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfigValidatorTest {

    private static List<String> problems(String json, String bundled) {
        return ConfigValidator.getProblems(Document.parse(json), Document.parse(bundled));
    }

    @Test
    void repoConfigsAreValid() {
        for (ConfigManager.Config config : ConfigManager.CONFIGS) {
            Document data = BundledConfigs.get(config.getName());
            assertEquals(List.of(), ConfigValidator.getProblems(data, data), config.getName());
        }
    }

    @Test
    void emptyConfigIsRejected() {
        assertEquals(List.of("\"data\" is empty"), problems("{}", "{}"));
    }

    @Test
    void intervalsAndDivisorsHaveToBePositive() {
        assertEquals(
                List.of("pve.a.pulseIntervalTicks: 0 has to be at least 1", "pve.a.healPeriod: 0.5 has to be at least 1", "pve.a.tickSpeedMultiplier: 0 has to be above 0"),
                problems("{\"pve\": {\"a\": {\"pulseIntervalTicks\": 0, \"healPeriod\": 0.5, \"tickSpeedMultiplier\": 0}}}", "{}")
        );
        // not divided by on their own
        assertEquals(List.of(), problems("{\"pve\": {\"healthPerIntervalPerLevel\": -10, \"damageBoostPerIntervalPercent\": 0.4, \"tickSpeedMultiplier\": 0.5}}", "{}"));
    }

    @Test
    void numbersHaveToBeFinite() {
        assertEquals(1, ConfigValidator.getProblems(new Document("damage", Double.NaN), null).size());
        assertEquals(1, ConfigValidator.getProblems(new Document("damage", List.of(1, Double.POSITIVE_INFINITY)), null).size());
        assertEquals(1, ConfigValidator.getProblems(new Document("damage", 1e300), null).size());
    }

    @Test
    void typesHaveToMatchTheBundledConfig() {
        assertEquals(List.of("pve.damage: expected a number but got text"), problems("{\"pve\": {\"damage\": \"5\"}}", "{\"pve\": {\"damage\": 5}}"));
        assertEquals(List.of("pve: expected an object but got null"), problems("{\"pve\": null}", "{\"pve\": {}}"));
        // new and missing values are fine, and so are ints for floats
        assertEquals(List.of(), problems("{\"pve\": {\"damage\": 5, \"new\": \"a\"}}", "{\"pve\": {\"damage\": 5.5, \"other\": 1}}"));
        // tiers can be written in several ways
        assertEquals(List.of(), problems("{\"treeA\": {\"damage\": {\"add\": [1, 2]}}}", "{\"treeA\": {\"damage\": {\"add\": 5}}}"));
    }

}
