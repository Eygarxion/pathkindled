package com.pathkindled.race;

import java.util.Arrays;
import net.minecraft.world.item.ItemStack;

public final class RaceState {
    public float wings = RaceTraits.WINGS;
    public boolean tired;
    public float flutter;
    public int aloft;
    int burnt = -10000;
    int wrath = -10000, veil = -10000;
    float exhaustion = -1.0F;
    final ItemStack[] carried = new ItemStack[6];
    final int[] wear = new int[6];

    public RaceState() {
        Arrays.fill(carried, ItemStack.EMPTY);
    }
}
