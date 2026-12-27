package com.pathkindled.client.classselection;

public record ClassSelectionLayout(
        float backgroundU,
        float backgroundV,
        int backgroundRegionWidth,
        int backgroundRegionHeight,
        float backgroundScale,
        float guiScale,
        int characterAnchorX,
        int characterAnchorY,
        float characterShortHeight,
        float characterTallHeight,
        float unit,
        float titleScale,
        float subtitleScale,
        float nameScale,
        float bodyScale,
        float motePixel,
        int centerX,
        int titleY,
        int ornamentY,
        int ornamentHalfWidth,
        int subtitleY,
        int panelCenterX,
        int panelWidth,
        int nameY,
        int dividerY,
        int descriptionY,
        int buttonWidth,
        int buttonHeight,
        int slotSize,
        int slotSpacing,
        int slotCenterY,
        int labelY,
        boolean compactLabels)
        implements SelectionLayout {

    public static final int BACKGROUND_WIDTH = 1672;
    public static final int BACKGROUND_HEIGHT = 941;

    private static final float ISLAND_U = 815.0F;
    private static final float ISLAND_V = 600.0F;

    private static final float VERTICAL_FOCUS = 0.45F;

    private static final float SHORT_CHARACTER_SHARE = 0.38F;
    private static final float TALL_CHARACTER_SHARE = 0.43F;

    private static final float SHORT_CHARACTER = 33.0F;
    private static final float TALL_CHARACTER = 42.0F;

    private static final float LOWEST_ISLAND = 0.71F;

    public static ClassSelectionLayout compute(int width, int height, double guiScale, int maxLabelWidth) {
        float windowAspect = (float) width / height;
        float imageAspect = (float) BACKGROUND_WIDTH / BACKGROUND_HEIGHT;
        float visibleX = Math.min(1.0F, windowAspect / imageAspect);
        float visibleY = Math.min(1.0F, imageAspect / windowAspect);
        float left = clamp(ISLAND_U / BACKGROUND_WIDTH - visibleX / 2.0F, 0.0F, 1.0F - visibleX);
        float top = VERTICAL_FOCUS - visibleY / 2.0F;
        top = Math.max(top, ISLAND_V / BACKGROUND_HEIGHT - LOWEST_ISLAND * visibleY);
        top = clamp(top, 0.0F, 1.0F - visibleY);

        int anchorX = Math.round((ISLAND_U / BACKGROUND_WIDTH - left) / visibleX * width);
        int anchorY = Math.round((ISLAND_V / BACKGROUND_HEIGHT - top) / visibleY * height);

        float unit = Math.min(height / 270.0F, width / 440.0F);
        float bodyScale = snap(unit, guiScale);
        int margin = Math.round(8 * unit);

        float backgroundScale = height / (visibleY * BACKGROUND_HEIGHT);
        float characterSpace = anchorY - (0.148F * height + 8 * unit);

        int panelWidth = Math.round(Math.min(0.25F * width, 125 * unit));
        int panelCenterX = Math.min(anchorX + Math.round(0.585F * height), width - margin - panelWidth / 2);

        int availableSpacing = (width - 2 * margin) / 7;
        int labelWidth = Math.round(maxLabelWidth * bodyScale) + Math.round(6 * unit);
        int slotSpacing = Math.min(Math.max(Math.round(0.2136F * height), labelWidth), availableSpacing);
        int slotSize = Math.round(Math.min(0.111F * height, 0.62F * slotSpacing));

        return new ClassSelectionLayout(
                left * BACKGROUND_WIDTH,
                top * BACKGROUND_HEIGHT,
                Math.round(visibleX * BACKGROUND_WIDTH),
                Math.round(visibleY * BACKGROUND_HEIGHT),
                backgroundScale,
                (float) guiScale,
                anchorX,
                anchorY,
                Math.min(SHORT_CHARACTER_SHARE * height, characterSpace),
                Math.min(TALL_CHARACTER_SHARE * height, characterSpace),
                unit,
                snap(2.25F * unit, guiScale),
                snap(1.25F * unit, guiScale),
                snap(2.0F * unit, guiScale),
                bodyScale,
                snap(0.5F * unit, guiScale),
                width / 2,
                Math.round(0.060F * height),
                Math.round(0.108F * height),
                Math.round(Math.min(0.16F * width, 78 * unit)),
                Math.round(0.148F * height),
                panelCenterX,
                panelWidth,
                Math.round(0.32F * height),
                Math.round(0.378F * height),
                Math.round(0.408F * height),
                Math.round(Math.min(0.227F * width, 110 * unit)),
                Math.round(22 * unit),
                slotSize,
                slotSpacing,
                Math.round(0.852F * height),
                Math.round(0.938F * height),
                labelWidth > slotSpacing);
    }

    public float characterUnit(float modelHeight) {
        float tallness = clamp((modelHeight - SHORT_CHARACTER) / (TALL_CHARACTER - SHORT_CHARACTER), 0.0F, 1.0F);
        return (characterShortHeight + (characterTallHeight - characterShortHeight) * tallness) / modelHeight;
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

    public int slotCenterX(int index) {
        return centerX + (index - 3) * slotSpacing;
    }

    private static float snap(float scale, double guiScale) {
        return (float) (Math.max(1L, Math.round(scale * guiScale)) / guiScale);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
