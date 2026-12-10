package com.ebicep.customentities.npc.traits;

import com.ebicep.customentities.npc.HasNPCLabelHologram;
import com.ebicep.customentities.npc.NPCLabelHologram;
import com.ebicep.customentities.npc.WarlordsTrait;
import com.ebicep.warlords.pve.journal.DiscoveryJournalMenu;
import com.ebicep.warlords.util.bukkit.ComponentBuilder;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;

public class DiscoveryGuideTrait extends WarlordsTrait implements HasNPCLabelHologram {

    private final NPCLabelHologram labelHologram = new NPCLabelHologram("lobby-discovery-guide");

    public DiscoveryGuideTrait() {
        super("DiscoveryGuideTrait");
    }

    @Override
    public NPCLabelHologram getLabelHologram() {
        return labelHologram;
    }

    @Override
    public void onSpawn() {
        labelHologram.update(
                npc,
                ComponentBuilder.create("Discovery Guide", NamedTextColor.AQUA).build()
        );
    }

    @Override
    public void rightClick(NPCRightClickEvent event) {
        DiscoveryJournalMenu.open(event.getClicker());
    }

}
