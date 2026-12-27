package com.pathkindled.client.classselection;

interface SelectionLayout {
    float guiScale();

    float unit();

    int centerX();

    float titleScale();

    int titleY();

    float subtitleScale();

    int subtitleY();

    int ornamentY();

    int ornamentHalfWidth();

    boolean compactLabels();

    float texelSize(float maxSize, int textureSize);
}
