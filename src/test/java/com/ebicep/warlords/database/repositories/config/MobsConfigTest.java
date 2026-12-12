package com.ebicep.warlords.database.repositories.config;

import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Mobs are read from the Java source because the enum needs server classes tests don't have.
 */
class MobsConfigTest {

    private static final Pattern MOB = Pattern.compile("^ {4}([A-Z0-9_]+)\\(\\s*EntityType\\.", Pattern.MULTILINE);
    private static final Set<String> FIELDS = Set.of("name", "maxHealth", "walkSpeed", "damageResistance", "minMeleeDamage", "maxMeleeDamage");
    private static final Set<String> OPTIONAL_FIELDS = Set.of("meleeCritChance", "meleeCritMultiplier", "description", "hidden");

    @Test
    void configHasEveryMob() throws IOException {
        String source = Files.readString(Path.of("src/main/java/com/ebicep/warlords/pve/mobs/Mob.java"));
        Set<String> mobs = MOB.matcher(source)
                              .results()
                              .map(match -> match.group(1))
                              .collect(Collectors.toCollection(TreeSet::new));
        Document config = BundledConfigs.get("MOBS").get("pve", Document.class);

        assertEquals(mobs, new TreeSet<>(config.keySet()));
        config.forEach((name, mob) -> {
            Set<String> fields = new TreeSet<>(((Document) mob).keySet());
            fields.removeAll(OPTIONAL_FIELDS);
            assertEquals(FIELDS, fields, name);
        });
    }

}
