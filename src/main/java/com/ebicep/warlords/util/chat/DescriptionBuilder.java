package com.ebicep.warlords.util.chat;

import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.util.java.NumberFormat;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Queue;

/**
 * Builds descriptions (abilities, spec boosts, weapon titles) from config templates.
 */
public final class DescriptionBuilder {

    final public static TextColor COLOR_BROWN = TextColor.color(100, 66, 33);

    /**
     * Builds a description from a config template, e.g. "Deal {{damage}} damage within {{blocks}}."
     * <p>
     * Placeholder syntax: {{type;suffix}} takes the next variable, {{type:literal;suffix}} uses the literal instead.
     * A "+" or "-" directly before a placeholder is moved into the formatted value. A negative value flips it, so "+{{upgrade}}" shows "+5" or "-5".
     * An {@link Upgrade} variable is formatted twice, as "from > to".
     */
    public static TextComponent fromTemplate(String template, List<Object> variables) {
        try {
            Queue<Object> remaining = new LinkedList<>(variables);
            TextComponent.Builder builder = Component.text().color(NamedTextColor.GRAY);
            String rest = template;
            String leadingSign = "";
            while (!rest.isEmpty()) {
                int start = rest.indexOf("{{");
                if (start == -1) {
                    builder.append(Component.text(rest));
                    break;
                }
                if (start != 0) {
                    String text = rest.substring(0, start);
                    if (text.endsWith("+") || text.endsWith("-")) {
                        leadingSign = text.substring(text.length() - 1);
                        text = text.substring(0, text.length() - 1);
                    }
                    if (!text.isEmpty()) {
                        builder.append(Component.text(text));
                    }
                    rest = rest.substring(start);
                    continue;
                }
                int end = rest.indexOf("}}");
                String placeholder = rest.substring(2, end);
                String suffix = "";
                int suffixIndex = placeholder.indexOf(";");
                if (suffixIndex != -1) {
                    suffix = placeholder.substring(suffixIndex + 1);
                    placeholder = placeholder.substring(0, suffixIndex);
                }
                int literalIndex = placeholder.indexOf(":");
                if (literalIndex != -1 && literalIndex != placeholder.length() - 1) {
                    builder.append(format(placeholder.substring(0, literalIndex), suffix, placeholder.substring(literalIndex + 1), leadingSign));
                } else {
                    String type = literalIndex == -1 ? placeholder : placeholder.substring(0, literalIndex);
                    Object value = remaining.poll();
                    if (value == null) {
                        throw new IllegalArgumentException("Not enough variables for template: " + template);
                    }
                    builder.append(format(type, suffix, value, leadingSign));
                }
                leadingSign = "";
                rest = rest.substring(end + 2);
            }
            return builder.build();
        } catch (Exception e) {
            ChatUtils.MessageType.CONFIG.sendErrorMessage(e);
            return Component.text("ERROR", NamedTextColor.RED);
        }
    }

    private static Component format(String type, String suffix, Object value, String sign) {
        if (value instanceof Upgrade(Object from, Object to)) {
            // bold each piece, WordWrap only keeps the style of the innermost components
            return Component.text()
                            .append(bold(format(type, suffix, from, sign)))
                            .append(bold(Component.text(" > ", NamedTextColor.GREEN)))
                            .append(bold(format(type, suffix, to, sign)))
                            .build();
        }
        switch (value) {
            case FloatModifiable floatModifiable -> value = floatModifiable.getCalculatedValue();
            case Double doubleValue -> value = doubleValue.floatValue();
            case Component component -> {
                return component;
            }
            default -> {
            }
        }
        return switch (type) {
            case "damage" -> formatDamageOrHealing(value, suffix, sign, NamedTextColor.RED);
            case "heal", "upgrade" -> formatDamageOrHealing(value, suffix, sign, NamedTextColor.GREEN);
            case "ticks" -> switch (value) {
                case Integer ticks -> formatWithUnit(sign, NumberFormat.formatOptionalHundredths(ticks / 20f), suffix, NamedTextColor.GOLD, ticks == 20 ? " second" : " seconds");
                case Float seconds -> formatWithUnit(sign, NumberFormat.formatOptionalHundredths(seconds), suffix, NamedTextColor.GOLD, seconds == 1 ? " second" : " seconds");
                default -> Component.text(sign + value + suffix, NamedTextColor.GOLD);
            };
            // like ticks, but the value is always seconds
            case "seconds" -> value instanceof Number seconds ?
                              formatWithUnit(sign,
                                      NumberFormat.formatOptionalHundredths(seconds.floatValue()),
                                      suffix,
                                      NamedTextColor.GOLD,
                                      seconds.floatValue() == 1 ? " second" : " seconds"
                              ) :
                              Component.text(sign + value + suffix, NamedTextColor.GOLD);
            case "blocks" -> value instanceof Number blocks ?
                             formatWithUnit(sign,
                                     NumberFormat.formatOptionalTenths(blocks.floatValue()),
                                     suffix,
                                     NamedTextColor.AQUA,
                                     blocks.floatValue() == 1 ? " block" : " blocks"
                             ) :
                             Component.text(sign + value + suffix, NamedTextColor.AQUA);
            case "energy" -> formatNumber(value, suffix, sign, NamedTextColor.YELLOW);
            case "speed" -> formatNumber(value, suffix, sign, NamedTextColor.WHITE);
            case "damageReduction" -> formatNumber(value, suffix, sign, COLOR_BROWN);
            default -> {
                TextColor color = NamedTextColor.NAMES.value(type);
                if (color == null) {
                    color = Objects.requireNonNullElse(TextColor.fromHexString("#" + type), NamedTextColor.DARK_GRAY);
                }
                yield formatNumber(value, suffix, sign, color);
            }
        };
    }

    private static Component bold(Component component) {
        return component.decorate(TextDecoration.BOLD).children(component.children().stream().map(DescriptionBuilder::bold).toList());
    }

    private static Component formatDamageOrHealing(Object value, String suffix, String sign, TextColor color) {
        return switch (value) {
            case Value.RangedValue rangedValue -> Component.text(NumberFormat.formatOptionalTenths(rangedValue.getMinValue()), color)
                                                           .append(Component.text(" - ", NamedTextColor.GRAY))
                                                           .append(Component.text(NumberFormat.formatOptionalTenths(rangedValue.getMaxValue()), color));
            case Value.SetValue setValue -> Component.text(NumberFormat.formatOptionalTenths(setValue.getValue()), color);
            case Number number -> Component.text(applySign(sign, NumberFormat.formatOptionalHundredths(number.floatValue())) + suffix, color);
            default -> Component.text(sign + value + suffix, color);
        };
    }

    private static String applySign(String sign, String number) {
        if (sign.isEmpty() || !number.startsWith("-")) {
            return sign + number;
        }
        return sign.equals("+") ? number : "+" + number.substring(1);
    }

    /**
     * Without a suffix the unit is added after the value, e.g. "5 seconds"; with one only the suffix is, e.g. "5%".
     */
    private static Component formatWithUnit(String sign, String number, String suffix, TextColor color, String unit) {
        if (suffix.isEmpty()) {
            return Component.text().append(Component.text(applySign(sign, number), color)).append(Component.text(unit)).build();
        }
        return Component.text(applySign(sign, number) + suffix, color);
    }

    private static Component formatNumber(Object value, String suffix, String sign, TextColor color) {
        if (value instanceof Number number) {
            return Component.text(applySign(sign, NumberFormat.formatOptionalTenths(number.floatValue())) + suffix, color);
        }
        return Component.text(sign + value + suffix, color);
    }

    /**
     * @return the number of placeholders in the template that take a variable
     */
    public static int countVariablePlaceholders(String template) {
        int count = 0;
        int start = template.indexOf("{{");
        while (start != -1) {
            int end = template.indexOf("}}", start);
            String placeholder = template.substring(start + 2, end);
            int suffixIndex = placeholder.indexOf(";");
            if (suffixIndex != -1) {
                placeholder = placeholder.substring(0, suffixIndex);
            }
            int literalIndex = placeholder.indexOf(":");
            if (literalIndex == -1 || literalIndex == placeholder.length() - 1) {
                count++;
            }
            start = template.indexOf("{{", end);
        }
        return count;
    }

    private DescriptionBuilder() {
    }

    /**
     * A variable shown in bold as its current value followed by its upgraded value, e.g. "10% > 15%"
     */
    public record Upgrade(Object from, Object to) {
    }

}
