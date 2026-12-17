package com.ebicep.warlords.game.option.pve.wavedefense.events.fieldeffects.effects;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlackIceTest {

    @Test
    void resistanceIsHalfAsEffective() {
        assertEquals(1, BlackIce.weakenResistance(1), .001);
        assertEquals(.8, BlackIce.weakenResistance(.6f), .001);
        assertEquals(.5, BlackIce.weakenResistance(0), .001);
    }

    @Test
    void increasedKnockbackIsUnchanged() {
        assertEquals(1.2, BlackIce.weakenResistance(1.2f), .001);
    }

}
