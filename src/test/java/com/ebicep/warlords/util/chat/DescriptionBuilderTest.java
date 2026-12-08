package com.ebicep.warlords.util.chat;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DescriptionBuilderTest {

    private static String format(String template, Object value) {
        return PlainTextComponentSerializer.plainText().serialize(DescriptionBuilder.fromTemplate(template, List.of(value)));
    }

    @Test
    void negativeValueFlipsTheSignBeforeIt() {
        assertEquals("+10 Energy Cost", format("+{{upgrade}} Energy Cost", 10));
        assertEquals("-10 Energy Cost", format("+{{upgrade}} Energy Cost", -10));
        assertEquals("-20% Cooldown Reduction", format("+{{upgrade;%}} Cooldown Reduction", -20f));
        assertEquals("-5 energy", format("-{{energy}} energy", 5));
        assertEquals("+5 energy", format("-{{energy}} energy", -5));
    }

}
