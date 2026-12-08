package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UpgradeSlotTest {

    private final FloatModifiable ticks = new FloatModifiable(100);

    private UpgradeSlot duration(String id) {
        UpgradeSlot slot = UpgradeSlot.modifier(ticks, 20);
        slot.bindTo(id);
        return slot;
    }

    @Test
    void tierBoughtAfterMasterKeepsMaster() {
        UpgradeSlot tier = duration("treeA.duration");
        tier.applyTotal(1, false);
        duration("master.stats.duration").multiply(4);
        assertEquals(480, ticks.getCalculatedValue());

        tier.applyTotal(1.5f, false);
        assertEquals(520, ticks.getCalculatedValue());
    }

    @Test
    void setUsesConfigUnitAndKeepsTiers() {
        duration("runOnce.duration").set(6);
        duration("treeB.duration").applyTotal(1, false);
        assertEquals(140, ticks.getCalculatedValue());
    }

    @Test
    void runOnceMultiplyDoesNotScaleTiers() {
        duration("runOnce.duration").multiply(1.5f);
        duration("treeA.duration").applyTotal(1, false);
        assertEquals(170, ticks.getCalculatedValue());
    }

    @Test
    void operationPicksTheModifierType() {
        duration("treeA.duration").applyTotal(1, false);
        duration("treeB.duration").applyTotal(20, true);
        duration("runOnce.duration").addPercent(30);
        assertEquals(180, ticks.getCalculatedValue(), 1e-3);

        duration("master.stats.duration").addPercent(50);
        assertEquals(240, ticks.getCalculatedValue(), 1e-3);
        duration("master2.stats.duration").multiply(2);
        assertEquals(480, ticks.getCalculatedValue(), 1e-3);
    }

    @Test
    void negativeUnitLowersTheValue() {
        FloatModifiable cooldown = new FloatModifiable(10);
        UpgradeSlot.modifier(cooldown, -1).applyTotal(20, true);
        assertEquals(8, cooldown.getCalculatedValue(), 1e-4);
    }

}
