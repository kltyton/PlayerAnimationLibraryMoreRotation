package com.kltyton.playeranimationlibrarymorerotation.api.pose;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Immutable thread-safe snapshot of a player's fully evaluated animation pose (P02 / P14 / P15 / P16 / C03 / C12).
 *
 * <p>Provides unified accessors compatible with KBR Lite ({@code boneWorldMatrix}, {@code locatorWorldMatrix},
 * {@code boneWorldVelocity}), LumenFX ({@code socketWorldPose}), and AnimCue ({@code socketWorldPose#normal}).</p>
 */
public final class PlayerPoseSnapshot {
    private final int entityId;
    private final UUID entityUuid;
    private final long gameTime;
    private final float partialTick;
    private final float animationTick;
    private final boolean animationActive;
    private final boolean mirrored;
    private final boolean firstPersonPass;
    private final double worldX;
    private final double worldY;
    private final double worldZ;
    private final float bodyYawDeg;
    private final float entityScale;
    private final Map<String, PlayerBonePose> bones;
    private final Map<String, Matrix4f> boneModelMatrices;
    private final Map<String, Matrix4f> boneWorldMatrices;
    private final Map<String, BendSegmentPose> bendSegments;
    private final Map<String, Vec3> boneWorldVelocities;

    public PlayerPoseSnapshot(
            int entityId,
            UUID entityUuid,
            long gameTime,
            float partialTick,
            float animationTick,
            boolean animationActive,
            boolean mirrored,
            boolean firstPersonPass,
            double worldX,
            double worldY,
            double worldZ,
            float bodyYawDeg,
            float entityScale,
            Map<String, PlayerBonePose> bones,
            Map<String, Matrix4f> boneModelMatrices,
            Map<String, Matrix4f> boneWorldMatrices,
            Map<String, BendSegmentPose> bendSegments,
            Map<String, Vec3> boneWorldVelocities
    ) {
        this.entityId = entityId;
        this.entityUuid = Objects.requireNonNull(entityUuid, "entityUuid");
        this.gameTime = gameTime;
        this.partialTick = QuaternionTransform.clamp01(partialTick);
        this.animationTick = Float.isFinite(animationTick) ? animationTick : 0.0F;
        this.animationActive = animationActive;
        this.mirrored = mirrored;
        this.firstPersonPass = firstPersonPass;
        this.worldX = worldX;
        this.worldY = worldY;
        this.worldZ = worldZ;
        this.bodyYawDeg = bodyYawDeg;
        this.entityScale = Float.isFinite(entityScale) && entityScale > 0.0F ? entityScale : 1.0F;
        this.bones = bones == null || bones.isEmpty() ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(bones));
        this.boneModelMatrices = copyMatrices(boneModelMatrices);
        this.boneWorldMatrices = copyMatrices(boneWorldMatrices);
        this.bendSegments = bendSegments == null || bendSegments.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(bendSegments));
        this.boneWorldVelocities = boneWorldVelocities == null || boneWorldVelocities.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(boneWorldVelocities));
    }

    public int entityId() {
        return this.entityId;
    }

    public UUID entityUuid() {
        return this.entityUuid;
    }

    public long gameTime() {
        return this.gameTime;
    }

    public float partialTick() {
        return this.partialTick;
    }

    public float animationTick() {
        return this.animationTick;
    }

    public double animationSeconds() {
        return this.animationTick / 20.0;
    }

    public boolean animationActive() {
        return this.animationActive;
    }

    public boolean mirrored() {
        return this.mirrored;
    }

    public boolean firstPersonPass() {
        return this.firstPersonPass;
    }

    public double worldX() {
        return this.worldX;
    }

    public double worldY() {
        return this.worldY;
    }

    public double worldZ() {
        return this.worldZ;
    }

    public Vec3 worldPosition() {
        return new Vec3(this.worldX, this.worldY, this.worldZ);
    }

    public float bodyYawDeg() {
        return this.bodyYawDeg;
    }

    public float entityScale() {
        return this.entityScale;
    }

    public Map<String, PlayerBonePose> bones() {
        return this.bones;
    }

    public @Nullable PlayerBonePose bonePose(String boneName) {
        if (boneName == null) {
            return null;
        }
        PlayerBonePose exact = this.bones.get(boneName);
        if (exact != null) {
            return exact;
        }
        return this.bones.get(PlayerBoneSocket.canonicalize(boneName));
    }

    public Optional<Matrix4f> boneModelMatrix(String boneName) {
        Matrix4f mat = lookupMatrix(this.boneModelMatrices, boneName);
        return mat == null ? Optional.empty() : Optional.of(new Matrix4f(mat));
    }

    public Optional<Matrix4f> boneWorldMatrix(String boneName) {
        Matrix4f mat = lookupMatrix(this.boneWorldMatrices, boneName);
        if (mat != null) {
            return Optional.of(new Matrix4f(mat));
        }
        BendSegmentPose segment = bendSegmentPose(boneName);
        return segment == null ? Optional.empty() : Optional.of(segment.worldMatrix());
    }

    public Map<String, Matrix4f> boneWorldMatrices() {
        return copyMatrices(this.boneWorldMatrices);
    }

    public Optional<Vec3> boneWorldPosition(String boneName) {
        return boneWorldMatrix(boneName).map(PlayerPoseSnapshot::translationOf);
    }

    public Vec3 boneWorldVelocity(String boneName) {
        if (boneName == null) {
            return Vec3.ZERO;
        }
        Vec3 exact = this.boneWorldVelocities.get(boneName);
        if (exact != null) {
            return exact;
        }
        return this.boneWorldVelocities.getOrDefault(PlayerBoneSocket.canonicalize(boneName), Vec3.ZERO);
    }

    public Map<String, BendSegmentPose> bendSegments() {
        return this.bendSegments;
    }

    public @Nullable BendSegmentPose bendSegmentPose(String segmentName) {
        if (segmentName == null) {
            return null;
        }
        BendSegmentPose exact = this.bendSegments.get(segmentName);
        if (exact != null) {
            return exact;
        }
        return this.bendSegments.get(PlayerBoneSocket.canonicalize(segmentName));
    }

    /**
     * Resolves a standard bone, bend segment, or custom registered socket into a world-space 4x4 matrix.
     */
    public Optional<Matrix4f> locatorWorldMatrix(String socketOrLocatorName) {
        if (socketOrLocatorName == null || socketOrLocatorName.isBlank()) {
            return Optional.empty();
        }
        PlayerBoneSocket custom = PlayerBoneSocketRegistry.get(socketOrLocatorName);
        if (custom != null) {
            return resolveSocketMatrix(custom);
        }
        String canonical = PlayerBoneSocket.canonicalize(socketOrLocatorName);
        BendSegmentPose segment = this.bendSegments.get(canonical);
        if (segment != null) {
            return Optional.of(segment.worldMatrix());
        }
        Matrix4f bone = lookupMatrix(this.boneWorldMatrices, canonical);
        if (bone != null) {
            return Optional.of(new Matrix4f(bone));
        }
        Matrix4f exact = this.boneWorldMatrices.get(socketOrLocatorName.trim());
        return exact == null ? Optional.empty() : Optional.of(new Matrix4f(exact));
    }

    public Optional<Matrix4f> socketWorldMatrix(String socketName) {
        return locatorWorldMatrix(socketName);
    }

    public Optional<Matrix4f> resolveSocketMatrix(PlayerBoneSocket socket) {
        Objects.requireNonNull(socket, "socket");
        Optional<Matrix4f> parentOpt = locatorWorldMatrix(socket.parentBoneOrLocator());
        if (parentOpt.isEmpty()) {
            return Optional.empty();
        }
        Matrix4f parent = parentOpt.get();
        if (socket.inheritPosition() && socket.inheritRotation() && socket.inheritScale()) {
            return Optional.of(parent.mul(socket.localMatrix(), new Matrix4f()));
        }
        Vector3f pPos = socket.inheritPosition() ? parent.getTranslation(new Vector3f()) : new Vector3f();
        Quaternionf pRot = socket.inheritRotation()
                ? QuaternionTransform.extractNormalizedRotation(parent, new Quaternionf())
                : new Quaternionf();
        Vector3f pScale = socket.inheritScale() ? parent.getScale(new Vector3f()) : new Vector3f(1.0F, 1.0F, 1.0F);
        Matrix4f composed = new Matrix4f().translationRotateScale(pPos, pRot, pScale);
        return Optional.of(composed.mul(socket.localMatrix()));
    }

    public Optional<Vec3> locatorWorldPosition(String socketOrLocatorName) {
        return locatorWorldMatrix(socketOrLocatorName).map(PlayerPoseSnapshot::translationOf);
    }

    public Optional<SocketWorldPose> socketWorldPose(String socketOrLocatorName) {
        return locatorWorldMatrix(socketOrLocatorName).map(SocketWorldPose::fromWorldMatrix);
    }

    public Optional<SocketWorldPose> resolveSocketPose(PlayerBoneSocket socket) {
        return resolveSocketMatrix(socket).map(SocketWorldPose::fromWorldMatrix);
    }

    private static @Nullable Matrix4f lookupMatrix(Map<String, Matrix4f> map, String name) {
        if (name == null || map.isEmpty()) {
            return null;
        }
        Matrix4f exact = map.get(name);
        if (exact != null) {
            return exact;
        }
        return map.get(PlayerBoneSocket.canonicalize(name));
    }

    private static Vec3 translationOf(Matrix4fc matrix) {
        Vector3f p = matrix.getTranslation(new Vector3f());
        return new Vec3(p.x, p.y, p.z);
    }

    private static Map<String, Matrix4f> copyMatrices(@Nullable Map<String, Matrix4f> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        Map<String, Matrix4f> copy = new LinkedHashMap<>(source.size());
        for (Map.Entry<String, Matrix4f> entry : source.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                copy.put(entry.getKey(), new Matrix4f(entry.getValue()));
            }
        }
        return Collections.unmodifiableMap(copy);
    }
}
