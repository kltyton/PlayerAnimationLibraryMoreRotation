package com.kltyton.playeranimationlibrarymorerotation.api.pose;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Immutable evaluated transform of a single player animation bone (P02 / P10 / P11 / P14 / C04).
 *
 * <p>Units follow the unified C04 convention: positions and pivots in Minecraft model pixels (1/16 block),
 * Euler rotations and bend angles in radians (ZYX order), and scale as unitless multipliers.</p>
 */
public record PlayerBonePose(
        String name,
        float posX, float posY, float posZ,
        float rotX, float rotY, float rotZ,
        float scaleX, float scaleY, float scaleZ,
        float nativeBendX,
        float bendX, float bendY, float bendZ,
        float bendPosX, float bendPosY, float bendPosZ,
        float bendScaleX, float bendScaleY, float bendScaleZ,
        float bendPivotX, float bendPivotY, float bendPivotZ,
        boolean hasBendVectorOverride,
        boolean hasBendTransformOverride,
        boolean hasBendPivotOverride
) {
    private static final float EPSILON = 1.0E-5F;

    public static final PlayerBonePose IDENTITY = new PlayerBonePose(
            "",
            0.0F, 0.0F, 0.0F,
            0.0F, 0.0F, 0.0F,
            1.0F, 1.0F, 1.0F,
            0.0F,
            0.0F, 0.0F, 0.0F,
            0.0F, 0.0F, 0.0F,
            1.0F, 1.0F, 1.0F,
            0.0F, 0.0F, 0.0F,
            false, false, false
    );

    public Vector3f position() {
        return new Vector3f(this.posX, this.posY, this.posZ);
    }

    public Vector3f rotationEulerZYX() {
        return new Vector3f(this.rotX, this.rotY, this.rotZ);
    }

    public Quaternionf rotationQuaternion() {
        return QuaternionTransform.fromEulerZYX(this.rotX, this.rotY, this.rotZ, new Quaternionf());
    }

    public Vector3f scale() {
        return new Vector3f(this.scaleX, this.scaleY, this.scaleZ);
    }

    public Vector3f bendAngles() {
        return new Vector3f(this.bendX, this.bendY, this.bendZ);
    }

    public Quaternionf bendQuaternion() {
        return QuaternionTransform.bendQuaternion(this.bendX, this.bendY, this.bendZ, new Quaternionf());
    }

    public Vector3f bendPosition() {
        return new Vector3f(this.bendPosX, this.bendPosY, this.bendPosZ);
    }

    public Vector3f bendScale() {
        return new Vector3f(this.bendScaleX, this.bendScaleY, this.bendScaleZ);
    }

    public Vector3f bendPivotOffset() {
        return new Vector3f(this.bendPivotX, this.bendPivotY, this.bendPivotZ);
    }

    public boolean hasNonTrivialBendTransform() {
        return this.hasBendTransformOverride
                && (Math.abs(this.bendPosX) > EPSILON
                || Math.abs(this.bendPosY) > EPSILON
                || Math.abs(this.bendPosZ) > EPSILON
                || Math.abs(this.bendScaleX - 1.0F) > EPSILON
                || Math.abs(this.bendScaleY - 1.0F) > EPSILON
                || Math.abs(this.bendScaleZ - 1.0F) > EPSILON);
    }

    public boolean hasNonTrivialBendPivot() {
        return this.hasBendPivotOverride
                && (Math.abs(this.bendPivotX) > EPSILON
                || Math.abs(this.bendPivotY) > EPSILON
                || Math.abs(this.bendPivotZ) > EPSILON);
    }

    public boolean hasExtendedBend() {
        return Math.abs(this.bendY) > EPSILON
                || Math.abs(this.bendZ) > EPSILON
                || hasNonTrivialBendTransform()
                || hasNonTrivialBendPivot();
    }

    public boolean hasAnyBend() {
        return Math.abs(this.nativeBendX) > EPSILON
                || Math.abs(this.bendX) > EPSILON
                || hasExtendedBend();
    }
}
