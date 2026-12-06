package com.ebicep.warlords.commands.debugcommands.misc;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandIssuer;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.Subcommand;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.abilities.internal.Ability;
import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.player.general.specboosts.SpecBoostManager;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryWeapon;
import com.ebicep.warlords.util.chat.ChatChannels;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.chat.DescriptionBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@CommandAlias("abilitydescriptions")
@CommandPermission("warlords.game.test")
public class AbilityDescriptionsCommand extends BaseCommand {

    @Subcommand("validate")
    @Description("Checks that every description template has as many variables as placeholders")
    public void validate(CommandIssuer issuer) {
        List<String> problems = new ArrayList<>();
        for (Ability<?> abilityType : Ability.VALUES) {
            for (Mode mode : Mode.values()) {
                AbstractAbility ability = createAbility(abilityType, mode);
                String template = ability.getDescriptionTemplate();
                if (template == null) {
                    continue;
                }
                int placeholders = DescriptionBuilder.countVariablePlaceholders(template);
                int variables = ability.getDescriptionVariables().size();
                if (placeholders != variables) {
                    problems.add(ability.getClass().getSimpleName() + " [" + mode + "]: " + placeholders + " placeholders, " + variables + " variables");
                }
            }
        }
        SpecBoostManager.getSpecBoosts().values().stream().flatMap(List::stream).forEach(specBoost -> {
            String template = ConfigManager.SPEC_BOOST_CONFIG.getValue(
                    specBoost.getConfigNamespaces(),
                    specBoost.getPrefix() + specBoost.getConfigFieldName() + ".description",
                    String.class
            );
            int placeholders = DescriptionBuilder.countVariablePlaceholders(template);
            int variables = specBoost.getVariables().size();
            if (placeholders != variables) {
                problems.add("Spec boost " + specBoost.getConfigFieldName() + ": " + placeholders + " placeholders, " + variables + " variables");
            }
        });
        for (LegendaryTitles title : LegendaryTitles.VALUES) {
            AbstractLegendaryWeapon weapon = title.titleWeapon.apply(new LegendaryWeapon());
            String template = weapon.getPassiveEffectTemplate();
            if (template == null) {
                continue;
            }
            int placeholders = DescriptionBuilder.countVariablePlaceholders(template);
            int variables = weapon.getPassiveEffectVariables(0).size();
            if (placeholders != variables) {
                problems.add("Weapon title " + title.name() + ": " + placeholders + " placeholders, " + variables + " variables");
            }
        }
        try {
            Path path = Warlords.getInstance().getDataFolder().toPath().resolve("ability_descriptions_validate.txt");
            Files.write(path, problems);
            for (String problem : problems) {
                ChatChannels.sendDebugMessage(issuer, Component.text(problem, NamedTextColor.YELLOW));
            }
            ChatChannels.sendDebugMessage(issuer,
                    Component.text(problems.size() + " problems - written to " + path, problems.isEmpty() ? NamedTextColor.GREEN : NamedTextColor.RED)
            );
        } catch (IOException e) {
            ChatUtils.MessageType.WARLORDS.sendErrorMessage(e);
        }
    }

    private static AbstractAbility createAbility(Ability<?> abilityType, Mode mode) {
        AbstractAbility ability = abilityType.create.get();
        ability.init(ability.getBuilder());
        ability.setInPve(mode.inPve);
        ability.setPveMasterUpgrade(mode.masterUpgrade);
        return ability;
    }

    private enum Mode {
        PVP(false, false),
        PVE(true, false),
        PVE_MASTER(true, true);

        final boolean inPve;
        final boolean masterUpgrade;

        Mode(boolean inPve, boolean masterUpgrade) {
            this.inPve = inPve;
            this.masterUpgrade = masterUpgrade;
        }
    }

}
