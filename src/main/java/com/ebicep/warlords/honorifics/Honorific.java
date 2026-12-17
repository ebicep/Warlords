package com.ebicep.warlords.honorifics;

import com.ebicep.warlords.pve.Currencies;
import com.ebicep.warlords.pve.mobs.MobDrop;
import org.bukkit.Material;

import javax.annotation.Nullable;

public enum Honorific {

    THE_MIGHTY_ROLLER("The Mighty Roller", "Reroll items 90 times.", Material.REPEATER, null),
    GOLDEN("Golden", "Purchased from The Artificer.", Material.GOLD_INGOT, HonorificCost.of(Currencies.COIN, 50_000_000)),
    PROSPEROUS("Prosperous", "Purchased from The Artificer.", Material.GOLDEN_BOOTS, HonorificCost.of(Currencies.COIN, 250_000_000)),
    SYNTHESIZER("Synthesizer", "Synthesize 100 Star Pieces.", Material.NETHER_STAR, null),
    EXTREMA("Extrema", "Complete Extreme Wave Defense in under 8 minutes.", Material.NETHERITE_SWORD, null),
    ONE_FOR_ALL("One for All", "Defeat the One of Nine boss. A teammate's kill counts.", Material.WITHER_SKELETON_SKULL, null),
    LEGEND("Legend", "Purchased from The Artificer.", Material.BLAZE_POWDER, HonorificCost.of(Currencies.LEGEND_FRAGMENTS, 400_000)),
    THE_HEART_THIEF("The Heart Thief", "Defeat the Lilium boss. A teammate's kill counts.", Material.HEART_OF_THE_SEA, null),
    BOUNDLESS("Boundless", "Complete 200 consecutive Endless waves.", Material.END_CRYSTAL, null),
    GOLEM("Golem", "Defeat 50,000 Iron Golems.", Material.IRON_BLOCK, null),
    GOD_OF_WAR("God of War", "Defeat 2,000,000 mobs.", Material.NETHERITE_SWORD, null),
    EXPLORER("Explorer", "Reach floor 30 in Ancient Renegades.", Material.COMPASS, null),
    TREASURER("Treasurer", "Reach floor 100 in Ancient Renegades.", Material.CHEST, null),
    SLAUGHTERER("Slaughterer", "Survive 180 minutes in Onslaught.", Material.REDSTONE, null),
    SYNTHETIC("Synthetic", "Purchased from The Artificer.", Material.AMETHYST_SHARD, HonorificCost.of(Currencies.SYNTHETIC_SHARD, 500_000)),
    STAR_GUIDE("Star Guide", "Use 500 Star Pieces.", Material.NETHER_STAR, null),
    HARMONIOUS("Harmonious", "Purchased from The Artificer.", Material.MAGENTA_DYE, HonorificCost.of(Currencies.FAIRY_ESSENCE, 200_000)),
    SUPPLIER("Supplier", "Roll 50,000 Supply Drop Tokens.", Material.FIREWORK_STAR, null),
    CHARM_OF_ZENITH("Charm of Zenith", "Purchased from The Artificer.", Material.WIND_CHARGE, HonorificCost.of(MobDrop.ZENITH_STAR, 500)),
    LIMITLESS("Limitless", "Purchased from The Artificer.", Material.CLOCK, HonorificCost.of(Currencies.LIMIT_BREAKER, 400)),
    PRESTIGIOUS("Prestigious", "Reach prestige 30 on any class.", Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, null),
    SKELETRON("Skeletron", "Defeat 50,000 Skeletons.", Material.SKELETON_SKULL, null),
    CHAMPION("Champion", "Defeat 10,000 Champion-tier mobs.", Material.TOTEM_OF_UNDYING, null),
    COLLATERAL("Collateral", "Deal 1 billion damage in a single game.", Material.TNT, null),
    TWO_FATES("Two Fates", "Complete the Regnum of Two Crowns raid.", Material.GOLDEN_SWORD, null),
    CROWNED_HEIR("Crowned Heir", "Complete Regnum of Two Crowns raid on Oblivion difficulty with only 4 players.", Material.GOLDEN_HELMET, null),
    ASCENDED("Ascended", "Purchased from The Artificer.", Material.ECHO_SHARD, HonorificCost.of(Currencies.ASCENDANT_SHARD, 2_000)),
    LOSER("Loser", "Die 1,000 times.", Material.BONE, null),
    GOOBER("Goober", "Die to your own damage.", Material.SLIME_BALL, null),
    MONEYBAGS("Moneybags", "Earn 200,000 coins from a single game.", Material.GOLD_BLOCK, null),
    PICKLE("Pickle", "?????", Material.SEA_PICKLE, null),
    REAPER("Reaper", "Kill someone with the Sacrifice item.", Material.IRON_HOE, null),
    NO_LIFE("No Life", "Play 10,000 games.", Material.RECOVERY_COMPASS, null),
    COOKED("Cooked", "Kill 500 enemies with the burn effect.", Material.CAMPFIRE, null),
    FROG("Frog", "Turn into a frog 30 times using the Gambler item.", Material.FROG_SPAWN_EGG, null),
    FRACTAL("Fractal", "Deal 300K damage in a single hit.", Material.AMETHYST_CLUSTER, null),
    HEAVYWEIGHT("Heavyweight", "Win 100 capture the flag games.", Material.NETHERITE_CHESTPLATE, null),
    YOU_NEED_ME("You Need Me", "Return 100 Flags in Capture the flag.", Material.WHITE_BANNER, null),
    PERFECTED("Perfected", "Max out a weapon in PvE.", Material.SMITHING_TABLE, null),
    PLANT("Plant", "Max out the foraging life skill.", Material.SWEET_BERRIES, null),
    PENGUIN("Penguin", "Kill 3,000 frozen or slowed enemies.", Material.BLUE_ICE, null),
    SHRIMP("Shrimp", "Jump 3,000 times in game.", Material.TROPICAL_FISH, null),
    PRISM("Prism", "Kill 500 enemies with reflective damage.", Material.PRISMARINE_SHARD, null),
    UNSTABLE("Unstable", "Unlock 120 anomaly caches without gaining a single legendary or sovereign item.", Material.ENDER_EYE, null),
    WELLSPRING("Wellspring", "Complete all lifetime bounties.", Material.WATER_BUCKET, null),
    GLACIAL("Glacial", "Purchased from the Christmas Advent Shop.", Material.PACKED_ICE, null);

    public static final Honorific[] VALUES = values();

    private final String displayName;
    private final String requirement;
    private final Material icon;
    @Nullable
    private final HonorificCost cost;

    Honorific(String displayName, String requirement, Material icon, @Nullable HonorificCost cost) {
        this.displayName = displayName;
        this.requirement = requirement;
        this.icon = icon;
        this.cost = cost;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getRequirement() {
        return requirement;
    }

    public Material getIcon() {
        return icon;
    }

    @Nullable
    public HonorificCost getCost() {
        return cost;
    }

    public boolean isPurchasable() {
        return cost != null;
    }
}
