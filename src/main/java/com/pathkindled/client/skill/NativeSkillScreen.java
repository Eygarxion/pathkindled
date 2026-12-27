package com.pathkindled.client.skill;

import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.KeyIcons;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.puffish.skillsmod.client.data.ClientSkillScreenData;
import net.puffish.skillsmod.client.gui.SkillsScreen;
import org.slf4j.Logger;

// The trees are mirrored as Pufferfish categories, but nothing can be bought in that screen. The mirrors are
// hidden there and a button leads to the real tree.
@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class NativeSkillScreen {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static Field screenData;
    private static boolean broken;

    private NativeSkillScreen() {}

    static boolean mirror(ResourceLocation category) {
        return category.getNamespace().equals(Pathkindled.MOD_ID);
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        if (broken || !(event.getNewScreen() instanceof SkillsScreen screen)) {
            return;
        }
        try {
            if (screenData == null) {
                screenData = SkillsScreen.class.getDeclaredField("data");
                screenData.setAccessible(true);
            }
            ClientSkillScreenData data = (ClientSkillScreenData) screenData.get(screen);
            List<ResourceLocation> ours = data.streamCategories()
                    .map(category -> category.getConfig().id())
                    .filter(NativeSkillScreen::mirror)
                    .toList();
            if (ours.size() == data.getCategoriesCount()) {
                event.setNewScreen(new SkillTreeScreen());
                return;
            }
            // only the view of this client, points and rewards on the server stay
            ours.forEach(data::removeCategory);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError problem) {
            broken = true;
            LOGGER.error("Could not hide the Pathkindled trees in Pufferfish's skill screen", problem);
        }
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof SkillsScreen)) {
            return;
        }
        Component label =
                Component.translatable("screen.pathkindled.skills.open_from_native", KeyIcons.of(SkillKeys.OPEN_TREE));
        int width = Math.min(220, Minecraft.getInstance().font.width(label) + 16);
        event.addListener(
                Button.builder(label, button -> Minecraft.getInstance().setScreen(new SkillTreeScreen()))
                        .bounds(4, 4, width, 20)
                        .build());
    }
}
