package com.ebicep.warlords.database.repositories.config;

import org.bson.Document;

import java.util.List;

public class WeaponsConfig implements ConfigManager.Config {

    public static final List<String> NAMESPACES = List.of("pve");

    public Document weaponsConfig;
    /**
     * Incremented on every load so weapons know to re-read values they cached
     */
    private int version = 0;

    @Override
    public String getName() {
        return "WEAPONS";
    }

    @Override
    public void load(Document doc) {
        this.weaponsConfig = doc;
        this.version++;
    }

    @Override
    public Document getConfigDocument() {
        return this.weaponsConfig;
    }

    public int getVersion() {
        return version;
    }

}
