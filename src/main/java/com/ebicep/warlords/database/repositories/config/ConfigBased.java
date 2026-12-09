package com.ebicep.warlords.database.repositories.config;

import com.ebicep.warlords.util.bukkit.WordWrap;
import com.ebicep.warlords.util.chat.DescriptionBuilder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;

import java.util.List;
import java.util.Map;

public interface ConfigBased {

    default <T> T getValue(String fieldName, Class<T> clazz) {
        return getConfig().getValue(getConfigNamespaces(), getPrefix() + getConfigFieldName() + "." + fieldName, clazz);
    }

    ConfigManager.Config getConfig();

    List<String> getConfigNamespaces();

    default String getPrefix() {
        return "";
    }

    String getConfigFieldName();

    default <T> T getValue(String fieldName, Class<T> clazz, boolean optionalField) {
        return getConfig().getValue(getConfigNamespaces(), getPrefix() + getConfigFieldName() + "." + fieldName, clazz, optionalField);
    }

    default <T> List<T> getListValue(String fieldName, Class<T> clazz) {
        return getConfig().getListValue(getConfigNamespaces(), getPrefix() + getConfigFieldName() + "." + fieldName, clazz);
    }

    default <T> List<T> getListValue(String fieldName, Class<T> clazz, boolean optionalField) {
        return getConfig().getListValue(getConfigNamespaces(), getPrefix() + getConfigFieldName() + "." + fieldName, clazz, optionalField);
    }

    default <T> Map<String, T> getMapValue(String fieldName, Class<T> clazz) {
        return getConfig().getMapValue(getConfigNamespaces(), getPrefix() + getConfigFieldName() + "." + fieldName, clazz);
    }

    default <T> Map<String, T> getMapValue(String fieldName, Class<T> clazz, boolean optionalField) {
        return getConfig().getMapValue(getConfigNamespaces(), getPrefix() + getConfigFieldName() + "." + fieldName, clazz, optionalField);
    }

    interface ConfigDescription extends ConfigBased {

        default List<Component> getDescriptionLore() {
            return WordWrap.wrap(getDescription(), getMaxDescriptionWidth());
        }

        default TextComponent getDescription() {
            return getTextDescription();
        }

        default int getMaxDescriptionWidth() {
            return 150;
        }

        default TextComponent getTextDescription() {
            String template = getConfig().getValue(getConfigNamespaces(), getPrefix() + getConfigFieldName() + ".description", String.class);
            return DescriptionBuilder.fromTemplate(template, getVariables());
        }

        List<Object> getVariables();

    }

}
