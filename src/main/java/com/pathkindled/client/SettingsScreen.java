package com.pathkindled.client;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen.ConfigurationSectionScreen;

final class SettingsScreen extends ConfigurationSectionScreen {
    SettingsScreen(Screen parent, ModConfig.Type type, ModConfig config, Component title) {
        super(
                parent,
                type,
                config,
                title,
                (context, key, element) -> key.equals(ClientSettings.HIDDEN) ? null : element);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected Element createSection(String key, UnmodifiableConfig specs, UnmodifiableConfig values) {
        if (key.equals(ClientSettings.GRAPHICS)) {
            sectionCache.computeIfAbsent(
                    key,
                    name -> new GraphicsSection(
                            context,
                            this,
                            specs.valueMap(),
                            name,
                            values.entrySet(),
                            Component.translatable(getTranslationKey(name))));
        }
        return super.createSection(key, specs, values);
    }

    private static final class GraphicsSection extends ConfigurationSectionScreen {
        private boolean stale;

        GraphicsSection(
                Context above,
                Screen parent,
                Map<String, Object> specs,
                String key,
                Set<? extends UnmodifiableConfig.Entry> values,
                Component title) {
            super(above, parent, specs, key, values, title);
        }

        @Override
        protected void onChanged(String key) {
            super.onChanged(key);
            stale |= key.equals(ClientSettings.PROFILE_KEY)
                    ? ClientSettings.profileChosen()
                    : ClientSettings.settingChanged();
            ClientSettings.followProfile();
        }

        @Override
        public void tick() {
            super.tick();
            if (stale && !isDragging()) {
                stale = false;
                rebuild();
            }
        }
    }
}
