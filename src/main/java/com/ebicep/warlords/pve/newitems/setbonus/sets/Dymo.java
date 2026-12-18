package com.ebicep.warlords.pve.newitems.setbonus.sets;

import com.ebicep.warlords.events.player.ingame.pve.WarlordsCoinSummaryEvent;
import com.ebicep.warlords.player.ingame.WarlordsPlayer;
import com.ebicep.warlords.pve.newitems.setbonus.BaseSet;
import com.ebicep.warlords.pve.newitems.setbonus.SetBonus;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.List;

public class Dymo extends BaseSet {

    private int coinGainIncreasePercent;

    @Override
    public void init() {
        super.init();
        this.coinGainIncreasePercent = getValue("coinGainIncreasePercent", int.class);
    }

    @Override
    public String getConfigFieldName() {
        return "dymo";
    }

    @Override
    public Bonus create() {
        return new Bonus();
    }

    @Override
    public List<Object> getVariables() {
        return List.of(coinGainIncreasePercent);
    }

    public class Bonus implements SetBonus.Bonus {

        @Override
        public void apply(WarlordsPlayer warlordsPlayer) {
            warlordsPlayer.getGame().registerEvents(new Listener() {
                @EventHandler
                public void onCoinSummary(WarlordsCoinSummaryEvent event) {
                    if (event.getWarlordsEntity().equals(warlordsPlayer)) {
                        event.getCurrencyToAdd().replaceAll((source, coins) -> Math.round(coins * (1 + coinGainIncreasePercent / 100d)));
                    }
                }
            });
        }

    }

}
