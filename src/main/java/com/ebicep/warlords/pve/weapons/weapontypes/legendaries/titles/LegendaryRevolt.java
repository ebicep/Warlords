package com.ebicep.warlords.pve.weapons.weapontypes.legendaries.titles;

import com.ebicep.warlords.abilities.internal.Shield;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.AbstractLegendaryWeapon;
import com.ebicep.warlords.pve.weapons.weapontypes.legendaries.LegendaryTitles;
import com.ebicep.warlords.util.warlords.GameRunnable;
import com.ebicep.warlords.util.warlords.PlayerFilter;

import java.util.List;
import java.util.UUID;
import org.springframework.data.annotation.Transient;

public class LegendaryRevolt extends AbstractLegendaryWeapon implements LibraryArchivesTitle {

    @Transient
    private int shredRadius;
    @Transient
    private int shredRadiusPerLevel;
    @Transient
    private int resistanceShredPercent;
    @Transient
    private float resistanceShredPercentPerLevel;

    public LegendaryRevolt() {
    }

    public LegendaryRevolt(UUID uuid) {
        super(uuid);
    }

    public LegendaryRevolt(AbstractLegendaryWeapon legendaryWeapon) {
        super(legendaryWeapon);
    }

    @Override
    public void applyToWarlordsPlayer(WarlordsPlayer player, PveOption pveOption) {
        super.applyToWarlordsPlayer(player, pveOption);

        int radius = shredRadius + shredRadiusPerLevel * getTitleLevel();
        float resistanceShred = resistanceShredPercent + resistanceShredPercentPerLevel * getTitleLevel();

        new GameRunnable(pveOption.getGame()) {
            @Override
            public void run() {
                boolean hasShield = player.getCooldownManager().hasCooldownExtends(Shield.class);
                if (!hasShield) {
                    return;
                }
                PlayerFilter.entitiesAround(player, radius, radius, radius)
                            .aliveEnemiesOf(player)
                            .forEach(enemy -> enemy.setDamageResistance(enemy.getSpec().getDamageResistance() - resistanceShred));
            }
        }.runTaskTimer(0, 20);
    }

    @Override
    protected void loadConfig() {
        super.loadConfig();
        shredRadius = getValue("shredRadius", int.class);
        shredRadiusPerLevel = getValue("shredRadiusPerLevel", int.class);
        resistanceShredPercent = getValue("resistanceShredPercent", int.class);
        resistanceShredPercentPerLevel = getValue("resistanceShredPercentPerLevel", float.class);
    }

    @Override
    public List<Object> getPassiveEffectVariables(int titleLevel) {
        return List.of(
                shredRadius + shredRadiusPerLevel * titleLevel,
                resistanceShredPercent + resistanceShredPercentPerLevel * titleLevel
        );
    }

    @Override
    public LegendaryTitles getTitle() {
        return LegendaryTitles.REVOLT;
    }
}
