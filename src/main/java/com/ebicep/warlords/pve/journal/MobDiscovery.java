package com.ebicep.warlords.pve.journal;

import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.tiers.RaidBossMob;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class MobDiscovery {

    public static final List<Mob.MobGroup> JOURNAL_GROUPS = List.of(
            Mob.MobGroup.BASIC,
            Mob.MobGroup.INTERMEDIATE,
            Mob.MobGroup.ADVANCED,
            Mob.MobGroup.ELITE,
            Mob.MobGroup.CHAMPION,
            Mob.MobGroup.BOSS_MINIONS,
            Mob.MobGroup.BOSSES,
            Mob.MobGroup.EVENT_BOSS_MINIONS,
            Mob.MobGroup.EVENT_BOSSES
    );

    private static final Pattern PARAGRAPH_BREAK = Pattern.compile("\\n+");
    private static final Pattern SENTENCE_BREAK = Pattern.compile("(?<=[.!?])\\s+(?=[A-Z])");

    private MobDiscovery() {
    }

    public static List<Mob> journalMobs() {
        List<Mob> mobs = new ArrayList<>();
        for (Mob.MobGroup group : JOURNAL_GROUPS) {
            mobs.addAll(List.of(group.mobs));
        }
        return mobs;
    }

    public static String getMechanics(Mob mob) {
        return mob.description;
    }

    public static List<String> getMechanicsParagraphs(Mob mob) {
        String mechanics = getMechanics(mob);
        if (mechanics == null || mechanics.isBlank()) {
            return List.of();
        }
        if (mechanics.indexOf('\n') >= 0) {
            List<String> paragraphs = new ArrayList<>();
            for (String paragraph : PARAGRAPH_BREAK.split(mechanics)) {
                String trimmed = paragraph.trim();
                if (!trimmed.isEmpty()) {
                    paragraphs.add(trimmed);
                }
            }
            return paragraphs;
        }
        String[] sentences = SENTENCE_BREAK.split(mechanics.trim());
        if (sentences.length <= 2) {
            return List.of(mechanics.trim());
        }
        List<String> paragraphs = new ArrayList<>();
        int index = 0;
        while (index < sentences.length) {
            int remaining = sentences.length - index;
            int take = remaining == 3 ? 2 : Math.min(2, remaining);
            paragraphs.add(String.join(" ", List.of(sentences).subList(index, index + take)).trim());
            index += take;
        }
        return paragraphs;
    }

    public static String getDisplayName(Mob mob) {
        if (mob.name != null && !mob.name.isEmpty()) {
            return mob.name;
        }
        return mob.name();
    }

    public static long getKills(DatabasePlayer databasePlayer, Mob mob) {
        String name = mob.name;
        if (name == null || name.isEmpty()) {
            return 0;
        }
        return databasePlayer.getPveStats().getMobKillCount(name);
    }

    public static long getDeaths(DatabasePlayer databasePlayer, Mob mob) {
        String name = mob.name;
        if (name == null || name.isEmpty()) {
            return 0;
        }
        return databasePlayer.getPveStats().getMobDeathCount(name);
    }

    public static boolean isDiscovered(DatabasePlayer databasePlayer, Mob mob) {
        return getKills(databasePlayer, mob) > 0;
    }

    public static int discoveredCount(DatabasePlayer databasePlayer, Mob.MobGroup group) {
        int discovered = 0;
        for (Mob mob : group.mobs) {
            if (isDiscovered(databasePlayer, mob)) {
                discovered++;
            }
        }
        return discovered;
    }
}
