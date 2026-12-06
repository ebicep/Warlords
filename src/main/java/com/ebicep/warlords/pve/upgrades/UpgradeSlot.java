package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.util.java.NumberFormat;
import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Something an upgrade tier or master upgrade can change, referenced from config by key.
 * <p>
 * Tiers call {@link #applyTotal(float)} with the running total for that tier (e.g. 15, 30, 45, 60),
 * so buying tier 2 replaces tier 1's effect rather than stacking on it.
 */
public interface UpgradeSlot {

    String TIER_LOG = "Upgrade Branch";
    String MASTER_LOG = "Master Upgrade";

    /**
     * @param category    tier name
     * @param line        default tier description, {v} is replaced with the tier total
     * @param targets     values the modifier is added to
     * @param type        how the modifier applies
     * @param scale       total * scale is the modifier value, e.g. 1/100 for percents, -1 for reductions
     */
    static UpgradeSlot modifier(UpgradeCategory category, String line, List<FloatModifiable> targets, FloatModifiable.ModifierType type, float scale) {
        return new ModifierSlot(category, line, targets, type, scale);
    }

    static UpgradeSlot modifier(UpgradeCategory category, String line, FloatModifiable target, FloatModifiable.ModifierType type, float scale) {
        return modifier(category, line, List.of(target), type, scale);
    }

    /**
     * For plain fields. The base is read when the first tier is bought, then each tier sets base + total.
     */
    static UpgradeSlot stat(UpgradeCategory category, String line, Supplier<Float> getter, Consumer<Float> setter) {
        return new StatSlot(category, line, getter, setter);
    }

    static UpgradeSlot intStat(UpgradeCategory category, String line, Supplier<Integer> getter, Consumer<Integer> setter) {
        return stat(category, line, () -> (float) getter.get(), v -> setter.accept((int) (float) v));
    }

    /**
     * For plain fields scaled by a percent: the base is read when the first tier is bought, then each tier sets base * (1 + total / 100).
     */
    static UpgradeSlot percentStat(UpgradeCategory category, String line, Supplier<Float> getter, Consumer<Float> setter) {
        float[] base = {Float.NaN};
        return custom(category, line, total -> {
            if (Float.isNaN(base[0])) {
                base[0] = getter.get();
            }
            setter.accept(base[0] * (1 + total / 100));
        });
    }

    /**
     * Applies the same total to several slots, e.g. two radii that always grow together.
     */
    static UpgradeSlot all(UpgradeCategory category, String line, UpgradeSlot... slots) {
        return new UpgradeSlot() {
            @Override
            public UpgradeCategory category() {
                return category;
            }

            @Override
            public String line() {
                return line;
            }

            @Override
            public void applyTotal(float total) {
                for (UpgradeSlot slot : slots) {
                    slot.applyTotal(total);
                }
            }

            @Override
            public void add(float amount) {
                for (UpgradeSlot slot : slots) {
                    slot.add(amount);
                }
            }

            @Override
            public void multiply(float factor) {
                for (UpgradeSlot slot : slots) {
                    slot.multiply(factor);
                }
            }

            @Override
            public void bindTo(String id) {
                for (int i = 0; i < slots.length; i++) {
                    slots[i].bindTo(id + "[" + i + "]");
                }
            }
        };
    }

    /**
     * For effects that don't fit the other slots. The consumer gets the tier total and must not stack with earlier tiers.
     * Master "stats" can't add to or multiply it.
     */
    static UpgradeSlot custom(UpgradeCategory category, String line, Consumer<Float> applyTotal) {
        return new UpgradeSlot() {
            @Override
            public UpgradeCategory category() {
                return category;
            }

            @Override
            public String line() {
                return line;
            }

            @Override
            public void applyTotal(float total) {
                applyTotal.accept(total);
            }

            @Override
            public void add(float amount) {
                throw new UnsupportedOperationException("Custom upgrade slots don't support master stats");
            }

            @Override
            public void multiply(float factor) {
                throw new UnsupportedOperationException("Custom upgrade slots don't support master stats");
            }
        };
    }

    /**
     * @return the tier name, or null to take the name from the next slot in the same tier
     */
    @Nullable
    UpgradeCategory category();

    String line();

    /**
     * Sets this slot's tier effect to the given total.
     */
    void applyTotal(float total);

    /**
     * Master upgrade: adds on top of whatever tiers applied.
     */
    void add(float amount);

    /**
     * Master upgrade: multiplies the current value.
     */
    void multiply(float factor);

    /**
     * Called once with the slot's config location (e.g. "treeA.cooldown") before it is applied,
     * so slots on the same value from different entries don't overwrite each other's modifiers.
     */
    default void bindTo(String id) {
    }

    /**
     * Adapts a slot to the existing {@link UpgradeTreeBuilder}, which already handles tier names, costs and the effectiveness event.
     */
    static UpgradeTypes.UpgradeType asUpgradeType(UpgradeSlot slot, @Nullable String line) {
        if (slot.category() == null) {
            // unnamed, so the tier takes its name from the next slot, like legacy unnamed upgrade types
            return new UpgradeTypes.UpgradeType() {
                @Nullable
                @Override
                public String getDescription0(String value) {
                    return line == null ? null : line.replace("{v}", value);
                }

                @Override
                public void run(float value) {
                    slot.applyTotal(value);
                }
            };
        }
        return new UpgradeTypes.NamedUpgradeType() {
            @Override
            public String getName() {
                return slot.category().name;
            }

            @Nullable
            @Override
            public String getDescription0(String value) {
                return line == null ? null : line.replace("{v}", value);
            }

            @Override
            public void run(float value) {
                slot.applyTotal(value);
            }
        };
    }

    final class ModifierSlot implements UpgradeSlot {

        private final UpgradeCategory category;
        private final String line;
        private final List<FloatModifiable> targets;
        private final FloatModifiable.ModifierType type;
        private final float scale;
        private final List<FloatModifiable.FloatModifier> tierModifiers = new ArrayList<>();
        private String id = "";

        private ModifierSlot(UpgradeCategory category, String line, List<FloatModifiable> targets, FloatModifiable.ModifierType type, float scale) {
            this.category = category;
            this.line = line;
            this.targets = targets;
            this.type = type;
            this.scale = scale;
        }

        @Override
        public UpgradeCategory category() {
            return category;
        }

        @Override
        public String line() {
            return line;
        }

        @Override
        public void bindTo(String id) {
            this.id = " (" + id + ")";
        }

        @Override
        public void applyTotal(float total) {
            if (tierModifiers.isEmpty()) {
                for (FloatModifiable target : targets) {
                    tierModifiers.add(target.addModifier(type, TIER_LOG + id, 0, false));
                }
            }
            tierModifiers.forEach(modifier -> modifier.setModifier(total * scale));
            targets.forEach(FloatModifiable::refresh);
        }

        @Override
        public void add(float amount) {
            targets.forEach(target -> target.addModifier(type, MASTER_LOG + id, amount * scale));
        }

        @Override
        public void multiply(float factor) {
            targets.forEach(target -> target.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, MASTER_LOG + id, factor));
        }
    }

    final class StatSlot implements UpgradeSlot {

        private final UpgradeCategory category;
        private final String line;
        private final Supplier<Float> getter;
        private final Consumer<Float> setter;
        @Nullable
        private Float base = null;

        private StatSlot(UpgradeCategory category, String line, Supplier<Float> getter, Consumer<Float> setter) {
            this.category = category;
            this.line = line;
            this.getter = getter;
            this.setter = setter;
        }

        @Override
        public UpgradeCategory category() {
            return category;
        }

        @Override
        public String line() {
            return line;
        }

        @Override
        public void applyTotal(float total) {
            if (base == null) {
                base = getter.get();
            }
            setter.accept(base + total);
        }

        @Override
        public void add(float amount) {
            setter.accept(getter.get() + amount);
        }

        @Override
        public void multiply(float factor) {
            setter.accept(getter.get() * factor);
        }
    }

}
