package com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.glacialdefiance;

import com.ebicep.holograms.Hologram;
import com.ebicep.warlords.commands.debugcommands.misc.GamesCommand;
import com.ebicep.warlords.database.repositories.events.pojos.GameEvents;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGameBase;
import com.ebicep.warlords.database.repositories.games.pojos.DatabaseGamePlayerBase;
import com.ebicep.warlords.database.repositories.games.pojos.pve.WavesCleared;
import com.ebicep.warlords.database.repositories.games.pojos.pve.events.christmasadvent.DatabaseGamePvEEventChristmasAdvent;
import com.ebicep.warlords.events.game.WarlordsGameTriggerWinEvent;
import com.ebicep.warlords.game.Game;
import com.ebicep.warlords.game.option.Option;
import com.ebicep.warlords.game.option.pve.wavedefense.WaveDefenseOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.EventPointsOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.modes.GlacialDefianceOption;
import com.ebicep.warlords.util.bukkit.ComponentBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.ChatColor;
import org.springframework.data.mongodb.core.mapping.Field;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

public class DatabaseGamePvEEventGlacialDefiance extends DatabaseGamePvEEventChristmasAdvent<DatabaseGamePlayerPvEEventGlacialDefiance> implements WavesCleared {


    @Field("waves_cleared")
    private int wavesCleared;
    private List<DatabaseGamePlayerPvEEventGlacialDefiance> players = new ArrayList<>();

    public DatabaseGamePvEEventGlacialDefiance() {
    }

    public DatabaseGamePvEEventGlacialDefiance(@Nonnull Game game, @Nullable WarlordsGameTriggerWinEvent gameWinEvent, boolean counted) {
        super(game, gameWinEvent, counted);
        AtomicReference<WaveDefenseOption> waveDefenseOption = new AtomicReference<>();
        AtomicReference<EventPointsOption> eventPointsOption = new AtomicReference<>();
        AtomicReference<GlacialDefianceOption> glacialDefianceOption = new AtomicReference<>();
        for (Option option : game.getOptions()) {
            if (option instanceof WaveDefenseOption) {
                waveDefenseOption.set((WaveDefenseOption) option);
            } else if (option instanceof EventPointsOption) {
                eventPointsOption.set((EventPointsOption) option);
            } else if (option instanceof GlacialDefianceOption) {
                glacialDefianceOption.set((GlacialDefianceOption) option);
            }
        }
        if (waveDefenseOption.get() == null || eventPointsOption.get() == null || glacialDefianceOption.get() == null) {
            throw new IllegalStateException("Missing option");
        }
        game.warlordsPlayers()
            .forEach(warlordsPlayer -> players.add(new DatabaseGamePlayerPvEEventGlacialDefiance(warlordsPlayer,
                    gameWinEvent, waveDefenseOption.get(),
                    eventPointsOption.get(),
                    counted
            )));
        this.totalMobsKilled = players.stream().mapToInt(DatabaseGamePlayerBase::getTotalKills).sum();
        this.wavesCleared = waveDefenseOption.get().getWavesCleared();
    }

    @Override
    public GameEvents getEvent() {
        return GameEvents.CHRISTMAS_ADVENT;
    }

    @Override
    public int getPointLimit() {
        return 50_000;
    }

    @Override
    public void updatePlayerStatsFromGame(DatabaseGameBase<DatabaseGamePlayerPvEEventGlacialDefiance> databaseGame, int multiplier) {
        players.forEach(databaseGamePlayerPvEEventGlacialDefiance -> {
            DatabaseGameBase.updatePlayerStatsFromTeam(databaseGame,
                    databaseGamePlayerPvEEventGlacialDefiance,
                    multiplier
            );
            GamesCommand.PLAYER_NAMES.add(databaseGamePlayerPvEEventGlacialDefiance.getName());
        });
    }

    @Override
    public void appendLastGameStats(ComponentBuilder componentBuilder) {
        super.appendLastGameStats(componentBuilder);
        componentBuilder.newLine(ChatColor.YELLOW + "Waves Cleared: " + wavesCleared);
    }

    @Override
    public void addCustomHolograms(List<Hologram> holograms) {
        super.addCustomHolograms(holograms);

    }

    @Override
    public String getGameLabel() {
        return super.getGameLabel() + " - " + ChatColor.YELLOW + wavesCleared;
    }

    @Override
    public List<Component> getExtraLore() {
        List<Component> extraLore = super.getExtraLore();
        extraLore.add(Component.text("Waves Cleared: ", NamedTextColor.GRAY).append(Component.text(wavesCleared)));
        return extraLore;
    }

    @Override
    public List<DatabaseGamePlayerPvEEventGlacialDefiance> getPlayers() {
        return new ArrayList<>(players);
    }

    @Override
    public Set<DatabaseGamePlayerPvEEventGlacialDefiance> getBasePlayers() {
        return new HashSet<>(players);
    }

    @Override
    public int getWavesCleared() {
        return wavesCleared;
    }
}
