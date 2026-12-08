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
    void modifierSlotReplacesRatherThanStacks() {
        FloatModifiable cooldown = new FloatModifiable(10);
        UpgradeSlot slot = UpgradeSlot.modifier(cooldown, 1);
        slot.bindTo("treeB.cooldown");

        slot.applyTotal(-5, true);
        assertEquals(9.5f, cooldown.getCalculatedValue(), 1e-4);
        slot.applyTotal(-10, true);
        assertEquals(9f, cooldown.getCalculatedValue(), 1e-4);
    }

    @Test
    void slotsWithDifferentIdsDoNotOverwriteEachOther() {
        FloatModifiable energy = new FloatModifiable(70);
        UpgradeSlot a = UpgradeSlot.modifier(energy, 1);
        UpgradeSlot b = UpgradeSlot.modifier(energy, 1);
        a.bindTo("treeA.energy");
        b.bindTo("treeB.energy");

        a.applyTotal(-5, false);
        b.applyTotal(-10, false);
        assertEquals(55f, energy.getCalculatedValue(), 1e-4);
    }

    @Test
    void statSlotUsesBaseFromFirstTier() {
        float[] field = {35};
        UpgradeSlot slot = UpgradeSlot.intStat(() -> (int) field[0], v -> field[0] = v);

        slot.applyTotal(2.5f, false);
        assertEquals(37, field[0]);
        slot.applyTotal(5f, false);
        assertEquals(40, field[0]);
        slot.applyTotal(7.5f, false);
        assertEquals(42, field[0]);
    }

    @Test
    void masterAddAndMultiplyStackOnTiers() {
        float[] field = {7};
        UpgradeSlot slot = UpgradeSlot.stat(() -> field[0], v -> field[0] = v);
        slot.applyTotal(1, false);
        slot.multiply(2);
        assertEquals(16f, field[0]);

        FloatModifiable cooldown = new FloatModifiable(40);
        UpgradeSlot cooldownSlot = UpgradeSlot.modifier(cooldown, 1);
        cooldownSlot.bindTo("master.stats[0].cooldown");
        cooldownSlot.multiply(.75f);
        assertEquals(30f, cooldown.getCalculatedValue(), 1e-4);
    }

    @Test
    void runOnceAndMasterStatsStack() {
        FloatModifiable damage = new FloatModifiable(100);
        UpgradeSlot runOnce = UpgradeSlot.modifier(damage, 1);
        UpgradeSlot master = UpgradeSlot.modifier(damage, 1);
        runOnce.bindTo(UpgradeSlot.RUN_ONCE + "[0].damage");
        master.bindTo("master2.stats[0].damage");

        UpgradeSlot tier = UpgradeSlot.modifier(damage, 1);
        tier.bindTo("treeA.damage");

        runOnce.addPercent(30);
        tier.applyTotal(30, true);
        assertEquals(160f, damage.getCalculatedValue(), 1e-3);
        master.multiply(2);
        assertEquals(320f, damage.getCalculatedValue(), 1e-3);
    }

    @Test
    void addIsFlat() {
        FloatModifiable cooldown = new FloatModifiable(40);
        UpgradeSlot slot = UpgradeSlot.modifier(cooldown, 1);
        slot.bindTo("runOnce.cooldown");
        slot.add(-6);
        assertEquals(34f, cooldown.getCalculatedValue(), 1e-4);
    }

    @Test
    void setReplacesTheBaseAndKeepsModifiers() {
        FloatModifiable radius = new FloatModifiable(10);
        UpgradeSlot slot = UpgradeSlot.modifier(radius, 1);
        slot.bindTo("treeA[0].radius");
        slot.applyTotal(2, false);
        slot.set(15);
        assertEquals(17f, radius.getCalculatedValue(), 1e-4);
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
