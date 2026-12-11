package com.ebicep.warlords.abilities.internal;

import com.ebicep.warlords.events.player.ingame.WarlordsAddCooldownEvent;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.cooldowns.AbstractCooldown;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownFilter;
import com.ebicep.warlords.player.ingame.cooldowns.CooldownManager;
import com.ebicep.warlords.player.ingame.cooldowns.cooldowns.RegularCooldown;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import javax.annotation.Nullable;
import java.util.function.Consumer;

public class Shield implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    private void onAddCooldown(WarlordsAddCooldownEvent event) {
        WarlordsEntity warlordsEntity = event.getWarlordsEntity();
        AbstractCooldown<?> cooldown = event.getAbstractCooldown();
        if (!(cooldown.getCooldownObject() instanceof Shield shield)) {
            return;
        }
        Consumer<CooldownManager> oldRemoveForce = cooldown.getOnRemoveForce();
        cooldown.setOnRemoveForce(cooldownManager -> {
            oldRemoveForce.accept(cooldownManager);
            if (new CooldownFilter<>(cooldownManager, RegularCooldown.class).filterCooldownClass(Shield.class).stream().count() == 1) {
                warlordsEntity.giveAbsorption(0);
            } else {
                updateAbsorption(warlordsEntity);
            }
        });
        double totalShieldHealth = new CooldownFilter<>(warlordsEntity, RegularCooldown.class)
                .filterCooldownClassAndMapToObjectsOfClass(Shield.class)
                .mapToDouble(Shield::getShieldHealth)
                .sum();
        totalShieldHealth += shield.getShieldHealth();
        giveScaledAbsorption(warlordsEntity, totalShieldHealth);
    }

    private static final double MAX_ABSORPTION = 40;

    private static void giveScaledAbsorption(WarlordsEntity warlordsEntity, double totalShieldHealth) {
        warlordsEntity.giveAbsorption(Math.min(MAX_ABSORPTION, totalShieldHealth / warlordsEntity.getMaxHealth() * 40));
    }

    private String name;
    private float maxShieldHealth;
    private float shieldHealth;
    private boolean clampHealthAtZero;
    @Nullable
    private Runnable onHealthChanged;

    public Shield() {
    }

    public Shield(String name, float maxShieldHealth) {
        this.name = name;
        this.maxShieldHealth = maxShieldHealth;
        this.shieldHealth = maxShieldHealth;
    }

    public static void updateAbsorption(WarlordsEntity warlordsEntity) {
        double totalShieldHealth = new CooldownFilter<>(warlordsEntity, RegularCooldown.class)
                .filter(RegularCooldown::hasTicksLeft)
                .filterCooldownClassAndMapToObjectsOfClass(Shield.class)
                .mapToDouble(Shield::getShieldHealth)
                .sum();
        giveScaledAbsorption(warlordsEntity, totalShieldHealth);
    }

    public void setOnHealthChanged(@Nullable Runnable onHealthChanged) {
        this.onHealthChanged = onHealthChanged;
    }

    public float getShieldHealth() {
        return shieldHealth;
    }

    public void setClampHealthAtZero(boolean clampHealthAtZero) {
        this.clampHealthAtZero = clampHealthAtZero;
        if (clampHealthAtZero && shieldHealth < 0) {
            setShieldHealth(0);
        }
    }

    public void setShieldHealth(float shieldHealth) {
        int before = (int) this.shieldHealth;
        if (clampHealthAtZero && shieldHealth < 0) {
            shieldHealth = 0;
        }
        this.shieldHealth = shieldHealth;
        notifyIfDisplayChanged(before);
    }

    public float getMaxShieldHealth() {
        return maxShieldHealth;
    }

    public void setMaxShieldHealth(float maxShieldHealth) {
        this.maxShieldHealth = maxShieldHealth;
    }

    public String getName() {
        return name;
    }

    public void addShieldHealth(float damage) {
        int before = (int) this.shieldHealth;
        shieldHealth += damage;
        if (shieldHealth > maxShieldHealth) {
            shieldHealth = maxShieldHealth;
        }
        if (clampHealthAtZero && shieldHealth < 0) {
            shieldHealth = 0;
        }
        notifyIfDisplayChanged(before);
    }

    private void notifyIfDisplayChanged(int beforeDisplayed) {
        if (onHealthChanged != null && (int) shieldHealth != beforeDisplayed) {
            onHealthChanged.run();
        }
    }

    public boolean isBroken() {
        return shieldHealth < 0;
    }

}
