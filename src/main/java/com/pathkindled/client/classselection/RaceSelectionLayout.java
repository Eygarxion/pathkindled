package com.pathkindled.client.classselection;

public record RaceSelectionLayout(
        float backgroundU,
        float backgroundV,
        int backgroundRegionWidth,
        int backgroundRegionHeight,
        float backgroundScale,
        float guiScale,
        int anchorX,
        int anchorY,
        float figure,
        float unit,
        float titleScale,
        float subtitleScale,
        float nameScale,
        float textScale,
        float buttonScale,
        float motePixel,
        int centerX,
        int titleY,
        int ornamentY,
        int ornamentHalfWidth,
        int subtitleY,
        int panelRight,
        int panelTop,
        int panelBottom,
        int panelLeast,
        int panelMost,
        int panelHeight,
        int panelInset,
        int buttonHeight,
        int slotSize,
        int slotSpacing,
        int slotY,
        int labelY,
        boolean compactLabels)
        implements SelectionLayout {

    public static final int BACKGROUND_WIDTH = 1672, BACKGROUND_HEIGHT = 941;
    private static final float PLACE_U = 815.0F, PLACE_V = 604.0F;
    private static final float VERTICAL_FOCUS = 0.47F;
    private static final int SLOTS = 12;
    private static final float FIGURE = 0.01105F;

    public static RaceSelectionLayout compute(int width, int height, double guiScale, int maxLabelWidth) {
        float windowAspect = (float) width / height, imageAspect = (float) BACKGROUND_WIDTH / BACKGROUND_HEIGHT;
        float visibleX = Math.min(1.0F, windowAspect / imageAspect),
                visibleY = Math.min(1.0F, imageAspect / windowAspect);
        float left = clamp(PLACE_U / BACKGROUND_WIDTH - visibleX / 2.0F, 0.0F, 1.0F - visibleX);
        float top = clamp(
                Math.max(VERTICAL_FOCUS - visibleY / 2.0F, PLACE_V / BACKGROUND_HEIGHT - 0.68F * visibleY),
                0.0F,
                1.0F - visibleY);
        int anchorX = Math.round((PLACE_U / BACKGROUND_WIDTH - left) / visibleX * width);
        int anchorY = Math.round((PLACE_V / BACKGROUND_HEIGHT - top) / visibleY * height);

        float unit = Math.min(height / 270.0F, width / 440.0F);
        float text = snap(0.6F * unit, guiScale);
        int margin = Math.round(5 * unit);

        int available = (width - 2 * margin) / SLOTS;
        int spacing = Math.min(Math.round(0.1403F * height), available);
        int slot = Math.round(Math.min(0.115F * height, 0.84F * spacing));
        int slotY = Math.round(0.801F * height), panelBottom = Math.round(0.773F * height);
        return new RaceSelectionLayout(
                left * BACKGROUND_WIDTH,
                top * BACKGROUND_HEIGHT,
                Math.round(visibleX * BACKGROUND_WIDTH),
                Math.round(visibleY * BACKGROUND_HEIGHT),
                height / (visibleY * BACKGROUND_HEIGHT),
                (float) guiScale,
                anchorX,
                anchorY,
                FIGURE * height,
                unit,
                snap(2.25F * unit, guiScale),
                snap(1.15F * unit, guiScale),
                snap(1.15F * unit, guiScale),
                text,
                snap(0.88F * unit, guiScale),
                snap(0.5F * unit, guiScale),
                width / 2,
                Math.round(0.060F * height),
                Math.round(0.112F * height),
                Math.round(Math.min(0.16F * width, 78 * unit)),
                Math.round(0.148F * height),
                width - margin,
                Math.round(0.055F * height),
                panelBottom,
                Math.round(0.351F * height),
                Math.round(0.32F * width),
                Math.round(0.586F * height),
                Math.round(5.2F * unit),
                Math.round(15.5F * unit),
                slot,
                spacing,
                slotY,
                slotY + slot + Math.round(5 * unit),
                maxLabelWidth * text > spacing - 2);
    }

    public float unitOf(float tall) {
        return figure * (float) Math.pow(34.0 / tall, 0.42);
    }

    public float screenX(float backgroundX) {
        return (backgroundX - backgroundU) * backgroundScale;
    }

    public float screenY(float backgroundY) {
        return (backgroundY - backgroundV) * backgroundScale;
    }

    @Override
    public float texelSize(float maxSize, int textureSize) {
        return (float) (Math.max(1.0, Math.floor(maxSize * guiScale / textureSize)) / guiScale);
    }

    public int slotX(int index) {
        return Math.round(centerX + (index - (SLOTS - 1) / 2.0F) * slotSpacing - slotSize / 2.0F);
    }

    private static float snap(float scale, double guiScale) {
        return (float) (Math.max(1L, Math.round(scale * guiScale)) / guiScale);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
