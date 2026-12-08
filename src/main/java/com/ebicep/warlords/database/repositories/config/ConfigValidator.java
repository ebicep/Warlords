package com.ebicep.warlords.database.repositories.config;

import org.bson.Document;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Finds values that would break games, so a config with any of them is never loaded.
 * Missing values are fine because they come from {@link BundledConfigs}.
 */
final class ConfigValidator {

    /**
     * Intervals the code divides by, such as "pulseIntervalTicks", "healPeriod" and "ticksBetweenDot"
     */
    private static final Pattern INTERVAL = Pattern.compile("\\w*(Interval|Period)(Ticks|Seconds)?|ticksBetween\\w*");
    /**
     * Other numbers the code divides by
     */
    private static final Set<String> DIVISORS = Set.of(
            "ascendDurationTicks",
            "decayPerSecond",
            "healingTotemSpeedMultiplier",
            "hitsPerReduction",
            "maxDamageBlocks",
            "maxEnergyRequirement",
            "maxHealthRequirement",
            "missingHealthPercent",
            "movementSpeedPercent",
            "tickSpeedMultiplier"
    );
    /**
     * Upgrade tiers can be a number, a list or an object, so their types can differ from the bundled ones
     */
    private static final Set<String> MIXED_TYPES = Set.of("treeA", "treeB");

    private ConfigValidator() {
    }

    /**
     * @param bundled the config to compare types with, or null to not check them
     * @return what is wrong with the config, empty if it can be loaded
     */
    static List<String> getProblems(Document data, @Nullable Document bundled) {
        List<String> problems = new ArrayList<>();
        if (data.isEmpty()) {
            problems.add("\"data\" is empty");
        }
        addProblems("", data, bundled, problems);
        return problems;
    }

    private static void addProblems(String path, Document document, @Nullable Document bundled, List<String> problems) {
        document.forEach((key, value) -> {
            String valuePath = path + key;
            Object bundledValue = bundled == null ? null : bundled.get(key);
            if (bundledValue != null && !getType(bundledValue).equals(getType(value))) {
                problems.add(valuePath + ": expected " + getType(bundledValue) + " but got " + getType(value));
                return;
            }
            addNumberProblems(valuePath, key, value, problems);
            if (value instanceof Document child) {
                addProblems(valuePath + ".", child, !MIXED_TYPES.contains(key) && bundledValue instanceof Document bundledChild ? bundledChild : null, problems);
            }
        });
    }

    private static void addNumberProblems(String path, String key, @Nullable Object value, List<String> problems) {
        if (value instanceof List<?> items) {
            items.forEach(item -> addNumberProblems(path, "", item, problems));
        } else if (value instanceof Number number) {
            // configs are read as floats
            if (!Float.isFinite(number.floatValue())) {
                problems.add(path + ": " + number + " is not a usable number");
            } else if (INTERVAL.matcher(key).matches() || DIVISORS.contains(key)) {
                // most are read as ints, where less than 1 becomes 0
                boolean multiplier = key.endsWith("Multiplier");
                if (multiplier ? number.floatValue() <= 0 : number.floatValue() < 1) {
                    problems.add(path + ": " + number + " has to be " + (multiplier ? "above 0" : "at least 1"));
                }
            }
        }
    }

    private static String getType(@Nullable Object value) {
        return switch (value) {
            case null -> "null";
            case Number ignored -> "a number";
            case String ignored -> "text";
            case Boolean ignored -> "true or false";
            case List<?> ignored -> "a list";
            case Document ignored -> "an object";
            default -> value.getClass().getSimpleName();
        };
    }

}
