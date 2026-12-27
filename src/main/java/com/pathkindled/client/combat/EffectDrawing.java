package com.pathkindled.client.combat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.pathkindled.Pathkindled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.slf4j.Logger;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class EffectDrawing {
    public interface Drawing {
        void draw(PoseStack pose, MultiBufferSource buffers) throws Exception;
    }

    public enum Veil {
        DUST,
        LIGHT
    }

    private static final class Heap {
        final RenderType type;
        ByteBufferBuilder memory;
        BufferBuilder builder;
        int failures;

        Heap(RenderType type) {
            this.type = type;
        }

        VertexConsumer open() {
            if (memory == null) {
                memory = new ByteBufferBuilder(HEAP_BYTES);
            }
            return builder = new BufferBuilder(memory, type.mode(), type.format());
        }

        void draw() {
            MeshData mesh = builder.build();
            builder = null;
            if (mesh == null || failures >= MAX_FAILURES) {
                Optional.ofNullable(mesh).ifPresent(MeshData::close);
                return;
            }
            try {
                if (type.sortOnUpload()) {
                    mesh.sortQuads(memory, RenderSystem.getVertexSorting());
                }
                type.draw(mesh);
            } catch (Throwable problem) {
                restoreGraphics();
                if (++failures == 1) {
                    LOGGER.error("Could not draw {}", type, problem);
                }
            }
        }

        void drop() {
            builder = null;
            memory.close();
            memory = null;
        }
    }

    private static final class Gathered {
        private static final int SOLID = 0, UNDER = 1, BODY = 3, GLINT = 4, OVER = 5, STEPS = 7;

        private final List<Map<RenderType, Heap>> heaps = Stream.generate(
                        () -> (Map<RenderType, Heap>) new HashMap<RenderType, Heap>())
                .limit(STEPS)
                .toList();
        private final List<List<Heap>> open = Stream.generate(() -> (List<Heap>) new ArrayList<Heap>())
                .limit(STEPS)
                .toList();

        VertexConsumer heap(int step, RenderType type) {
            Heap heap = type.canConsolidateConsecutiveGeometry()
                    ? heaps.get(step).computeIfAbsent(type, Heap::new)
                    : new Heap(type);
            if (heap.builder != null) {
                return heap.builder;
            }
            open.get(step).add(heap);
            return heap.open();
        }

        boolean empty() {
            return open.stream().allMatch(List::isEmpty);
        }

        void draw() {
            for (List<Heap> step : open) {
                step.forEach(Heap::draw);
                step.clear();
            }
        }

        void drop() {
            for (List<Heap> step : open) {
                step.forEach(Heap::drop);
                step.clear();
            }
        }
    }

    private static final class Faces implements MultiBufferSource {
        private RenderType last;
        private VertexConsumer into;
        private boolean waits, body;

        MultiBufferSource begin(boolean waiting) {
            last = null;
            waits = waiting;
            body = false;
            return this;
        }

        @Override
        public VertexConsumer getBuffer(RenderType wanted) {
            if (wanted != last || !wanted.canConsolidateConsecutiveGeometry()) {
                Veil veil = VEILS.get(wanted);
                boolean glint = wanted.format() == DefaultVertexFormat.POSITION_TEX,
                        clear = veil != null || glint || wanted.sortOnUpload();
                int step = veil != null
                        ? (body ? Gathered.OVER : Gathered.UNDER) + veil.ordinal()
                        : glint ? Gathered.GLINT : clear ? Gathered.BODY : Gathered.SOLID;
                body |= step == Gathered.BODY;
                into = (clear && waits ? LATER : NOW).heap(step, wanted);
                last = wanted;
            }
            return into;
        }
    }

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_FAILURES = 5;
    private static final int HEAP_BYTES = 1 << 14;
    public static final double OVER_HEAD = 1.5;
    private static final Map<RenderType, Veil> VEILS = new IdentityHashMap<>();
    private static final Gathered NOW = new Gathered(), LATER = new Gathered();
    private static final Faces FACES = new Faces();
    private static boolean entities;

    private final String name;
    private int failures;

    public EffectDrawing(String name) {
        this.name = name;
    }

    public static RenderType veil(Veil veil, RenderType type) {
        VEILS.put(type, veil);
        return type;
    }

    public boolean off() {
        return failures >= MAX_FAILURES;
    }

    public boolean draw(PoseStack shared, Vec3 at, Drawing drawing) {
        if (off()) {
            return false;
        }
        try {
            drawing.draw(copy(shared), FACES.begin(!throughSurface(at)));
            if (entities) {
                NOW.draw();
            }
            return true;
        } catch (Throwable problem) {
            NOW.drop();
            LATER.drop();
            restoreGraphics();
            failed(problem);
            return false;
        }
    }

    private static boolean throughSurface(Vec3 at) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null
                && minecraft
                                .level
                                .getFluidState(BlockPos.containing(at.x, at.y + OVER_HEAD, at.z))
                                .isEmpty()
                        != minecraft
                                .level
                                .getFluidState(BlockPos.containing(
                                        minecraft.gameRenderer.getMainCamera().getPosition()))
                                .isEmpty();
    }

    // Asking the buffer source does not work: once a shader pack was loaded, Iris wraps it for every entity.
    static boolean onScreen() {
        return entities && !ShaderPacks.isShadowPass();
    }

    public static boolean inWorld(Entity drawn, MultiBufferSource buffers) {
        return onScreen()
                && !(buffers instanceof OutlineBufferSource)
                && !Minecraft.getInstance().shouldEntityAppearGlowing(drawn);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            NOW.drop();
            LATER.drop();
            entities = true;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            entities = false;
        } else if (event.getStage()
                == (Minecraft.useShaderTransparency()
                        ? RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS
                        : RenderLevelStageEvent.Stage.AFTER_WEATHER)) {
            if (LATER.empty()) {
                return;
            }
            // rain is drawn without depth writes and the render types do not turn them back on
            RenderSystem.depthMask(true);
            LATER.draw();
            RenderSystem.depthMask(event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScenesDone(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            NOW.draw();
        }
    }

    void failed(Throwable problem) {
        failures++;
        if (failures == 1 || off()) {
            LOGGER.error("Could not draw {}{}", name, off() ? ", disabled until the next start" : "", problem);
        }
    }

    public static PoseStack copy(PoseStack shared) {
        PoseStack own = new PoseStack();
        own.last().pose().set(shared.last().pose());
        own.last().normal().set(shared.last().normal());
        return own;
    }

    static float nearFade(double distance, double hidden, double full) {
        return (float) Mth.smoothstep(Mth.clamp((distance - hidden) / (full - hidden), 0.0, 1.0));
    }

    private static void restoreGraphics() {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.enableCull();
        RenderSystem.disablePolygonOffset();
        RenderSystem.disableColorLogicOp();
    }

    // A new object for every request, the game refuses to join a consumer with itself.
    public static MultiBufferSource surfaces(Function<RenderType, VertexConsumer> surface) {
        return type -> isSurface(type) ? surface.apply(type) : new NullVertices();
    }

    static boolean isSurface(RenderType type) {
        return type.mode() == VertexFormat.Mode.QUADS
                && (type.format() == DefaultVertexFormat.NEW_ENTITY || type.format() == DefaultVertexFormat.BLOCK);
    }
}
