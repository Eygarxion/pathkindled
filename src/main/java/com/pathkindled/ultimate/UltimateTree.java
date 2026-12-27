package com.pathkindled.ultimate;

public final class UltimateTree {
    public static final int NODES = 14, POINTS = 10;
    public static final int FIRST_WONDER = 12, SECOND_WONDER = 13;

    public enum State {
        TAKEN,
        OPEN,
        LOCKED,
        CLOSED
    }

    private static final int[][][] NEEDS = {
        {},
        {{0}},
        {{1}},
        {{1}},
        {{2, 3}},
        {{0}},
        {{5}},
        {{5}},
        {{6, 7}},
        {{0}},
        {{0}},
        {{9, 10}},
        {{4}, {8}, {11}},
        {{4}, {8}, {11}}
    };
    private static final int[] RIVALS = {-1, -1, 3, 2, -1, -1, 7, 6, -1, 10, 9, -1, 13, 12};

    private UltimateTree() {}

    public static boolean has(int taken, int node) {
        return (taken & 1 << node) != 0;
    }

    public static int rival(int node) {
        return RIVALS[node];
    }

    public static int[][] needs(int node) {
        return NEEDS[node];
    }

    private static boolean stands(int taken, int node) {
        for (int[] group : NEEDS[node]) {
            boolean any = false;
            for (int one : group) {
                any |= has(taken, one);
            }
            if (!any) {
                return false;
            }
        }
        return true;
    }

    public static State state(int taken, int node) {
        return has(taken, node)
                ? State.TAKEN
                : RIVALS[node] >= 0 && has(taken, RIVALS[node])
                        ? State.CLOSED
                        : stands(taken, node) ? State.OPEN : State.LOCKED;
    }

    public static boolean canTake(int taken, int level, int node) {
        return node >= 0
                && node < NODES
                && Integer.bitCount(taken) < Math.min(POINTS, level)
                && state(taken, node) == State.OPEN;
    }

    public static boolean canGiveBack(int taken, int node) {
        if (node < 0 || node >= NODES || !has(taken, node)) {
            return false;
        }
        int left = taken & ~(1 << node);
        for (int other = 0; other < NODES; other++) {
            if (has(left, other) && !stands(left, other)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isSound(int taken, int level) {
        if ((taken & ~((1 << NODES) - 1)) != 0 || Integer.bitCount(taken) > Math.min(POINTS, level)) {
            return false;
        }
        for (int node = 0; node < NODES; node++) {
            if (has(taken, node) && (!stands(taken, node) || RIVALS[node] >= 0 && has(taken, RIVALS[node]))) {
                return false;
            }
        }
        return true;
    }
}
