package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.database.repositories.config.UpgradeTreesConfig;
import org.bson.Document;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Keeps schemas/UPGRADE_TREES.schema.json, which gives editors autocomplete and typo checks for config/UPGRADE_TREES.json, in line with the code.
 * Names are read from the Java source because some abilities need server classes tests don't have.
 */
class UpgradeTreesSchemaTest {

    private static final Path SCHEMA = Path.of("schemas", "UPGRADE_TREES.schema.json");
    private static final Path SOURCE = Path.of("src/main/java/com/ebicep/warlords");
    private static final List<String> MASTERS = List.of("master", "master2");

    private static final Pattern CLASS_HEADER = Pattern.compile("^public (?:\\w+ )*(?:class|interface) (\\w+)([^{]*)\\{", Pattern.MULTILINE);
    private static final Pattern ABILITY_KEY = Pattern.compile("AbstractAbilityBuilder\\.create\\(\"(\\w+)\"\\)");
    private static final Pattern BRANCH = Pattern.compile("return new (\\w+)\\(abilityTree, this\\)");
    private static final Pattern SLOT = Pattern.compile("\\b(slot|\\w+Slot)\\(\\s*\"(\\w+)\"(?:[^;]*?UpgradeSlot\\.(\\w+)\\()?");
    private static final Pattern MASTER_NUMBER = Pattern.compile("(\\.)?\\b(master2?|activeMaster)(?:Value|Int|Range)\\(\"(\\w+)(?:\\.\\w+)?\"\\)");

    /**
     * Which operations a slot supports: plain fields can't use "addPercent" in "stats", and custom slots are percents only tiers can use
     */
    private enum SlotType {
        MODIFIER, PLAIN, CUSTOM_PERCENT
    }

    /**
     * What config can set for one ability
     */
    private record Names(Map<String, SlotType> slots, Map<String, Set<String>> masterNumbers) {
    }

    private static final Map<String, String> SOURCES = new HashMap<>();
    private static final Map<String, Names> NAMES = new TreeMap<>();
    private static Document config;

    @BeforeAll
    static void readNames() throws IOException {
        config = Document.parse(Files.readString(Path.of("config", "UPGRADE_TREES.json")))
                         .get("data", Document.class)
                         .get(UpgradeTreesConfig.NAMESPACE, Document.class);
        List<String> abilityClasses = new ArrayList<>();
        for (String directory : List.of("abilities", "pve/upgrades")) {
            try (Stream<Path> paths = Files.walk(SOURCE.resolve(directory))) {
                for (Path path : paths.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                    String className = path.getFileName().toString().replace(".java", "");
                    SOURCES.put(className, Files.readString(path));
                    if (directory.equals("abilities")) {
                        abilityClasses.add(className);
                    }
                }
            }
        }
        // a number read off another ability, like a totem's, could belong to any ability
        Map<String, Set<String>> sharedNumbers = newMasterNumbers();
        SOURCES.values().forEach(source -> addMasterNumbers(source, true, sharedNumbers));

        for (String abilityClass : abilityClasses) {
            Matcher key = ABILITY_KEY.matcher(SOURCES.get(abilityClass));
            List<String> abilityTypes = getTypes(abilityClass);
            Optional<String> branch = abilityTypes.stream().map(SOURCES::get).map(BRANCH::matcher).filter(Matcher::find).map(matcher -> matcher.group(1)).findFirst();
            if (key.find() && branch.isPresent()) {
                NAMES.put(key.group(1), readNames(abilityTypes, getTypes(branch.get()), sharedNumbers));
            }
        }
        // entries that only exist to be extended can use what all of their children have
        for (String key : config.keySet()) {
            if (key.equals(UpgradeTreesConfig.DEFAULTS_KEY) || NAMES.containsKey(key)) {
                continue;
            }
            List<Names> children = config.keySet().stream()
                                         .filter(child -> key.equals(config.get(child, Document.class).getString("extends")))
                                         .map(NAMES::get)
                                         .filter(Objects::nonNull)
                                         .toList();
            assertFalse(children.isEmpty(), key + " is not an ability and no ability extends it");
            Names names = new Names(new TreeMap<>(children.getFirst().slots), newMasterNumbers());
            MASTERS.forEach(master -> names.masterNumbers.get(master).addAll(children.getFirst().masterNumbers.get(master)));
            for (Names child : children) {
                names.slots.entrySet().retainAll(child.slots.entrySet());
                MASTERS.forEach(master -> names.masterNumbers.get(master).retainAll(child.masterNumbers.get(master)));
            }
            NAMES.put(key, names);
        }
    }

    private static Names readNames(List<String> abilityTypes, List<String> branchTypes, Map<String, Set<String>> sharedNumbers) {
        Map<String, SlotType> slots = new TreeMap<>();
        List.of("cooldown", "cooldownReduction", "energyCost").forEach(slot -> slots.put(slot, SlotType.MODIFIER));
        Map.of("Splash", "splashRadius", "HitBox", "hitboxRadius", "Duration", "duration").forEach((type, slot) -> {
            if (abilityTypes.contains(type)) {
                slots.put(slot, SlotType.MODIFIER);
            }
        });
        Map<String, Set<String>> masterNumbers = newMasterNumbers();
        MASTERS.forEach(master -> masterNumbers.get(master).addAll(sharedNumbers.get(master)));
        abilityTypes.forEach(type -> addMasterNumbers(SOURCES.get(type), false, masterNumbers));
        for (String type : branchTypes) {
            // its default slots depend on the ability
            if (type.equals("AbstractUpgradeBranch")) {
                continue;
            }
            String source = SOURCES.get(type);
            addMasterNumbers(source, false, masterNumbers);
            SLOT.matcher(source).results().forEach(match -> slots.put(match.group(2), getSlotType(match.group(1), match.group(3))));
            if (source.contains(" projectileSpeedSlot(")) {
                slots.put("projectileSpeed", SlotType.MODIFIER);
            }
        }
        return new Names(slots, masterNumbers);
    }

    /**
     * @param method  the branch method registering the slot
     * @param factory the {@link UpgradeSlot} method creating it, if it's registered with "slot"
     */
    private static SlotType getSlotType(String method, String factory) {
        return switch (method.equals("slot") ? factory : method) {
            case "addSlot", "damageSlot", "healingSlot", "modifier" -> SlotType.MODIFIER;
            case "statSlot", "intStatSlot", "tickDurationSlot", "stat", "intStat", "all" -> SlotType.PLAIN;
            case "customPercent" -> SlotType.CUSTOM_PERCENT;
            default -> throw new IllegalArgumentException("Unknown slot type " + method + " " + factory);
        };
    }

    /**
     * @return the schema definition of each slot tiers can use
     */
    private static Map<String, String> treeSlots(Names names) {
        Map<String, String> result = new TreeMap<>();
        names.slots.forEach((slot, type) -> result.put(slot, type == SlotType.CUSTOM_PERCENT ? "percentTier" : "tier"));
        result.remove("cooldown");
        return result;
    }

    /**
     * @return the schema definition of each slot "stats" and "runOnce" can use
     */
    private static Map<String, String> statSlots(Names names) {
        Map<String, String> result = new TreeMap<>();
        names.slots.forEach((slot, type) -> {
            if (type != SlotType.CUSTOM_PERCENT) {
                result.put(slot, type == SlotType.PLAIN ? "plainStat" : "stat");
            }
        });
        result.remove("cooldownReduction");
        return result;
    }

    private static Map<String, Set<String>> newMasterNumbers() {
        return Map.of("master", new TreeSet<>(), "master2", new TreeSet<>());
    }

    private static void addMasterNumbers(String source, boolean onOtherAbility, Map<String, Set<String>> masterNumbers) {
        // "ability" is a branch's own ability and "this" the ability itself
        MASTER_NUMBER.matcher(source.replaceAll("\\b(ability|this)\\.", "")).results()
                     .filter(match -> (match.group(1) != null) == onOtherAbility)
                     .forEach(match -> MASTERS.stream()
                                              .filter(master -> match.group(2).equals("activeMaster") || match.group(2).equals(master))
                                              .forEach(master -> masterNumbers.get(master).add(match.group(3))));
    }

    /**
     * @return the class and everything it extends or implements, if it's in the directories read
     */
    private static List<String> getTypes(String className) {
        Set<String> types = new LinkedHashSet<>();
        Deque<String> remaining = new ArrayDeque<>(List.of(className));
        while (!remaining.isEmpty()) {
            String type = remaining.pop();
            Matcher header = CLASS_HEADER.matcher(SOURCES.getOrDefault(type, ""));
            if (!header.find() || !types.add(type)) {
                continue;
            }
            String parents = header.group(2);
            for (String previous = ""; !previous.equals(parents); ) {
                previous = parents;
                parents = parents.replaceAll("<[^<>]*>", "");
            }
            remaining.addAll(Arrays.asList(parents.trim().split("\\W+")));
        }
        return List.copyOf(types);
    }

    @Test
    void everyAbilityWithABranchIsInConfig() {
        assertEquals(List.of(), NAMES.keySet().stream().filter(key -> !config.containsKey(key)).toList());
    }

    @Test
    void repoConfigOnlyUsesKnownNames() {
        List<String> unknown = new ArrayList<>();
        NAMES.forEach((key, names) -> {
            Document entry = config.get(key, new Document());
            for (String tree : List.of("treeA", "treeB")) {
                addUnknown(key + "." + tree, entry.get(tree, new Document()), treeSlots(names), unknown);
            }
            addUnknown(key + ".runOnce", entry.get("runOnce", new Document()), statSlots(names), unknown);
            for (String masterKey : MASTERS) {
                Document master = new Document(entry.get(masterKey, new Document()));
                addUnknown(key + "." + masterKey + ".stats", master.get("stats", new Document()), statSlots(names), unknown);
                master.keySet().removeAll(List.of("name", "description", "stats"));
                addUnknown(key + "." + masterKey, master, names.masterNumbers.get(masterKey), unknown);
            }
        });
        assertEquals(List.of(), unknown);
    }

    private static void addUnknown(String location, Document document, Map<String, String> known, List<String> unknown) {
        addUnknown(location, document, known.keySet(), unknown);
        document.forEach((name, value) -> {
            String unsupported = switch (known.getOrDefault(name, "")) {
                case "plainStat" -> "addPercent";
                case "percentTier" -> "add";
                default -> null;
            };
            if (unsupported != null && value instanceof Document operations && operations.containsKey(unsupported)) {
                unknown.add(location + "." + name + "." + unsupported);
            }
        });
    }

    private static void addUnknown(String location, Document document, Set<String> known, List<String> unknown) {
        document.keySet().stream().filter(name -> !known.contains(name)).forEach(name -> unknown.add(location + "." + name));
    }

    @Test
    void schemaIsUpToDate() throws IOException {
        String schema = buildSchema();
        if (Files.exists(SCHEMA) && Files.readString(SCHEMA).replace("\r\n", "\n").equals(schema)) {
            return;
        }
        Files.createDirectories(SCHEMA.getParent());
        Files.writeString(SCHEMA, schema);
        fail(SCHEMA + " was out of date and has been regenerated. Commit it and run the tests again.");
    }

    private static String buildSchema() {
        String entries = NAMES.entrySet().stream()
                              .map(entry -> "            \"" + entry.getKey() + "\": " + buildEntry(entry.getKey(), entry.getValue()).toJson())
                              .collect(Collectors.joining(",\n"));
        String slotDefinitions = NAMES.entrySet().stream()
                                      .map(entry -> "    \"" + entry.getKey() + "Tree\": " + object(treeSlots(entry.getValue())).toJson() + ",\n"
                                              + "    \"" + entry.getKey() + "Stats\": " + object(statSlots(entry.getValue())).toJson())
                                      .collect(Collectors.joining(",\n"));
        String keys = NAMES.keySet().stream().map(key -> "\"" + key + "\"").collect(Collectors.joining(", "));
        return """
                {
                  "$schema": "http://json-schema.org/draft-04/schema#",
                  "description": "Generated by UpgradeTreesSchemaTest, don't edit by hand.",
                  "type": "object",
                  "required": ["type", "data"],
                  "properties": {
                    "data": {
                      "type": "object",
                      "additionalProperties": false,
                      "properties": {
                        "pve": {
                          "type": "object",
                          "additionalProperties": false,
                          "properties": {
                            "defaults": {
                              "description": "Used by every ability.",
                              "type": "object",
                              "additionalProperties": false,
                              "properties": {
                                "tierCost": { "$ref": "#/definitions/tierCost" },
                                "masterCost": { "$ref": "#/definitions/masterCost" },
                                "maxUpgrades": { "$ref": "#/definitions/maxUpgrades" },
                                "upgradesRequiredForMaster": { "$ref": "#/definitions/upgradesRequiredForMaster" }
                              }
                            },
                %s
                          }
                        }
                      }
                    }
                  },
                  "definitions": {
                    "extends": { "description": "Copies every field this entry doesn't set from another entry.", "enum": [%s] },
                    "tierCost": { "description": "Insignia cost per tier: 5000 costs 5000, 10000, 15000, 20000.", "type": "integer" },
                    "masterCost": { "description": "Insignia cost of a master upgrade.", "type": "integer" },
                    "maxUpgrades": { "description": "Tiers a player can buy across both trees.", "type": "integer" },
                    "upgradesRequiredForMaster": { "description": "Tiers a player needs before buying a master upgrade.", "type": "integer" },
                    "numbers": { "type": "array", "items": { "type": "number" } },
                    "totals": { "description": "Total at each tier, such as [25, 50, 100, 150].", "type": "array", "maxItems": 4, "items": { "type": "number" } },
                    "tierTotal": { "description": "Total at this tier. Tiers left out don't change this slot.", "type": "number" },
                    "name": { "description": "Master upgrade name.", "type": "string" },
                    "description": { "description": "{{ }} placeholders are filled in order from getMasterDescriptionVariables() or getMaster2DescriptionVariables() in the ability class.", "type": "string" },
                    "masterNumber": {
                      "description": "Read by the ability's code.",
                      "anyOf": [
                        { "type": "number" },
                        {
                          "type": "object",
                          "required": ["min", "max"],
                          "additionalProperties": false,
                          "properties": { "min": { "type": "number" }, "max": { "type": "number" } }
                        }
                      ]
                    },
                    "tierAmount": {
                      "description": "A number is the amount per tier: 5 gives 5, 10, 15, 20. A list is the total at each tier. {\\"tier4\\": 20} only changes tier 4.",
                      "anyOf": [
                        { "type": "number" },
                        { "$ref": "#/definitions/totals" },
                        {
                          "type": "object",
                          "minProperties": 1,
                          "additionalProperties": false,
                          "properties": {
                            "tier1": { "$ref": "#/definitions/tierTotal" },
                            "tier2": { "$ref": "#/definitions/tierTotal" },
                            "tier3": { "$ref": "#/definitions/tierTotal" },
                            "tier4": { "$ref": "#/definitions/tierTotal" }
                          }
                        }
                      ]
                    },
                    "unscaled": { "description": "The part upgrade effectiveness bonuses don't scale: true for all of it, or an amount.", "type": ["boolean", "number"] },
                    "line": { "description": "Replaces the tier's text, {v} is the total with its sign, such as +5 or +5%%. null hides it.", "type": ["string", "null"] },
                    "tier": {
                      "description": "add is flat: -5 energyCost is 5 less energy cost, durations are in seconds, and 5 procChance turns 20%% into 25%%. addPercent sums with every other percent: 5 boulderDamage is 5%% more damage, 5 cooldownReduction is 5%% less cooldown.",
                      "type": "object",
                      "additionalProperties": false,
                      "oneOf": [{ "required": ["add"] }, { "required": ["addPercent"] }],
                      "properties": {
                        "add": { "$ref": "#/definitions/tierAmount" },
                        "addPercent": { "$ref": "#/definitions/tierAmount" },
                        "unscaled": { "$ref": "#/definitions/unscaled" },
                        "line": { "$ref": "#/definitions/line" }
                      }
                    },
                    "percentTier": {
                      "description": "Only supports addPercent.",
                      "type": "object",
                      "additionalProperties": false,
                      "required": ["addPercent"],
                      "properties": {
                        "addPercent": { "$ref": "#/definitions/tierAmount" },
                        "unscaled": { "$ref": "#/definitions/unscaled" },
                        "line": { "$ref": "#/definitions/line" }
                      }
                    },
                    "add": { "description": "Adds a flat amount, negative lowers: -5 is 5 less energy cost or 5 seconds less cooldown. Shown as +5.", "type": "number" },
                    "multiply": { "description": "Multiplies everything, including tiers: 2 doubles it, 0.8 is 20%% less. In runOnce it multiplies the base value. Shown as 2x.", "type": "number" },
                    "set": { "description": "Replaces the value.", "type": "number" },
                    "stat": {
                      "description": "One operation, such as {\\"add\\": 5}.",
                      "type": "object",
                      "minProperties": 1,
                      "maxProperties": 1,
                      "additionalProperties": false,
                      "properties": {
                        "add": { "$ref": "#/definitions/add" },
                        "addPercent": { "description": "Sums with the tiers' and every other percent: 30 with a 20%% tier is 1.5x. Shown as +30%%.", "type": "number" },
                        "multiply": { "$ref": "#/definitions/multiply" },
                        "set": { "$ref": "#/definitions/set" }
                      }
                    },
                    "plainStat": {
                      "description": "One operation, such as {\\"add\\": 5}. This value doesn't support addPercent.",
                      "type": "object",
                      "minProperties": 1,
                      "maxProperties": 1,
                      "additionalProperties": false,
                      "properties": {
                        "add": { "$ref": "#/definitions/add" },
                        "multiply": { "$ref": "#/definitions/multiply" },
                        "set": { "$ref": "#/definitions/set" }
                      }
                    },
                %s
                  }
                }
                """.formatted(entries, keys, slotDefinitions);
    }

    private static Document buildEntry(String key, Names names) {
        Document properties = new Document();
        properties.append("extends", ref("extends"));
        for (String field : List.of("pveDamageMultipliers", "pveShieldValues")) {
            properties.append(field, ref("numbers"));
        }
        Document tree = ref(key + "Tree");
        Document stats = ref(key + "Stats");
        properties.append("treeA", tree).append("treeB", tree).append("runOnce", stats);
        for (String masterKey : MASTERS) {
            Document master = object(names.masterNumbers.get(masterKey), "masterNumber");
            master.get("properties", Document.class)
                  .append("name", ref("name"))
                  .append("description", ref("description"))
                  .append("stats", stats);
            properties.append(masterKey, master.append("required", List.of("name", "description")));
        }
        return objectOf(properties);
    }

    private static Document object(Collection<String> names, String definition) {
        Document properties = new Document();
        names.forEach(name -> properties.append(name, ref(definition)));
        return objectOf(properties);
    }

    /**
     * @param definitions property name -> definition
     */
    private static Document object(Map<String, String> definitions) {
        Document properties = new Document();
        definitions.forEach((name, definition) -> properties.append(name, ref(definition)));
        return objectOf(properties);
    }

    private static Document objectOf(Document properties) {
        return new Document("type", "object").append("additionalProperties", false).append("properties", properties);
    }

    private static Document ref(String definition) {
        return new Document("$ref", "#/definitions/" + definition);
    }

}
