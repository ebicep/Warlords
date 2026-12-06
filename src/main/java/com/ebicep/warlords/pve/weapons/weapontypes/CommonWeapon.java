package com.ebicep.warlords.pve.weapons.weapontypes;

import com.ebicep.warlords.player.general.Weapons;
import com.ebicep.warlords.player.general.WeaponsRarity;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.weapons.AbstractTierTwoWeapon;
import com.ebicep.warlords.pve.weapons.WeaponsPvE;
import com.ebicep.warlords.pve.weapons.weaponaddons.Salvageable;
import com.ebicep.warlords.pve.weapons.weaponaddons.WeaponScore;
import com.ebicep.warlords.util.java.MathUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static com.ebicep.warlords.pve.weapons.weaponaddons.WeaponScore.getAverageValue;

public class CommonWeapon extends AbstractTierTwoWeapon implements Salvageable, WeaponScore {


    public CommonWeapon() {
    }

    public CommonWeapon(UUID uuid) {
        super(uuid);
        this.selectedWeaponSkin = Weapons.getRandomWeaponFromRarity(WeaponsRarity.COMMON);
        this.unlockedWeaponSkins.add(this.selectedWeaponSkin);
    }

    public CommonWeapon(WarlordsPlayer warlordsPlayer) {
        super(warlordsPlayer);
        this.selectedWeaponSkin = Weapons.getRandomWeaponFromRarity(WeaponsRarity.COMMON);
        this.unlockedWeaponSkins.add(this.selectedWeaponSkin);
    }

    @Override
    public String getConfigFieldName() {
        return "common";
    }

    @Override
    public WeaponsPvE getRarity() {
        return WeaponsPvE.COMMON;
    }

    @Override
    public TextColor getTextColor() {
        return NamedTextColor.GREEN;
    }

    @Override
    public List<Component> getLore() {
        return Arrays.asList(
                Component.empty(),
                getWeaponScoreString()
        );
    }

    @Override
    public void generateStats() {
        this.meleeDamage = MathUtils.generateRandomValueBetweenInclusive(getValue("meleeDamageMin", int.class), getValue("meleeDamageMax", int.class) - getMeleeDamageRange());
        this.critChance = MathUtils.generateRandomValueBetweenInclusive(getValue("critChanceMin", int.class), getValue("critChanceMax", int.class));
        this.critMultiplier = MathUtils.generateRandomValueBetweenInclusive(getValue("critMultiplierMin", int.class), getValue("critMultiplierMax", int.class));
        this.healthBonus = MathUtils.generateRandomValueBetweenInclusive(getValue("healthBonusMin", int.class), getValue("healthBonusMax", int.class));
    }

    @Override
    public int getMeleeDamageRange() {
        return getValue("meleeDamageRange", int.class);
    }

    @Override
    public List<Double> getWeaponScoreAverageValues() {
        return Arrays.asList(
                getAverageValue(getValue("meleeDamageMin", int.class), getValue("meleeDamageMax", int.class), meleeDamage + getMeleeDamageRange()),
                getAverageValue(getValue("critChanceMin", int.class), getValue("critChanceMax", int.class), critChance),
                getAverageValue(getValue("critMultiplierMin", int.class), getValue("critMultiplierMax", int.class), critMultiplier),
                getAverageValue(getValue("healthBonusMin", int.class), getValue("healthBonusMax", int.class), healthBonus)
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
