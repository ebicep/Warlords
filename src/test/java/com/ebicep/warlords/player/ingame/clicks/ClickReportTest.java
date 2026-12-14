package com.ebicep.warlords.player.ingame.clicks;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

class ClickReportTest {

    @Test
    void discordMessagesAreSplitOnLines() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            lines.add(i + " " + "x".repeat(150));
        }

        List<String> messages = ClickReport.toDiscordMessages(lines);

        List<String> sent = new ArrayList<>();
        for (String message : messages) {
            assertTrue(message.length() <= 2000);
            assertTrue(message.startsWith("```\n") && message.endsWith("\n```"));
            sent.addAll(List.of(message.substring(4, message.length() - 4).split("\n")));
        }
        assertEquals(lines, sent);
    }

    @Test
    void sidesWithoutClicksAreLeftOut() {
        ClickTracker.Side left = new ClickTracker.Side(2104, 21, 17.2, 14.8, OptionalDouble.of(0.3));
        ClickTracker.Side right = new ClickTracker.Side(0, 0, 0, 0, OptionalDouble.empty());

        String line = ClickReport.formatLine("PlayerA", new ClickTracker.Stats(left, right, false));

        assertEquals("⚠ PlayerA  L: peak 21 | 5s 17.2 | active 14.8 | 2,104 clicks | variation 0.3", line);
    }

}
