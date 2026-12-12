package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.AbstractAbility;
import com.ebicep.warlords.abilities.internal.AbstractAbilityBuilder;
import com.ebicep.warlords.database.repositories.config.ConfigManager;
import com.ebicep.warlords.events.player.ingame.WarlordsDeathEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.player.AbstractRequiemGuardian;
import com.ebicep.warlords.pve.newitems.setbonus.sets.Summoner;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.GameRunnable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.util.Ticks;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.springframework.data.annotation.Transient;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class LegendaryRequiem extends AbstractLegendaryWeapon {

    @Transient
    private int summonDurationSeconds;
    @Transient
    private GuardianType selected = GuardianType.IMPAIR;
    @Transient
    private LegendaryRequiemAbility ability;

    public LegendaryRequiem() {
    }

    public LegendaryRequiem(UUID uuid) {
        super(uuid);
    }

    public LegendaryRequiem(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        selected = GuardianType.IMPAIR;

        new GameRunnable(player.getGame()) {

            boolean wasSneaking = false;

            @Override
            public void run() {
                boolean sneaking = player.isSneaking();
                if (sneaking && !wasSneaking && !player.isDead()) {
                    selected = selected.next();
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 1.5f);
                    if (player.getEntity() instanceof Player p) {
                        p.showTitle(Title.title(
                                Component.text(selected.name, selected.color),
                                Component.empty(),
                                Title.Times.times(Ticks.duration(0), Ticks.duration(30), Ticks.duration(10))
                        ));
                    }
                }
                wasSneaking = sneaking;
            }
        }.runTaskTimer(20, 0);
    }

    @Override
    public void cleanup() {
        super.cleanup();
        ability = null;
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        summonDurationSeconds = getValue("summonDurationSeconds", int.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                (float) summonDurationSeconds,
                ConfigManager.ABILITIES_CONFIG.getValue(List.of("weapon"), "requiem.cooldown", float.class)
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.REQUIEM;
    }

    @Override
    public LegendaryRequiemAbility getAbility() {
        return ability;
    }

    @Override
    public void resetAbility() {
        ability = new LegendaryRequiemAbility();
    }

    public enum GuardianType {
        IMPAIR("Impair Guardian", Mob.REQUIEM_IMPAIR_GUARDIAN, NamedTextColor.RED),
        ALLEVIATION("Alleviation Guardian", Mob.REQUIEM_ALLEVIATION_GUARDIAN, NamedTextColor.GREEN),
        FORTIFY("Fortify Guardian", Mob.REQUIEM_FORTIFY_GUARDIAN, NamedTextColor.GRAY),

        ;

        private static final GuardianType[] VALUES = values();

        public final String name;
        public final Mob mob;
        public final TextColor color;

        GuardianType(String name, Mob mob, TextColor color) {
            this.name = name;
            this.mob = mob;
            this.color = color;
        }

        public GuardianType next() {
            return VALUES[(ordinal() + 1) % VALUES.length];
        }
    }

    class LegendaryRequiemAbility extends AbstractAbility {

        public LegendaryRequiemAbility() {
            super(AbstractAbilityBuilder.create("requiem").weapon());
        }

        @Override
        protected boolean onActivateInternal(@Nonnull WarlordsEntity wp) {
            if (!(wp instanceof WarlordsPlayer player) || player.getTeam() == null) {
                return false;
            }
            Optional<PveOption> optionalPveOption = player.getGame().getOption(PveOption.class).stream().findFirst();
            if (optionalPveOption.isEmpty()) {
                return false;
            }
            PveOption pveOption = optionalPveOption.get();
            GuardianType guardianType = selected;
            AbstractMob mob = guardianType.mob.createMob(player.getLocation());
            Summoner.applyToSummon(mob, player);
            pveOption.spawnNewMob(mob, player.getTeam());
            Summoner.applyToSummon(mob, player);

            int durationTicks = Summoner.getSummonDurationTicks(player, summonDurationSeconds * 20);
            if (mob instanceof AbstractRequiemGuardian guardian) {
                guardian.setLifetimeTicks(durationTicks);
            }
            player.playSound(player.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, 1, 1.2f);
            player.sendMessage(Component.text("You summoned an ", NamedTextColor.GRAY)
                                        .append(Component.text(guardianType.name, guardianType.color))
                                        .append(Component.text(" for " + durationTicks / 20 + " seconds!", NamedTextColor.GRAY)));

            new GameRunnable(player.getGame()) {
                @Override
                public void run() {
                    if (pveOption.getMobs().contains(mob)) {
                        mob.getWarlordsNPC().die(mob.getWarlordsNPC(), WarlordsDeathEvent.DeathInfoBuilder.create().setForced(true));
                        pveOption.despawnMob(mob);
                    }
                }
            }.runTaskLater(durationTicks);
            return true;
        }

        @Override
        public List<Object> getDescriptionVariables() {
            return List.of((float) summonDurationSeconds);
        }
    }
}
