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
    static UpgradeTypes.NamedUpgradeType asUpgradeType(UpgradeSlot slot, @Nullable String line) {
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

            @Nullable
            @Override
            public String getDescription(double value) {
                return getDescription0(NumberFormat.formatOptionalHundredths(value));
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
