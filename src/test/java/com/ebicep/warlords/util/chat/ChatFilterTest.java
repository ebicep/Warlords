package com.ebicep.warlords.util.chat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class ChatFilterTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "nigger", "Nigga", "RETARD",
            "niggers", "niggas", "niggaz", "retards", "retarded",
            "n1gger", "n!gg3r", "nigg@", "r3t4rd", "niiiggggerrr", "retaaard",
            "n i g g e r", "N I G G A", "r e t a r d", "n i g g e r s", "r e t a r d e d",
            "n  i   g g  e r", "r.e.t.a.r.d", "n-i-g-g-a", "n_i_g_g_a", "n 1 g g 3 r",
            "n igger", "ni gger", "nig ger", "nigg er", "nigge r", "nigger s",
            "n igga", "ni gga", "nig ga", "nigg a",
            "r etard", "re tard", "ret ard", "reta rd", "retar d", "retard ed",
            "ni gg er", "nig   ger", "n1g g3r", "NIG GER"
    })
    void replacesFilteredWords(String word) {
        assertEquals("flowers", ChatFilter.filter(word));
        assertEquals("you are a flowers, ok", ChatFilter.filter("you are a " + word + ", ok"));
        assertTrue(ChatFilter.containsFilteredWord(word));
    }

    @Test
    void replacesEveryOccurrence() {
        assertEquals("flowers flowers! (flowers)", ChatFilter.filter("nigger n i g g a! (retard)"));
    }

    @Test
    void keepsNeighbouringWords() {
        assertEquals("flowers is here", ChatFilter.filter("nigger is here"));
        assertEquals("flowers 5 times", ChatFilter.filter("retar d 5 times"));
        assertEquals("flowers so what", ChatFilter.filter("nig ga so what"));
        assertEquals("you n flowers r here", ChatFilter.filter("you n nig ger r here"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "snigger", "sniggered", "retardant", "Niger", "Nigeria", "night", "bigger", "trigger", "return a red card",
            "i g g e r", "gg everyone", "flowers",
            "n1 gg a lot", "n1 gg 4 real", "back n 1994", "re tar down", "night gear", "nice try dude"
    })
    void leavesOtherTextAlone(String text) {
        assertEquals(text, ChatFilter.filter(text));
        assertFalse(ChatFilter.containsFilteredWord(text));
    }

    @Test
    void componentKeepsItsColor() {
        Component filtered = ChatFilter.filter(Component.text("hi nig ger", NamedTextColor.RED)).compact();
        assertEquals(Component.text("hi flowers", NamedTextColor.RED), filtered);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "n", "n!", "ni", "nig", "n i ", "n i g ", "n i g g ", "nigg", "r ", "r e", "ret", "re ta r ", "r e t a r ",
            " ", "!", "! ", "g ", "i", "i "
    })
    void longSpamIsFast(String part) {
        String spam = part.repeat(256);
        String slowTail = "n" + part.repeat(256);
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            ChatFilter.filter(spam);
            ChatFilter.filter(slowTail);
        });
    }

}
