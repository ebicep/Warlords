package com.ebicep.warlords.game.option.pve.anomaly;

import com.ebicep.warlords.game.option.MarkerOption;
import com.ebicep.warlords.game.option.Option;
import com.ebicep.warlords.game.option.marker.LocationMarker;
import org.bukkit.Location;

/**
 * A possible spawn location for a Forsaken Labyrinth key.
 */
public interface LabyrinthKeyMarker extends LocationMarker {

    static LabyrinthKeyMarker create(Location location) {
        return new LabyrinthKeyMarker() {
            @Override
            public Location getLocation() {
                return location;
            }
        };
    }

    default Option asOption() {
        return new MarkerOption(this);
    }
}
