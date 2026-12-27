package com.pathkindled.client.armor;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import com.pathkindled.item.PathkindledItems;
import com.pathkindled.item.Relic;
import java.io.Reader;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class RelicLooks implements ICurioRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<Relic.Kind, Optional<SetArmorModel>> MODELS = new EnumMap<>(Relic.Kind.class);
    private static final String BACK = "back";

    private final Relic.Kind kind;
    private final ResourceLocation texture;

    private RelicLooks(Relic.Kind kind) {
        this.kind = kind;
        texture = Pathkindled.id("textures/models/relic/" + kind.id() + ".png");
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack,
            SlotContext slot,
            PoseStack pose,
            RenderLayerParent<T, M> parent,
            MultiBufferSource buffers,
            int light,
            float walk,
            float pace,
            float partial,
            float age,
            float yaw,
            float pitch) {
        SetArmorModel model = model(kind);
        LivingEntity wearer = slot.entity();
        if (model == null
                || !(parent.getModel() instanceof HumanoidModel<?> body)
                || kind.slot.equals(BACK) && winged(wearer)) {
            return;
        }
        model.follow(body, wearer, pace, partial, age);
        model.renderToBuffer(
                pose, buffers.getBuffer(RenderType.armorCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, -1);
    }

    private static boolean winged(LivingEntity wearer) {
        return wearer.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
    }

    static boolean cloaked(LivingEntity wearer) {
        return CuriosApi.getCuriosInventory(wearer)
                .flatMap(worn -> worn.getStacksHandler(BACK))
                .filter(slots -> {
                    for (int index = 0; index < slots.getSlots(); index++) {
                        if (slots.getStacks().getStackInSlot(index).getItem() instanceof Relic relic
                                && relic.kind.seen()
                                && index < slots.getRenders().size()
                                && slots.getRenders().get(index)) {
                            return !winged(wearer);
                        }
                    }
                    return false;
                })
                .isPresent();
    }

    private static SetArmorModel model(Relic.Kind kind) {
        return MODELS.computeIfAbsent(kind, key -> {
                    ResourceLocation file = Pathkindled.id("armor_models/relic/" + key.id() + ".json");
                    try (Reader reader =
                            Minecraft.getInstance().getResourceManager().openAsReader(file)) {
                        return Optional.of(new SetArmorModel(
                                JsonParser.parseReader(reader).getAsJsonObject(),
                                key.slot.equals(BACK) ? "tunic" : "hood"));
                    } catch (Exception exception) {
                        LOGGER.error("Could not read relic model {}", file, exception);
                        return Optional.empty();
                    }
                })
                .orElse(null);
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> Stream.of(Relic.Kind.values())
                .filter(Relic.Kind::seen)
                .forEach(kind -> CuriosRendererRegistry.register(
                        PathkindledItems.RELICS.get(kind).get(), () -> new RelicLooks(kind))));
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> MODELS.clear());
    }
}
