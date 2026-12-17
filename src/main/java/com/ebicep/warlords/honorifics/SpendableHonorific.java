package com.ebicep.warlords.honorifics;

import com.ebicep.warlords.database.repositories.player.pojos.general.DatabasePlayer;
import com.ebicep.warlords.pve.Spendable;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.inventory.ItemStack;

public record SpendableHonorific(Honorific honorific) implements Spendable {

    @Override
    public String getName() {
        return honorific.getDisplayName() + " Honorific";
    }

    @Override
    public TextColor getTextColor() {
        return NamedTextColor.AQUA;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(honorific.getIcon());
    }

    @Override
    public void addToPlayer(DatabasePlayer databasePlayer, long amount) {
        if (amount > 0) {
            databasePlayer.getHonorifics().unlock(honorific);
        }
    }

    @Override
    public Long getFromPlayer(DatabasePlayer databasePlayer) {
        return isUnlocked(databasePlayer) ? 1L : 0L;
    }

    public boolean isUnlocked(DatabasePlayer databasePlayer) {
        return databasePlayer.getHonorifics().isUnlocked(honorific);
    }

}
