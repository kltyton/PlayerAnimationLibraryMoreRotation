package com.kltyton.playeranimationlibrarymorerotation.compat;

/**
 * Extended bend sidecar contract mixed into PAL's {@code PlayerAnimBone}.
 * Preserves all 1.2.x method names for downstream reflection (LumenFX) and direct callers (AnimCue).
 */
public interface PalMoreBendHolder {
    int CHANNEL_BEND_X = 1;
    int CHANNEL_BEND_YZ = 1 << 1;
    int CHANNEL_BEND_POS = 1 << 2;
    int CHANNEL_BEND_SCALE = 1 << 3;
    int CHANNEL_BEND_PIVOT = 1 << 4;

    float palMore$getBendX();

    float palMore$getBendY();

    float palMore$getBendZ();

    void palMore$setBend(float bendX, float bendY, float bendZ);

    boolean palMore$hasBendVectorOverride();

    void palMore$setBendVectorOverride(boolean active);

    void palMore$setBendTransform(float positionX, float positionY, float positionZ, float scaleX, float scaleY, float scaleZ);

    float palMore$getBendPositionX();

    float palMore$getBendPositionY();

    float palMore$getBendPositionZ();

    float palMore$getBendScaleX();

    float palMore$getBendScaleY();

    float palMore$getBendScaleZ();

    boolean palMore$hasBendTransformOverride();

    void palMore$setBendTransformOverride(boolean active);

    default void palMore$setBendPivot(float pivotX, float pivotY, float pivotZ) {
    }

    default float palMore$getBendPivotX() {
        return 0.0F;
    }

    default float palMore$getBendPivotY() {
        return 0.0F;
    }

    default float palMore$getBendPivotZ() {
        return 0.0F;
    }

    default boolean palMore$hasBendPivotOverride() {
        return false;
    }

    default void palMore$setBendPivotOverride(boolean active) {
    }

    default int palMore$getChannelMask() {
        int mask = 0;
        if (palMore$hasBendVectorOverride()) {
            mask |= CHANNEL_BEND_X | CHANNEL_BEND_YZ;
        }
        if (palMore$hasBendTransformOverride()) {
            mask |= CHANNEL_BEND_POS | CHANNEL_BEND_SCALE;
        }
        if (palMore$hasBendPivotOverride()) {
            mask |= CHANNEL_BEND_PIVOT;
        }
        return mask;
    }

    default void palMore$setChannelMask(int mask) {
    }

    default boolean palMore$hasVectorBend() {
        return Math.abs(palMore$getBendY()) > 1.0E-5F || Math.abs(palMore$getBendZ()) > 1.0E-5F;
    }
}
