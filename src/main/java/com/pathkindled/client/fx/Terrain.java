package com.pathkindled.client.fx;

import com.pathkindled.client.combat.EffectDrawing;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Terrain {
    private static final int UP = 2, DOWN = 4;
    private static final double WALL = 1.3;
    private static final double COVER = 0.25;
    private static final double FOOTHOLD = 0.29;
    private final ClientLevel level;
    private final double base;
    private final Long2FloatOpenHashMap heights = new Long2FloatOpenHashMap();

    Terrain(ClientLevel level, double base) {
        this.level = level;
        this.base = base;
        heights.defaultReturnValue(Float.MAX_VALUE);
    }

    public static double lift(ClientLevel level, Vec3 at) {
        float height = new Terrain(level, at.y).height(at.x, at.z);
        return Float.isNaN(height) ? 0.0 : Math.max(0.0, height);
    }

    public static double drop(ClientLevel level, Vec3 at) {
        Terrain terrain = new Terrain(level, at.y);
        float highest = Float.NEGATIVE_INFINITY;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                float height = terrain.height(at.x + x * FOOTHOLD, at.z + z * FOOTHOLD);
                if (height > highest) {
                    highest = height;
                }
            }
        }
        return Float.isInfinite(highest) ? 0.0 : Math.max(0.0, -highest);
    }

    double base() {
        return base;
    }

    float height(double x, double z) {
        int blockX = Mth.floor(x), blockZ = Mth.floor(z);
        long key = BlockPos.asLong(blockX, 0, blockZ);
        float known = heights.get(key);
        if (known != Float.MAX_VALUE) {
            return known;
        }
        float found = Float.NaN;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int top = Mth.floor(base + 0.01) + UP;
        boolean under = !level.getFluidState(at.set(blockX, top + 1, blockZ)).isEmpty();
        for (int y = top; y >= top - UP - DOWN; y--) {
            BlockState state = level.getBlockState(at.set(blockX, y, blockZ));
            FluidState fluid = state.getFluidState();
            double dry = solid(state, at), wet = under || fluid.isEmpty() ? 0.0 : fluid.getHeight(level, at);
            if (wet > dry && y + wet - base <= EffectDrawing.OVER_HEAD) {
                found = (float) (y + wet - base);
                break;
            }
            if (dry > 0.0) {
                found = y + dry - base > WALL ? Float.NaN : (float) (y + dry - base);
                break;
            }
            under = !fluid.isEmpty();
        }
        heights.put(key, found);
        return found;
    }

    private double solid(BlockState state, BlockPos at) {
        VoxelShape holds = state.getCollisionShape(level, at), looks = state.getShape(level, at);
        double held = covers(holds) ? holds.max(Direction.Axis.Y) : 0.0,
                seen = covers(looks) ? looks.max(Direction.Axis.Y) : 0.0;
        return held > 0.0 || seen <= COVER || holds.isEmpty() && state.canOcclude() ? Math.max(held, seen) : 0.0;
    }

    private static boolean covers(VoxelShape shape) {
        return !shape.isEmpty()
                && shape.min(Direction.Axis.X) < 0.1
                && shape.max(Direction.Axis.X) > 0.9
                && shape.min(Direction.Axis.Z) < 0.1
                && shape.max(Direction.Axis.Z) > 0.9;
    }

    BlockState block(double x, double z) {
        float height = height(x, z);
        return Float.isNaN(height) ? null : level.getBlockState(BlockPos.containing(x, base + height - 0.05, z));
    }

    ClientLevel level() {
        return level;
    }
}
