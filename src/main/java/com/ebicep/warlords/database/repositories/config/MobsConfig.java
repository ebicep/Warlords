package com.ebicep.warlords.database.repositories.config;

import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.util.chat.ChatUtils;
import org.bson.Document;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MobsConfig implements ConfigManager.Config {

    public Document mobsConfig;

    @Override
    public String getName() {
        return "MOBS";
    }

    @Override
    public void load(Document doc) {
        this.mobsConfig = doc;
        readMobConfig(doc);
        validateMobConfig();
    }

    @Override
    public Document getConfigDocument() {
        return this.mobsConfig;
    }

    private void readMobConfig(Document document) {
        for (Map.Entry<String, Object> entry : addMissing(document, BundledConfigs.get(getName())).entrySet()) {
            String mobEnumName = entry.getKey();
            Document mobConfig = (Document) entry.getValue();
            try {
                Mob mob = Mob.valueOf(mobEnumName);
                mob.name = mobConfig.getString("name");
                Number maxHealthNum = mobConfig.get("maxHealth", Number.class);
                mob.maxHealth = maxHealthNum != null ? maxHealthNum.intValue() : 0;
                Number walkSpeedNum = mobConfig.get("walkSpeed", Number.class);
                mob.walkSpeed = walkSpeedNum != null ? walkSpeedNum.floatValue() : 0f;
                Number drNum = mobConfig.get("damageResistance", Number.class);
                mob.damageResistance = drNum != null ? drNum.floatValue() : 0f;
                Number minMeleeNum = mobConfig.get("minMeleeDamage", Number.class);
                mob.minMeleeDamage = minMeleeNum != null ? minMeleeNum.floatValue() : 0f;
                Number maxMeleeNum = mobConfig.get("maxMeleeDamage", Number.class);
                mob.maxMeleeDamage = maxMeleeNum != null ? maxMeleeNum.floatValue() : 0f;
                // optional, most mobs use the defaults
                Number critChanceNum = mobConfig.get("meleeCritChance", Number.class);
                mob.meleeCritChance = critChanceNum != null ? critChanceNum.floatValue() : Mob.DEFAULT_MELEE_CRIT_CHANCE;
                Number critMultiplierNum = mobConfig.get("meleeCritMultiplier", Number.class);
                mob.meleeCritMultiplier = critMultiplierNum != null ? critMultiplierNum.floatValue() : Mob.DEFAULT_MELEE_CRIT_MULTIPLIER;
                String description = mobConfig.getString("description");
                mob.description = description != null ? description : "";
            } catch (IllegalArgumentException | NullPointerException e) {
                ChatUtils.MessageType.CONFIG.sendErrorMessage("Mob " + mobEnumName + " does not exist!");
            } catch (Exception e) {
                ChatUtils.MessageType.CONFIG.sendErrorMessage("Problem loading mob " + mobEnumName);
                ChatUtils.MessageType.CONFIG.sendErrorMessage(e);
            }
        }
    }

    /**
     * @return every mob, with the mobs and fields that are missing taken from the bundled config
     */
    private static Document addMissing(Document config, @Nullable Document bundled) {
        Document mobs = new Document(config.get("pve", new Document()));
        if (bundled != null) {
            bundled.get("pve", Document.class).forEach((name, bundledMob) -> {
                Document loadedMob = mobs.get(name, new Document());
                Document mob = new Document((Document) bundledMob);
                mob.putAll(loadedMob);
                if (mob.size() > loadedMob.size()) {
                    ChatUtils.MessageType.CONFIG.sendErrorMessage("Mob " + name + " is missing values, using the bundled ones");
                }
                mobs.put(name, mob);
            });
        }
        return mobs;
    }

    public void validateMobConfig() {
        List<Mob> missingMob = new ArrayList<>();
        for (Mob mob : Mob.VALUES) {
            if (mob.name == null) {
                missingMob.add(mob);
            }
        }
        if (missingMob.isEmpty()) {
            return;
        }
        ChatUtils.MessageType.CONFIG.sendErrorMessage("Missing Mobs: " + missingMob.stream().map(Mob::name).collect(Collectors.joining(", ")));
    }

}
