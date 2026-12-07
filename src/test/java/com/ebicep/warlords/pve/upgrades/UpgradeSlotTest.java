package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UpgradeSlotTest {

    private final FloatModifiable ticks = new FloatModifiable(100);

    private UpgradeSlot duration(String id) {
        UpgradeSlot slot = UpgradeSlot.modifier(UpgradeCategory.DURATION, "+{v}s Duration", ticks, FloatModifiable.ModifierType.ADDITIVE, 20);
        slot.bindTo(id);
        return slot;
    }

    @Test
    void tierBoughtAfterMasterKeepsMaster() {
        UpgradeSlot tier = duration("treeA.duration");
        tier.applyTotal(1);
        duration("master.stats.duration").multiply(4);
        assertEquals(480, ticks.getCalculatedValue());

        tier.applyTotal(1.5f);
        assertEquals(520, ticks.getCalculatedValue());
    }

    @Test
    void setUsesConfigUnitAndKeepsTiers() {
        duration("runOnce.duration").set(6);
        duration("treeB.duration").applyTotal(1);
        assertEquals(140, ticks.getCalculatedValue());
    }

    @Test
    void runOnceMultiplyDoesNotScaleTiers() {
        duration("runOnce.duration").multiply(1.5f);
        duration("treeA.duration").applyTotal(1);
        assertEquals(170, ticks.getCalculatedValue());
    }

}
