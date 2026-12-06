package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.events.player.ingame.WarlordsDamageHealingFinalEvent;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownTypes;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.PermanentCooldown;
import com.ebicep.warlords.player.ingame.instances.type.Modifier;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.java.Pair;
import com.ebicep.warlords.util.warlords.Utils;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.bukkit.Instrument;
import org.bukkit.Note;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Transient;

public class LegendarySuspicious extends AbstractLegendaryWeapon {

    @Transient
    private float meleeCritChance;

    @Transient
    private int energyGain;
    @Transient
    private int energyGainPerLevel;

    public static final List<Pair<Note, Integer>> NOTE_DELAY = new ArrayList<>() {{
        add(new Pair<>(new Note(0, Note.Tone.G, false), 7));
        add(new Pair<>(new Note(1, Note.Tone.C, false), 4));
        add(new Pair<>(new Note(1, Note.Tone.D, true), 4));
        add(new Pair<>(new Note(1, Note.Tone.F, false), 4));
        add(new Pair<>(new Note(2, Note.Tone.F, true), 4));
        add(new Pair<>(new Note(1, Note.Tone.F, false), 5));
        add(new Pair<>(new Note(1, Note.Tone.D, true), 5));
        add(new Pair<>(new Note(1, Note.Tone.C, false), 12));
        add(new Pair<>(new Note(1, Note.Tone.A, true), 4));
        add(new Pair<>(new Note(1, Note.Tone.D, false), 4));
        add(new Pair<>(new Note(1, Note.Tone.C, false), 4));
    }};

    public LegendarySuspicious() {
    }

    public LegendarySuspicious(UUID uuid) {
        super(uuid);
    }

    public LegendarySuspicious(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        energyGain = getValue("energyGain", int.class);
        energyGainPerLevel = getValue("energyGainPerLevel", int.class);
        meleeCritChance = getValue("meleeCritChance", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                energyGain + energyGainPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.SUSPICIOUS;
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        player.getCooldownManager().addCooldown(new PermanentCooldown<>(
                "Suspicious Weapon",
                null,
                LegendarySuspicious.class,
                null,
                player,
                CooldownTypes.WEAPON,
                cooldownManager -> {
                },
                false
        ).addModifier(Modifier.MODIFY_OUTGOING_CRIT_CHANCE, (event, currentCritChance) -> {
                    if (event.getCause().isEmpty()) {
                        currentCritChance.addModifier(FloatModifiable.ModifierType.OVERRIDING, "Suspicious Weapon", meleeCritChance);
                    }
                }
        ));
        player.getGame().registerEvents(new Listener() {
            BukkitTask sound;

            @EventHandler
            public void onEvent(WarlordsDamageHealingFinalEvent event) {
                if (!event.getSource().equals(player)) {
                    return;
                }
                if (event.isDamageInstance() && event.isCrit() && event.getCause().isEmpty()) {
                    player.addEnergy(player, "Suspicious Weapon", energyGain + energyGainPerLevel * getTitleLevel());
                    if (player.getEntity() instanceof Player p) {
                        if (sound != null) {
                            sound.cancel();
                        }
                        sound = new BukkitRunnable() {
                            int tick = 0;
                            int delay = 0;

                            @Override
                            public void run() {
                                if (delay > 0) {
                                    delay--;
                                    return;
                                }
                                if (tick >= NOTE_DELAY.size()) {
                                    this.cancel();
                                    return;
                                }
                                Pair<Note, Integer> note = NOTE_DELAY.get(tick);
                                Utils.playGlobalSound(p.getLocation(), Instrument.PIANO, note.getA());
                                delay = note.getB();
                                tick++;
                            }
                        }.runTaskTimer(Warlords.getInstance(), 0, 0);
                    }
                }
            }
        });
    }
}
