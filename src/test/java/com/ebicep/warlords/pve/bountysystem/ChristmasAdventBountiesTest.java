package com.ebicep.warlords.pve.bountysystem;

import com.ebicep.warlords.database.repositories.events.pojos.GameEvents;
import com.ebicep.warlords.pve.Currencies;
import com.ebicep.warlords.pve.bountysystem.costs.EventCost;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChristmasAdventBountiesTest {

    @Test
    void eventHasFiveBountiesThatGiveItsPoints() {
        BountyUtils.BountyInfo bountyInfo = BountyUtils.BOUNTY_COLLECTION_INFO.get(GameEvents.CHRISTMAS_ADVENT.name);
        assertNotNull(bountyInfo);
        assertEquals(5, bountyInfo.bounties().length);
        for (Bounty bounty : bountyInfo.bounties()) {
            AbstractBounty created = bounty.create.get();
            assertEquals(bounty, created.getBounty());
            assertInstanceOf(EventCost.class, created);
            assertTrue(created.getCurrencyReward().containsKey(Currencies.EVENT_POINTS_CHRISTMAS_ADVENT));
        }
    }

}
