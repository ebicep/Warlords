package com.ebicep.warlords.game.maps;

import com.ebicep.warlords.game.option.Option;
import com.ebicep.warlords.game.option.pve.anomaly.ForsakenLabyrinthCurrencyOption;
import com.ebicep.warlords.game.option.pve.anomaly.ForsakenLabyrinthOption;
import com.ebicep.warlords.game.option.pve.anomaly.LabyrinthAltarMarker;
import com.ebicep.warlords.game.option.pve.anomaly.LabyrinthKeyMarker;
import com.ebicep.warlords.util.bukkit.LocationFactory;

import java.util.List;

public class ForsakenLabyrinth extends AbstractAnomalyMap {

    private static final double[] PLAYER_SPAWN = {0.5, 65, -154.5};
    private static final double[] ALTAR_LOCATION = {0, 65, 0};
    private static final double[][] KEY_LOCATIONS = {
            {-57.5, 66, -94.5},
            {11.5, 66, -83.5},
            {56.5, 66, -20},
            {-2.5, 66, 125},
            {-109.5, 66, 82.5},
            {-67.5, 66, 23.5}
    };

    public ForsakenLabyrinth() {
        super("Forsaken Labyrinth", "ForsakenLabyrinth", PLAYER_SPAWN);
    }

    @Override
    protected void addAnomalyOptions(List<Option> options, LocationFactory loc) {
        options.add(LabyrinthAltarMarker.create(location(loc, ALTAR_LOCATION)).asOption());
        for (double[] keyLocation : KEY_LOCATIONS) {
            options.add(LabyrinthKeyMarker.create(location(loc, keyLocation)).asOption());
        }
        options.add(new ForsakenLabyrinthCurrencyOption());
        options.add(new ForsakenLabyrinthOption());
    }
}
