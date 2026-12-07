package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.abilities.AstralPlague;
import com.ebicep.warlords.abilities.internal.Ability;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.util.chat.DescriptionBuilder;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bson.Document;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MasterUpgradeValuesTest {

    @BeforeAll
    static void loadRepoConfigs() throws IOException {
        for (ConfigManager.Config config : List.of(ConfigManager.ABILITIES_CONFIG, ConfigManager.UPGRADE_TREES_CONFIG)) {
            config.load(Document.parse(Files.readString(Path.of("config", config.getName() + ".json"))).get("data", Document.class));
        }
    }

    private static <T extends AbstractAbility> T init(T ability) {
        ability.init(ability.getBuilder());
        return ability;
    }

    /**
     * Found by file because {@link Ability} needs server classes tests don't have. The few abilities that need them are skipped.
     */
    static List<AbstractAbility> abilitiesWithUpgradeTrees() throws IOException, ReflectiveOperationException {
        List<Path> files;
        try (Stream<Path> paths = Files.list(Path.of("src/main/java/com/ebicep/warlords/abilities"))) {
            files = paths.filter(Files::isRegularFile).sorted().toList();
        }
        List<AbstractAbility> abilities = new ArrayList<>();
        for (Path file : files) {
            String className = file.getFileName().toString().replace(".java", "");
            try {
                Class<?> clazz = Class.forName("com.ebicep.warlords.abilities." + className);
                if (AbstractAbility.class.isAssignableFrom(clazz) && clazz.getDeclaredConstructor().newInstance() instanceof AbstractAbility ability
                        && ConfigManager.UPGRADE_TREES_CONFIG.getEntry(ability.getBuilder().getFieldName()) != null) {
                    abilities.add(init(ability));
                }
            } catch (LinkageError e) {
                System.out.println("Skipped " + className + ": " + e);
            }
        }
        return abilities;
    }

    @Test
    void masterDescriptionsMatchTheirVariables() throws IOException, ReflectiveOperationException {
        List<AbstractAbility> abilities = abilitiesWithUpgradeTrees();
        assertTrue(abilities.size() > 70, "Only loaded " + abilities.size() + " abilities");
        for (AbstractAbility ability : abilities) {
            String key = ability.getUpgradeTreeKey();
            Document entry = ConfigManager.UPGRADE_TREES_CONFIG.getEntry(key);
            assertPlaceholders(key + ".master", entry.get("master", Document.class), ability.getMasterDescriptionVariables());
            assertPlaceholders(key + ".master2", entry.get("master2", Document.class), ability.getMaster2DescriptionVariables());
        }
    }

    private static void assertPlaceholders(String location, Document master, List<Object> variables) {
        int placeholders = master == null ? 0 : DescriptionBuilder.countVariablePlaceholders(master.getString("description"));
        assertEquals(placeholders, variables.size(), location);
    }

    @Test
    void descriptionShowsTheLiveValueOfOneAbilityOnly() {
        AstralPlague boosted = init(new AstralPlague());
        AstralPlague other = init(new AstralPlague());
        boosted.getMasterCritMultiplier().addModifier(FloatModifiable.ModifierType.ADDITIVE, "Test", 10, 2);

        assertTrue(render(boosted).endsWith("by 55%."));
        assertTrue(render(other).endsWith("by 45%."));

        for (int i = 0; i < 3; i++) {
            boosted.runEveryTick(null);
        }
        assertTrue(render(boosted).endsWith("by 45%."));
    }

    private static String render(AstralPlague ability) {
        String template = ConfigManager.UPGRADE_TREES_CONFIG.getEntry("astralPlague").get("master", Document.class).getString("description");
        return PlainTextComponentSerializer.plainText().serialize(DescriptionBuilder.fromTemplate(template, ability.getMasterDescriptionVariables()));
    }

}
