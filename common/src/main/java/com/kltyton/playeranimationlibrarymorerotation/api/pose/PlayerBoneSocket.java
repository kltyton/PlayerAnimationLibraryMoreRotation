package com.kltyton.playeranimationlibrarymorerotation.api.pose;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.Locale;

/**
 * Immutable named attachment socket bound to a player bone or bend segment (P16 / C11).
 * Aligned with KBR Lite's {@code BoneSocketDefinition} and AnimCue's {@code SceneSocket.Spec}.
 */
public final class PlayerBoneSocket {
    private final String name;
    private final String parentBoneOrLocator;
    private final Vector3f localOffsetBlocks;
    private final Vector3f localRotationRadians;
    private final Vector3f localScale;
    private final boolean inheritPosition;
    private final boolean inheritRotation;
    private final boolean inheritScale;
    private final Matrix4f localMatrix;

    public PlayerBoneSocket(
            String name,
            String parentBoneOrLocator,
            Vector3fc localOffsetBlocks,
            Vector3fc localRotationRadians,
            Vector3fc localScale,
            boolean inheritPosition,
            boolean inheritRotation,
            boolean inheritScale
    ) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Socket name must not be blank");
        }
        if (parentBoneOrLocator == null || parentBoneOrLocator.isBlank()) {
            throw new IllegalArgumentException("parentBoneOrLocator must not be blank");
        }
        this.name = name.trim();
        this.parentBoneOrLocator = canonicalize(parentBoneOrLocator);
        this.localOffsetBlocks = localOffsetBlocks == null ? new Vector3f() : new Vector3f(localOffsetBlocks);
        this.localRotationRadians = localRotationRadians == null ? new Vector3f() : new Vector3f(localRotationRadians);
        this.localScale = localScale == null ? new Vector3f(1.0F, 1.0F, 1.0F) : new Vector3f(localScale);
        this.inheritPosition = inheritPosition;
        this.inheritRotation = inheritRotation;
        this.inheritScale = inheritScale;

        this.localMatrix = new Matrix4f()
                .translate(this.localOffsetBlocks)
                .rotateZ(this.localRotationRadians.z)
                .rotateY(this.localRotationRadians.y)
                .rotateX(this.localRotationRadians.x)
                .scale(this.localScale);
    }

    public static PlayerBoneSocket of(String name, String parentBoneOrLocator) {
        return new PlayerBoneSocket(
                name,
                parentBoneOrLocator,
                new Vector3f(),
                new Vector3f(),
                new Vector3f(1.0F, 1.0F, 1.0F),
                true,
                true,
                true
        );
    }

    /** Creates a socket with local offset specified in Minecraft model pixels (1/16 block) and rotation in degrees. */
    public static PlayerBoneSocket ofPixelsDegrees(
            String name,
            String parentBoneOrLocator,
            float offsetPxX, float offsetPxY, float offsetPxZ,
            float rotDegX, float rotDegY, float rotDegZ
    ) {
        return new PlayerBoneSocket(
                name,
                parentBoneOrLocator,
                new Vector3f(offsetPxX / 16.0F, offsetPxY / 16.0F, offsetPxZ / 16.0F),
                new Vector3f(
                        (float) Math.toRadians(rotDegX),
                        (float) Math.toRadians(rotDegY),
                        (float) Math.toRadians(rotDegZ)
                ),
                new Vector3f(1.0F, 1.0F, 1.0F),
                true,
                true,
                true
        );
    }

    /**
     * Normalizes PAL, legacy playerAnimator, DragonCore, and PAL Bend Tools locator aliases
     * into the unified C11 canonical snake_case bone/segment key.
     */
    public static String canonicalize(String rawName) {
        if (rawName == null) {
            return "";
        }
        String trimmed = rawName.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "body", "root" -> "body";
            case "head" -> "head";
            case "torso", "chest", "body_lower" -> "torso";
            case "torso_bend", "torso.bend", "body_upper", "upper_body" -> "torso_bend";
            case "right_arm", "rightarm" -> "right_arm";
            case "left_arm", "leftarm" -> "left_arm";
            case "right_arm_bend", "rightarmbend", "right_arm.bend", "right_arm_lower", "right_forearm" -> "right_arm_bend";
            case "left_arm_bend", "leftarmbend", "left_arm.bend", "left_arm_lower", "left_forearm" -> "left_arm_bend";
            case "right_leg", "rightleg" -> "right_leg";
            case "left_leg", "leftleg" -> "left_leg";
            case "right_leg_bend", "rightlegbend", "right_leg.bend", "right_leg_lower", "right_shin" -> "right_leg_bend";
            case "left_leg_bend", "leftlegbend", "left_leg.bend", "left_leg_lower", "left_shin" -> "left_leg_bend";
            case "right_item", "rightitem", "right_hand", "righthand" -> "right_item";
            case "left_item", "leftitem", "left_hand", "lefthand" -> "left_item";
            case "cape" -> "cape";
            case "elytra" -> "elytra";
            default -> trimmed;
        };
    }

    public String name() {
        return this.name;
    }

    public String parentBoneOrLocator() {
        return this.parentBoneOrLocator;
    }

    public Vector3f localOffset() {
        return new Vector3f(this.localOffsetBlocks);
    }

    public Vector3f localRotationRadians() {
        return new Vector3f(this.localRotationRadians);
    }

    public Vector3f localScale() {
        return new Vector3f(this.localScale);
    }

    public boolean inheritPosition() {
        return this.inheritPosition;
    }

    public boolean inheritRotation() {
        return this.inheritRotation;
    }

    public boolean inheritScale() {
        return this.inheritScale;
    }

    public Matrix4f localMatrix() {
        return new Matrix4f(this.localMatrix);
    }
}
