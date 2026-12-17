package com.ebicep.warlords.game.maps;

import com.ebicep.warlords.game.GameAddon;
import com.ebicep.warlords.game.GameMap;
import com.ebicep.warlords.game.GameMode;
import com.ebicep.warlords.game.Team;
import com.ebicep.warlords.game.option.*;
import com.ebicep.warlords.game.option.cuboid.AbstractCuboidOption;
import com.ebicep.warlords.game.option.cuboid.BoundingBoxOption;
import com.ebicep.warlords.game.option.marker.LobbyLocationMarker;
import com.ebicep.warlords.game.option.marker.TeamMarker;
import com.ebicep.warlords.game.option.pve.CurrencyOnEventOption;
import com.ebicep.warlords.game.option.pve.NewItemOption;
import com.ebicep.warlords.game.option.pve.rewards.CoinGainOption;
import com.ebicep.warlords.game.option.pve.wavedefense.WaveDefenseOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.EventPointsOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.SafeZoneOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.fieldeffects.FieldEffectOption;
import com.ebicep.warlords.game.option.pve.wavedefense.events.modes.GlacialDefianceOption;
import com.ebicep.warlords.game.option.pve.wavedefense.waves.RandomSpawnWave;
import com.ebicep.warlords.game.option.pve.wavedefense.waves.StaticWaveList;
import com.ebicep.warlords.game.option.respawn.RespawnWaveOption;
import com.ebicep.warlords.game.option.win.WinAfterTimeoutOption;
import com.ebicep.warlords.player.ingame.WarlordsNPC;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.DifficultyIndex;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.flags.BossLike;
import com.ebicep.warlords.util.bukkit.LocationFactory;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import static com.ebicep.warlords.util.warlords.GameRunnable.SECOND;

public class ChristmasAdvent extends GameMap {

    public ChristmasAdvent() {
        super(
                "Glacial Defiance",
                12,
                1,
                120 * SECOND,
                "ChristmasAdvent",
                3,
                GameMode.EVENT_WAVE_DEFENSE
        );
    }

    @Override
    public List<Option> initMap(GameMode category, LocationFactory loc, EnumSet<GameAddon> addons) {
        List<Option> options = category.initMap(this, loc, addons);

        options.add(TextOption.Type.CHAT_CENTERED.create(
                Component.text("Glacial Defiance", NamedTextColor.WHITE, TextDecoration.BOLD),
                Component.empty(),
                Component.text("Kill as many snowmen as possible before time runs out!", NamedTextColor.YELLOW, TextDecoration.BOLD),
                Component.empty()
        ));
        options.add(TextOption.Type.TITLE.create(
                10,
                Component.text("GO!", NamedTextColor.GREEN)
        ));

        options.add(TeamMarker.create(Team.BLUE, Team.RED).asOption());
        options.add(LobbyLocationMarker.create(loc.addXYZ(0.5, 41, 0.5), Team.BLUE).asOption());
        options.add(LobbyLocationMarker.create(loc.addXYZ(-2.5, 47.5, -31.5), Team.RED).asOption());

        options.add(SpawnpointOption.forTeam(loc.addXYZ(-2.5, 47.5, -31.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(-18.5, 45, -26.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(24, 47.5, -47.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(59.5, 47.5, -22.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(40.5, 47.5, 10.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(14.5, 47.5, 6.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(-15.5, 47.5, 17.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(16.5, 47.5, 41.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(39.5, 47.5, 44.5), Team.RED));
        options.add(SpawnpointOption.forTeam(loc.addXYZ(-47.5, 47.5, -32.5), Team.RED));

        //options.add(new RespawnOption(20));
        options.add(new RespawnWaveOption(2, 1, 20));
        options.add(new GraveOption());

        options.add(new BasicScoreboardOption());
        options.add(new BoundingBoxOption(loc.getWorld(), AbstractCuboidOption.MAX_WORLD_SIZE_MINI));

        options.add(new WaveDefenseOption(Team.RED, new StaticWaveList()
                .add(1, new RandomSpawnWave(8, 5 * SECOND, null)
                        .add(.9, Mob.SNOWMAN)
                        .add(.05, Mob.FRENZIED_SNOWMAN)
                        .add(.05, Mob.VOLATILE_SNOWMAN)
                )
                .add(2, new RandomSpawnWave(8, SECOND, null)
                        .add(.9, Mob.SNOWMAN)
                        .add(.05, Mob.FRENZIED_SNOWMAN)
                        .add(.05, Mob.VOLATILE_SNOWMAN)
                )
                .add(5, new RandomSpawnWave(1, SECOND, Component.text("Boss"))
                        .add(Mob.ABOMINABLE_SNOWMAN)
                )
                .add(6, new RandomSpawnWave(12, SECOND, null)
                        .add(.9, Mob.SNOWMAN)
                        .add(.05, Mob.FRENZIED_SNOWMAN)
                        .add(.05, Mob.VOLATILE_SNOWMAN)
                )
                .add(10, new RandomSpawnWave(1, SECOND, Component.text("Boss"))
                        .add(Mob.ABOMINABLE_SNOWMAN)
                )
                .add(11, new RandomSpawnWave(14, SECOND, null)
                        .add(.9, Mob.SNOWMAN)
                        .add(.05, Mob.FRENZIED_SNOWMAN)
                        .add(.05, Mob.VOLATILE_SNOWMAN)
                )
                .add(15, new RandomSpawnWave(2, SECOND, Component.text("Boss"))
                        .add(Mob.ABOMINABLE_SNOWMAN)
                )
                .add(16, new RandomSpawnWave(16, SECOND, null)
                        .add(.9, Mob.SNOWMAN)
                        .add(.05, Mob.FRENZIED_SNOWMAN)
                        .add(.05, Mob.VOLATILE_SNOWMAN)
                )
                .add(20, new RandomSpawnWave(2, SECOND, Component.text("Boss"))
                        .add(Mob.ABOMINABLE_SNOWMAN)
                )
                .add(21, new RandomSpawnWave(18, SECOND, null)
                        .add(.9, Mob.SNOWMAN)
                        .add(.05, Mob.FRENZIED_SNOWMAN)
                        .add(.05, Mob.VOLATILE_SNOWMAN)
                )
                .add(25, new RandomSpawnWave(3, SECOND, Component.text("Boss"))
                        .add(Mob.ABOMINABLE_SNOWMAN)
                )
                .loop(6, 21, 5)
                .loop(6, 25, 5)
                ,
                DifficultyIndex.EVENT
        ) {

            @Override
            public List<Component> getWaveScoreboard(WarlordsPlayer player) {
                return Collections.singletonList(Component.text("Event: ").append(Component.text("Glacial Defiance", NamedTextColor.GREEN)));

            }

            @Override
            public float getSpawnCountMultiplier(int playerCount) {
                return 1 + .3f * (playerCount - 1);
            }

            @Override
            protected void modifyStats(WarlordsNPC warlordsNPC) {
                super.modifyStats(warlordsNPC);
                if (!(warlordsNPC.getMob() instanceof BossLike)) {
                    float healthMultiplier = 1 + .2f * (playerCount() - 1);
                    warlordsNPC.setMaxHealthAndHeal(warlordsNPC.getMaxBaseHealth() * healthMultiplier);
                }
            }
        });
        options.add(new NewItemOption());
        WinAfterTimeoutOption timeoutOption = new WinAfterTimeoutOption(300, 50, "spec");
        timeoutOption.setWinner(Team.BLUE);
        options.add(timeoutOption);
        options.add(new GlacialDefianceOption());
        options.add(new EventPointsOption()
                .reduceScoreOnAllDeath(30, Team.BLUE)
                .onPerWaveClear(1, 1500)
                .onPerWaveClear(5, 5000)
                .onPerMobKill(Mob.SNOWMAN, 25)
                .onPerMobKill(Mob.FRENZIED_SNOWMAN, 50)
                .onPerMobKill(Mob.VOLATILE_SNOWMAN, 50)
                .onPerMobKill(Mob.ABOMINABLE_SNOWMAN, 5000)
                .cap(200_000)
        );
        options.add(new CurrencyOnEventOption()
                .startWith(20000)
                .onKill(500)
                .setPerWaveClear(1, 5000)
        );
        options.add(new CoinGainOption()
                .guildCoinInsigniaConvertBonus(1000)
                .guildCoinPerXSec(1, 10)
                .playerCoinPerKill(2)
        );
        options.add(new ExperienceGainOption()
                .playerExpPer(80)
                .guildExpPer(10)
        );

        options.add(new FieldEffectOption(options, FieldEffectOption.FieldEffect.BLACK_ICE));

        return options;
    }
}
