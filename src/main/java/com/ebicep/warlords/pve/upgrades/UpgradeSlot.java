package com.ebicep.warlords.pve.upgrades;

import com.ebicep.warlords.util.warlords.modifiablevalues.FloatModifiable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Something an upgrade tier or master upgrade can change, referenced from config by key.
 * <p>
 * Tiers call {@link #applyTotal(float, boolean)} with the running total for that tier (e.g. 15, 30, 45, 60),
 * so buying tier 2 replaces tier 1's effect rather than stacking on it.
 */
public interface UpgradeSlot {

    String TIER_LOG = "Upgrade Branch";
    String MASTER_LOG = "Master Upgrade";

    /**
     * @param targets values the modifiers are added to
     * @param unit    flat amounts are multiplied by this, e.g. 20 for seconds on a value kept in ticks. Negative also flips percents.
     */
    static UpgradeSlot modifier(List<FloatModifiable> targets, float unit) {
        return new ModifierSlot(targets, unit);
    }

    static UpgradeSlot modifier(FloatModifiable target, float unit) {
        return modifier(List.of(target), unit);
    }

    /**
     * For plain fields. The base is read when the first tier is bought, then each tier sets base + total or base * (1 + total / 100).
     * Master "stats" can't use "addPercent" on it, because a plain field doesn't keep percents apart from its value.
     */
    static UpgradeSlot stat(Supplier<Float> getter, Consumer<Float> setter) {
        return new StatSlot(getter, setter);
    }

    static UpgradeSlot intStat(Supplier<Integer> getter, Consumer<Integer> setter) {
        return stat(() -> (float) getter.get(), v -> setter.accept((int) (float) v));
    }

    /**
     * Applies the same total to several slots, e.g. two radii that always grow together.
     */
    static UpgradeSlot all(UpgradeSlot... slots) {
        return new UpgradeSlot() {
            @Override
            public void applyTotal(float total, boolean percent) {
                for (UpgradeSlot slot : slots) {
                    slot.applyTotal(total, percent);
                }
            }

            @Override
            public void add(float amount) {
                for (UpgradeSlot slot : slots) {
                    slot.add(amount);
                }
            }

            @Override
            public void addPercent(float percent) {
                for (UpgradeSlot slot : slots) {
                    slot.addPercent(percent);
                }
            }

            @Override
            public void multiply(float factor) {
                for (UpgradeSlot slot : slots) {
                    slot.multiply(factor);
                }
            }

            @Override
            public void set(float value) {
                for (UpgradeSlot slot : slots) {
                    slot.set(value);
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
     * Sets this slot's tier effect to the given total.
     *
     * @param percent whether the total is an "addPercent" or an "add"
     */
    void applyTotal(float total, boolean percent);

    /**
     * Adds a flat amount, before any percents.
     */
    void add(float amount);

    /**
     * Adds a percent that sums with the tiers' and every other percent: 30 with a 20% tier is 1.5x.
     */
    void addPercent(float percent);

    /**
     * Multiplies everything else: 2 with a 20% tier is 2.4x.
     */
    void multiply(float factor);

    /**
     * Replaces the value. For modifier slots this is the base value, so other modifiers still apply on top.
     */
    void set(float value);

    /**
     * Called once with the slot's config location (e.g. "treeA.cooldown") before it is applied,
     * so slots on the same value from different entries don't overwrite each other's modifiers.
     */
    default void bindTo(String id) {
    }

    final class ModifierSlot implements UpgradeSlot {

        private final List<FloatModifiable> targets;
        private final float unit;
        private final List<FloatModifiable.FloatModifier> tierModifiers = new ArrayList<>();
        private String id = "";

        private ModifierSlot(List<FloatModifiable> targets, float unit) {
            this.targets = targets;
            this.unit = unit;
        }

        @Override
        public void bindTo(String id) {
            this.id = " (" + id + ")";
        }

        @Override
        public void applyTotal(float total, boolean percent) {
            if (tierModifiers.isEmpty()) {
                FloatModifiable.ModifierType type = percent ? FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER : FloatModifiable.ModifierType.ADDITIVE;
                for (FloatModifiable target : targets) {
                    tierModifiers.add(target.addModifier(type, TIER_LOG + id, 0, false));
                }
            }
            float value = percent ? toMultiplier(total) : total * unit;
            tierModifiers.forEach(modifier -> modifier.setModifier(value));
            targets.forEach(FloatModifiable::refresh);
        }

        @Override
        public void add(float amount) {
            targets.forEach(target -> target.addModifier(FloatModifiable.ModifierType.ADDITIVE, MASTER_LOG + id, amount * unit));
        }

        @Override
        public void addPercent(float percent) {
            targets.forEach(target -> target.addModifier(FloatModifiable.ModifierType.ADDITIVE_MULTIPLIER, MASTER_LOG + id, toMultiplier(percent)));
        }

        @Override
        public void multiply(float factor) {
            targets.forEach(target -> target.addModifier(FloatModifiable.ModifierType.MULTIPLICATIVE_MULTIPLIER, MASTER_LOG + id, factor));
        }

        @Override
        public void set(float value) {
            targets.forEach(target -> target.setBaseValue(value * unit));
        }

        private float toMultiplier(float percent) {
            return percent * Math.signum(unit) / 100;
        }
    }

    final class StatSlot implements UpgradeSlot {

        private final Supplier<Float> getter;
        private final Consumer<Float> setter;
        @Nullable
        private Float base = null;

        private StatSlot(Supplier<Float> getter, Consumer<Float> setter) {
            this.getter = getter;
            this.setter = setter;
        }

        @Override
        public void applyTotal(float total, boolean percent) {
            if (base == null) {
                base = getter.get();
            }
            setter.accept(percent ? base * (1 + total / 100) : base + total);
        }

        @Override
        public void add(float amount) {
            setter.accept(getter.get() + amount);
        }

        @Override
        public void addPercent(float percent) {
            throw new UnsupportedOperationException("addPercent only works on modifiable values, use multiply");
        }

        @Override
        public void multiply(float factor) {
            setter.accept(getter.get() * factor);
        }

        @Override
        public void set(float value) {
            setter.accept(value);
        }
    }

}
