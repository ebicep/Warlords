package com.ebicep.warlords.pve.weapons.weapontypes;

import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.general.Weapons;
import com.ebicep.warlords.player.general.WeaponsRarity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.Currencies;
import com.ebicep.warlords.pve.weapons.AbstractTierTwoWeapon;
import com.ebicep.warlords.pve.weapons.WeaponsPvE;
import com.ebicep.warlords.pve.weapons.weaponaddons.Salvageable;
import com.ebicep.warlords.pve.weapons.weaponaddons.Upgradeable;
import com.ebicep.warlords.pve.weapons.weaponaddons.WeaponScore;
import com.ebicep.warlords.util.java.MathUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.*;

import static com.ebicep.warlords.pve.weapons.weaponaddons.WeaponScore.getAverageValue;
import static com.ebicep.warlords.util.java.NumberFormat.formatOptionalTenths;

public class EpicWeapon extends AbstractTierTwoWeapon implements Salvageable, WeaponScore, Upgradeable {

    @Field("speed_bonus")
    protected float speedBonus;
    @Field("upgrade_level")
    protected int upgradeLevel = 0;

    public EpicWeapon() {
    }

    public EpicWeapon(UUID uuid) {
        super(uuid);
        this.selectedWeaponSkin = Weapons.getRandomWeaponFromRarity(WeaponsRarity.EPIC);
        this.unlockedWeaponSkins.add(this.selectedWeaponSkin);
    }

    public EpicWeapon(WarlordsPlayer warlordsPlayer) {
        super(warlordsPlayer);
        this.selectedWeaponSkin = Weapons.getRandomWeaponFromRarity(WeaponsRarity.EPIC);
        this.unlockedWeaponSkins.add(this.selectedWeaponSkin);
    }

    @Override
    public void generateStats() {
        this.meleeDamage = MathUtils.generateRandomValueBetweenInclusive(getValue("meleeDamageMin", int.class), getValue("meleeDamageMax", int.class) - getMeleeDamageRange());
        this.critChance = MathUtils.generateRandomValueBetweenInclusive(getValue("critChanceMin", int.class), getValue("critChanceMax", int.class));
        this.critMultiplier = MathUtils.generateRandomValueBetweenInclusive(getValue("critMultiplierMin", int.class), getValue("critMultiplierMax", int.class));
        this.healthBonus = MathUtils.generateRandomValueBetweenInclusive(getValue("healthBonusMin", int.class), getValue("healthBonusMax", int.class));
        this.speedBonus = MathUtils.generateRandomValueBetweenInclusive(getValue("speedBonusMin", int.class), getValue("speedBonusMax", int.class));
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);
        player.getSpeed().addBaseModifier(getSpeedBonus());
    }

    @Override
    public String getConfigFieldName() {
        return "epic";
    }

    @Override
    public WeaponsPvE getRarity() {
        return WeaponsPvE.EPIC;
    }

    @Override
    public int getMeleeDamageRange() {
        return getValue("meleeDamageRange", int.class);
    }

    @Override
    public List<Component> getLore() {
        return Arrays.asList(
                Component.text("Speed: ", NamedTextColor.GRAY)
                         .append(Component.text(format(getSpeedBonus()) + "%", NamedTextColor.GREEN)),
                Component.empty(),
                getWeaponScoreString()
        );
    }

    @Override
    public List<Component> getLoreAddons() {
        return Collections.singletonList(Component.text("Upgrade Level [" + getUpgradeLevel() + "/" + getMaxUpgradeLevel() + "]", NamedTextColor.LIGHT_PURPLE));
    }

    @Override
    public TextColor getTextColor() {
        return NamedTextColor.DARK_PURPLE;
    }

    public float getSpeedBonus() {
        return speedBonus;
    }

    @Override
    public void upgrade() {
        this.upgradeLevel++;
        this.meleeDamage *= meleeDamage < 0 ? getUpgradeMultiplierNegative() : getEpicUpgradeMultiplier();
        this.healthBonus *= healthBonus < 0 ? getUpgradeMultiplierNegative() : getEpicUpgradeMultiplier();
        this.speedBonus *= speedBonus < 0 ? getUpgradeMultiplierNegative() : getEpicUpgradeMultiplier();
    }

    @Override
    public List<Component> getUpgradeLore() {
        float upgradedMeleeDamage = meleeDamage * (meleeDamage < 0 ? getUpgradeMultiplierNegative() : getEpicUpgradeMultiplier());
        return Arrays.asList(
                Component.text("Damage: ", NamedTextColor.GRAY)
                         .append(Component.text(formatOptionalTenths(meleeDamage), NamedTextColor.RED))
                         .append(Component.text(" - "))
                         .append(Component.text(formatOptionalTenths(meleeDamage + getMeleeDamageRange()), NamedTextColor.RED))
                         .append(GREEN_ARROW)
                         .append(Component.text(formatOptionalTenths(upgradedMeleeDamage), NamedTextColor.RED))
                         .append(Component.text(" - "))
                         .append(Component.text(formatOptionalTenths(upgradedMeleeDamage + getMeleeDamageRange()), NamedTextColor.RED)),
                Component.text("Crit Chance: ", NamedTextColor.GRAY)
                         .append(Component.text(formatOptionalTenths(critChance) + "%", NamedTextColor.RED))
                         .append(GREEN_ARROW)
                         .append(Component.text(formatOptionalTenths(critChance) + "%", NamedTextColor.RED)),
                Component.text("Crit Multiplier: ", NamedTextColor.GRAY)
                         .append(Component.text(formatOptionalTenths(critMultiplier) + "%", NamedTextColor.RED))
                         .append(GREEN_ARROW)
                         .append(Component.text(formatOptionalTenths(critMultiplier) + "%", NamedTextColor.RED)),
                Component.empty(),
                Component.text("Health: ", NamedTextColor.GRAY)
                         .append(Component.text(format(healthBonus), NamedTextColor.GREEN))
                         .append(GREEN_ARROW)
                         .append(Component.text(format(healthBonus * (healthBonus > 0 ?
                                 getEpicUpgradeMultiplier() :
                                                                      getUpgradeMultiplierNegative())), NamedTextColor.GREEN)),
                Component.text("Speed: ", NamedTextColor.GRAY)
                         .append(Component.text(format(speedBonus) + "%", NamedTextColor.GREEN))
                         .append(GREEN_ARROW)
                         .append(Component.text(format(speedBonus * (speedBonus > 0 ?
                                 getEpicUpgradeMultiplier() :
                                                                     getUpgradeMultiplierNegative())) + "%", NamedTextColor.GREEN))
        );
    }

    @Override
    public int getUpgradeLevel() {
        return upgradeLevel;
    }

    @Override
    public int getMaxUpgradeLevel() {
        return 2;
    }

    @Override
    public LinkedHashMap<Currencies, Long> getUpgradeCost(int tier) {
        LinkedHashMap<Currencies, Long> cost = new LinkedHashMap<>();
        getMapValue("upgradeCost." + tier, long.class).forEach((currency, amount) -> cost.put(Currencies.valueOf(currency), amount));
        return cost;
    }

    @Override
    public List<Double> getWeaponScoreAverageValues() {
        return Arrays.asList(
                getAverageValue(getValue("meleeDamageMin", int.class), getValue("meleeDamageMax", int.class) - getMeleeDamageRange(), meleeDamage / Math.pow(getUpgradeMultiplier(), upgradeLevel)),
                getAverageValue(getValue("critChanceMin", int.class), getValue("critChanceMax", int.class), critChance),
                getAverageValue(getValue("critMultiplierMin", int.class), getValue("critMultiplierMax", int.class), critMultiplier),
                getAverageValue(getValue("healthBonusMin", int.class), getValue("healthBonusMax", int.class), healthBonus / Math.pow(getUpgradeMultiplier(), upgradeLevel)),
                getAverageValue(getValue("speedBonusMin", int.class), getValue("speedBonusMax", int.class), speedBonus / Math.pow(getUpgradeMultiplier(), upgradeLevel))
        );
    }

    @Override
    public int getMinSalvageAmount() {
        return getValue("minSalvageAmount", int.class);
    }

    @Override
    public int getMaxSalvageAmount() {
        return getValue("maxSalvageAmount", int.class);
    }
}
