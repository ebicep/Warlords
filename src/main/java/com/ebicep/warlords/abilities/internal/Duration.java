package com.ebicep.warlords.abilities.internal;

import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

public interface Duration {

    default int getDurationTicks() {
        return Math.round(getTickDuration().getCalculatedValue());
    }

    FloatModifiable getTickDuration();

}
