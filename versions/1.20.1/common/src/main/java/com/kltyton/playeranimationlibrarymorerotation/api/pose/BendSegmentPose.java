package com.kltyton.playeranimationlibrarymorerotation.api.pose;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.Objects;

/**
 * Immutable transform of a bendable player limb or torso segment (P15).
 * Exposes defensive copies of the segment local, model-space, and world-space matrices.
 */
public final class BendSegmentPose {
    private final String segmentName;
    private final String parentBone;
    private final Vector3f hingeOffsetPx;
    private final Quaternionf bendRotation;
    private final Matrix4f localMatrix;
    private final Matrix4f modelMatrix;
    private final Matrix4f worldMatrix;

    public BendSegmentPose(
            String segmentName,
            String parentBone,
            Vector3fc hingeOffsetPx,
            Quaternionfc bendRotation,
            Matrix4fc localMatrix,
            Matrix4fc modelMatrix,
            Matrix4fc worldMatrix
    ) {
        this.segmentName = Objects.requireNonNull(segmentName, "segmentName");
        this.parentBone = Objects.requireNonNull(parentBone, "parentBone");
        this.hingeOffsetPx = hingeOffsetPx == null ? new Vector3f() : new Vector3f(hingeOffsetPx);
        this.bendRotation = QuaternionTransform.normalizeSafe(bendRotation, new Quaternionf());
        this.localMatrix = localMatrix == null ? new Matrix4f() : new Matrix4f(localMatrix);
        this.modelMatrix = modelMatrix == null ? new Matrix4f() : new Matrix4f(modelMatrix);
        this.worldMatrix = worldMatrix == null ? new Matrix4f() : new Matrix4f(worldMatrix);
    }

    public String segmentName() {
        return this.segmentName;
    }

    public String parentBone() {
        return this.parentBone;
    }

    public Vector3f hingeOffsetPx() {
        return new Vector3f(this.hingeOffsetPx);
    }

    public Quaternionf bendRotation() {
        return new Quaternionf(this.bendRotation);
    }

    public Matrix4f localMatrix() {
        return new Matrix4f(this.localMatrix);
    }

    public Matrix4f modelMatrix() {
        return new Matrix4f(this.modelMatrix);
    }

    public Matrix4f worldMatrix() {
        return new Matrix4f(this.worldMatrix);
    }
}
