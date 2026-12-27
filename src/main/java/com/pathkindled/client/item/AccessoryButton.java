package com.pathkindled.client.item;

import com.mojang.blaze3d.platform.InputConstants;
import com.pathkindled.Pathkindled;
import com.pathkindled.client.skill.SkillKeys;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.client.ICuriosScreen;
import top.theillusivec4.curios.common.network.client.CPacketOpenCurios;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class AccessoryButton extends ImageButton {
    private static final int SIZE = 12;
    private static final int LEFT = 62, TOP = 9;
    private static final WidgetSprites PICTURES =
            new WidgetSprites(Pathkindled.id("accessories"), Pathkindled.id("accessories_highlighted"));

    private final AbstractContainerScreen<?> screen;

    private AccessoryButton(AbstractContainerScreen<?> screen, AbstractButton curios) {
        super(
                screen.getGuiLeft() + LEFT,
                screen.getGuiTop() + TOP,
                SIZE,
                SIZE,
                PICTURES,
                button -> {
                    if (curios != null) {
                        curios.onPress();
                    } else {
                        open();
                    }
                },
                Component.translatable("screen.pathkindled.accessories"));
        this.screen = screen;
        setTooltip(Tooltip.create(getMessage()));
    }

    private static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            ItemStack carried = minecraft.player.containerMenu.getCarried();
            minecraft.player.containerMenu.setCarried(ItemStack.EMPTY);
            PacketDistributor.sendToServer(new CPacketOpenCurios(carried));
        }
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        setPosition(screen.getGuiLeft() + LEFT, screen.getGuiTop() + TOP);
        super.renderWidget(graphics, mouseX, mouseY, partial);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof ICuriosScreen)
                || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)) {
            return;
        }
        AbstractButton curios = null;
        for (GuiEventListener one : event.getListenersList()) {
            if (one instanceof AbstractButton button
                    && button.getClass().getSimpleName().equals("CuriosButton")) {
                curios = button;
            }
        }
        if (curios != null) {
            event.removeListener(curios);
        }
        if (curios != null || event.getScreen() instanceof InventoryScreen) {
            event.addListener(new AccessoryButton(screen, curios));
        }
    }

    @EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
    static final class Keys {
        private Keys() {}

        // Curios opens with G by default, which is the key of the first ability.
        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                KeyMapping[] all = Minecraft.getInstance().options.keyMappings;
                Stream.of(all)
                        .filter(key -> key.getName().equals("key.curios.open.desc")
                                && key.isDefault()
                                && SkillKeys.uses(key.getKey()))
                        .forEach(key -> {
                            key.setKey(InputConstants.UNKNOWN);
                            KeyMapping.resetMapping();
                        });
            });
        }
    }
}
