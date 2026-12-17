package com.ebicep.warlords.util.chat;

import net.kyori.adventure.text.Component;

import java.util.regex.Pattern;

public final class ChatFilter {

    private static final String REPLACEMENT = "flowers";
    private static final String SEPARATORS = "[\\s.,_*~/-]*";
    private static final String ALLOWED = "(?!n_1_9_9_4|n1\\s_gg\\s_[a@4])";
    private static final String WORDS =
            "(?:n+(?:_[i1!|])+(?:_[g9]){2,}(?:(?:_[e3])+_r+|_[a@4]+h*)|r+(?:_[e3])+(?:_t)+(?:_[a@4])+(?:_r)+_d+)";
    private static final String ENDINGS = "(?:[s5z]+|[e3]+d+|_[sz]+|_e+_d+)?";
    private static final Pattern FILTERED_WORDS = Pattern.compile(
            "(?<!\\p{L})" + (ALLOWED + WORDS + ENDINGS).replace("_", SEPARATORS) + "(?!\\p{L})",
            Pattern.CASE_INSENSITIVE
    );

    private ChatFilter() {
    }

    public static String filter(String message) {
        return FILTERED_WORDS.matcher(message).replaceAll(REPLACEMENT);
    }

    public static Component filter(Component message) {
        return message.replaceText(builder -> builder.match(FILTERED_WORDS).replacement(REPLACEMENT));
    }

    public static boolean containsFilteredWord(String text) {
        return FILTERED_WORDS.matcher(text).find();
    }

}
