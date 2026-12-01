package com.kltyton.playeranimationlibrarymorerotation.api.pose;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/**
 * Immutable 6DoF world-space socket pose in right-handed Y-up block coordinates (C04 / C11 / P16).
 * Compatible with LumenFX {@code WorldPose}, AnimCue {@code SceneSocket.Transform}, and KBR Lite matrices.
 */
public final class SocketWorldPose {
    private final double x;
    private final double y;
    private final double z;
    private final Quaternionf orientation;
    private final Vec3 normal;
    private final Matrix4f worldMatrix;

    public SocketWorldPose(double x, double y, double z, Quaternionfc orientation, Matrix4fc worldMatrix) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.orientation = QuaternionTransform.normalizeSafe(orientation, new Quaternionf());
        Vector3f fwd = new Vector3f(0.0F, 0.0F, 1.0F);
        this.orientation.transform(fwd);
        this.normal = new Vec3(fwd.x, fwd.y, fwd.z);
        this.worldMatrix = worldMatrix == null
                ? new Matrix4f().translation((float) x, (float) y, (float) z).rotate(this.orientation)
                : new Matrix4f(worldMatrix);
    }

    public static SocketWorldPose fromWorldMatrix(Matrix4fc worldMatrix) {
        Vector3f pos = worldMatrix.getTranslation(new Vector3f());
        Quaternionf rot = QuaternionTransform.extractNormalizedRotation(worldMatrix, new Quaternionf());
        return new SocketWorldPose(pos.x, pos.y, pos.z, rot, worldMatrix);
    }

    public double x() {
        return this.x;
    }

    public double y() {
        return this.y;
    }

    public double z() {
        return this.z;
    }

    public Vec3 position() {
        return new Vec3(this.x, this.y, this.z);
    }

    public float qx() {
        return this.orientation.x;
    }

    public float qy() {
        return this.orientation.y;
    }

    public float qz() {
        return this.orientation.z;
    }

    public float qw() {
        return this.orientation.w;
    }

    public Quaternionf orientation() {
        return new Quaternionf(this.orientation);
    }

    /** Forward (+Z) unit vector in world space matching AnimCue SceneSocket.Transform#normal. */
    public Vec3 normal() {
        return this.normal;
    }

    public Matrix4f worldMatrix() {
        return new Matrix4f(this.worldMatrix);
    }
}
