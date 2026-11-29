package com.ebicep.warlords.pve.events.advent;

import com.ebicep.warlords.pve.Currencies;
import com.ebicep.warlords.pve.Spendable;
import com.ebicep.warlords.pve.mobs.MobDrop;
import com.ebicep.warlords.pve.newitems.SpendableRandomNewItem;

import java.util.LinkedHashMap;

/**
 * Christmas Advent Calendar rewards. Days 1-24 + Christmas (25) + New Year (31).
 */
public enum AdventCalendarReward {

    DAY_1(1, rewards(Currencies.COIN, 25_000L, Currencies.SYNTHETIC_SHARD, 200L)),
    DAY_2(2, rewards(Currencies.LEGEND_FRAGMENTS, 150L)),
    DAY_3(3, rewards(Currencies.FAIRY_ESSENCE, 500L)),
    DAY_4(4, rewards(Currencies.SCRAP_METAL, 500L)),
    DAY_5(5, rewards(Currencies.ETHEREUM_CRYSTAL, 3L)),
    DAY_6(6, rewards(SpendableRandomNewItem.EPIC, 1L)),
    DAY_7(7, rewards(Currencies.ASCENDANT_SHARD, 3L)),
    DAY_8(8, rewards(Currencies.COIN, 50_000L)),
    DAY_9(9, rewards(Currencies.SYNTHETIC_SHARD, 400L, Currencies.LEGEND_FRAGMENTS, 200L)),
    DAY_10(10, rewards(Currencies.LEGENDARY_STAR_PIECE, 1L)),
    DAY_11(11, rewards(Currencies.FAIRY_ESSENCE, 1_000L)),
    DAY_12(12, rewards(Currencies.VEILKEEPER_INSIGNIA, 1L)),
    DAY_13(13, rewards(SpendableRandomNewItem.EPIC, 2L)),
    DAY_14(14, rewards(Currencies.SCRAP_METAL, 1_000L)),
    DAY_15(15, rewards(MobDrop.ZENITH_STAR, 1L)),
    DAY_16(16, rewards(Currencies.ETHEREUM_CRYSTAL, 5L)),
    DAY_17(17, rewards(Currencies.COIN, 75_000L)),
    DAY_18(18, rewards(Currencies.ASCENDANT_SHARD, 5L)),
    DAY_19(19, rewards(Currencies.LEGEND_FRAGMENTS, 300L)),
    DAY_20(20, rewards(Currencies.ITEM_LOCK_SCROLL, 1L)),
    DAY_21(21, rewards(SpendableRandomNewItem.LEGENDARY, 1L)),
    DAY_22(22, rewards(Currencies.FAIRY_ESSENCE, 1_500L)),
    DAY_23(23, rewards(MobDrop.ZENITH_STAR, 2L)),
    DAY_24(24, rewards(Currencies.VEILKEEPER_INSIGNIA, 2L, Currencies.COIN, 100_000L)),
    CHRISTMAS(25, rewards(Currencies.ASCENDANT_STAR_PIECE, 1L, SpendableRandomNewItem.LEGENDARY, 1L, MobDrop.ZENITH_STAR, 3L)),
    NEW_YEAR(31, rewards(SpendableRandomNewItem.LEGENDARY, 1L, Currencies.ITEM_LOCK_SCROLL, 1L)),

    ;

    public static final AdventCalendarReward[] VALUES = values();

    public final int day;
    public final LinkedHashMap<Spendable, Long> rewards;

    AdventCalendarReward(int day, LinkedHashMap<Spendable, Long> rewards) {
        this.day = day;
        this.rewards = rewards;
    }

    public String getDisplayName() {
        return switch (this) {
            case CHRISTMAS -> "Christmas Day";
            case NEW_YEAR -> "New Year's Eve";
            default -> "Day " + day;
        };
    }

    private static LinkedHashMap<Spendable, Long> rewards(Object... pairs) {
        LinkedHashMap<Spendable, Long> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((Spendable) pairs[i], (Long) pairs[i + 1]);
        }
        return map;
    }
}
