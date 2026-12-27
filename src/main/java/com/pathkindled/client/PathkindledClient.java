package com.pathkindled.client;

import com.pathkindled.Pathkindled;
import com.pathkindled.client.skill.ResetConfirmation;
import com.pathkindled.item.ResetItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Pathkindled.MOD_ID, dist = Dist.CLIENT)
public final class PathkindledClient {
    public PathkindledClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientSettings.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, (IConfigScreenFactory)
                (mod, parent) -> new ConfigurationScreen(mod, parent, SettingsScreen::new));
        container.getEventBus().register(ClientSettings.class);
        ResetItem.confirmation = ResetConfirmation::open;
    }
}
