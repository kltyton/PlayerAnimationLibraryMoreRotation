package com.kltyton.playeranimationlibrarymorerotation.client.pose;

import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreDiagnostics;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.BendSegmentPose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.QuaternionTransform;
import com.kltyton.playeranimationlibrarymorerotation.client.PalMoreClientAnimations;
import com.kltyton.playeranimationlibrarymorerotation.client.blend.PalMorePlaybackTracker;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendHolder;
import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.animation.AvatarAnimManager;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Extracts a complete immutable {@link PlayerPoseSnapshot} from an Avatar's active PAL stack
 * during render-state extraction, caching it in {@link PlayerPoseCache} for all render layers
 * and cross-library consumers (P01 / P02 / P14 / P15 / P16 / P20 / P21 / C04 / C05).
 */
public final class PlayerPoseExtractor {
    private static final float PIXEL_TO_BLOCK = 1.0F / 16.0F;
    private static final float EPSILON = 1.0E-5F;

    private static final List<String> STANDARD_BONES = List.of(
            "body", "head", "torso",
            "right_arm", "left_arm",
            "right_leg", "left_leg",
            "right_item", "left_item",
            "cape", "elytra"
    );

    /** Standard PAL bone pivots in model pixels (Y-up from feet), aligned with C04 and LumenFX PlayerBonePoseSampler. */
    private static final Map<String, float[]> STANDARD_PIVOTS_PX = Map.ofEntries(
            Map.entry("body", new float[] { 0.0F, 12.0F, 0.0F }),
            Map.entry("head", new float[] { 0.0F, 24.0F, 0.0F }),
            Map.entry("torso", new float[] { 0.0F, 24.0F, 0.0F }),
            Map.entry("right_arm", new float[] { 5.0F, 22.0F, 0.0F }),
            Map.entry("left_arm", new float[] { -5.0F, 22.0F, 0.0F }),
            Map.entry("right_leg", new float[] { 2.0F, 12.0F, 0.0F }),
            Map.entry("left_leg", new float[] { -2.0F, 12.0F, 0.0F }),
            Map.entry("right_item", new float[] { 6.0F, 12.0F, -2.0F }),
            Map.entry("left_item", new float[] { -6.0F, 12.0F, -2.0F }),
            Map.entry("cape", new float[] { 0.0F, 24.0F, 2.0F }),
            Map.entry("elytra", new float[] { 0.0F, 24.0F, 2.0F })
    );

    private PlayerPoseExtractor() {
    }

    public static PlayerPoseSnapshot extract(Avatar avatar, float partialTick, boolean firstPersonPass) {
        long startNanos = PalMoreDiagnostics.isEnabled() ? System.nanoTime() : 0L;
        PalMorePlaybackTracker.pruneIfFinished(avatar);

        AvatarAnimManager manager = avatar instanceof IAnimatedAvatar animated ? animated.playerAnimLib$getAnimManager() : null;
        boolean active = manager != null && manager.isActive();
        PlayerAnimationController controller = PalMoreClientAnimations.getController(avatar);
        float animTick = controller != null ? controller.getAnimationTicks() : 0.0F;
        long gameTime = avatar.level() != null ? avatar.level().getGameTime() : 0L;

        PlayerPoseSnapshot cached = PlayerPoseCache.instance().getIfFresh(
                avatar.getId(), gameTime, partialTick, animTick, firstPersonPass
        );
        if (cached != null) {
            return cached;
        }

        double worldX = Mth.lerp(partialTick, avatar.xo, avatar.getX());
        double worldY = Mth.lerp(partialTick, avatar.yo, avatar.getY());
        double worldZ = Mth.lerp(partialTick, avatar.zo, avatar.getZ());
        float bodyYawDeg = Mth.rotLerp(partialTick, avatar.yBodyRotO, avatar.yBodyRot);
        float entityScale = avatar.getScale();
        boolean mirrored = PalMorePlaybackTracker.isMirrored(avatar);

        Map<String, PlayerBonePose> bones = new LinkedHashMap<>(STANDARD_BONES.size());
        if (active) {
            for (String boneName : STANDARD_BONES) {
                PlayerAnimBone scratch = new PlayerAnimBone(boneName);
                scratch.setToInitialPose();
                manager.get3DTransform(scratch);
                bones.put(boneName, fromAnimBone(scratch));
            }
        } else {
            for (String boneName : STANDARD_BONES) {
                bones.put(boneName, identityBone(boneName));
            }
        }

        PlayerPoseSnapshot previous = PlayerPoseCache.instance().getPrevious(avatar.getId());
        PlayerPoseSnapshot snapshot = buildSnapshot(
                avatar.getId(),
                avatar.getUUID(),
                gameTime,
                partialTick,
                animTick,
                active,
                mirrored,
                firstPersonPass,
                worldX,
                worldY,
                worldZ,
                bodyYawDeg,
                entityScale,
                bones,
                previous
        );

        PlayerPoseCache.instance().put(snapshot);
        if (startNanos != 0L) {
            PalMoreDiagnostics.recordPoseExtraction(System.nanoTime() - startNanos);
        }
        PlayerPoseAccess.dispatchPoseExtracted(snapshot);
        return snapshot;
    }

    /**
     * Pure-math snapshot builder usable both by the live client extractor and offline JUnit regression tests (C08).
     */
    public static PlayerPoseSnapshot buildSnapshot(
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
            @Nullable PlayerPoseSnapshot previous
    ) {
        float safeScale = Float.isFinite(entityScale) && entityScale > 0.0F ? entityScale : 1.0F;
        Matrix4f entityRootWorld = new Matrix4f()
                .translation((float) worldX, (float) worldY, (float) worldZ)
                .rotateY((float) Math.toRadians(180.0F - bodyYawDeg))
                .scale(safeScale);

        Matrix4f bodyModelMat = new Matrix4f();
        PlayerBonePose bodyBone = bones.getOrDefault("body", identityBone("body"));
        applyBodyTransform(bodyModelMat, bodyBone);

        // Enter Minecraft ModelPart space: scale(-1, -1, 1) -> translate(0, -24px, 0)
        Matrix4f modelPartSpace = new Matrix4f(bodyModelMat)
                .scale(-1.0F, -1.0F, 1.0F)
                .translate(0.0F, -24.0F * PIXEL_TO_BLOCK, 0.0F);

        Map<String, Matrix4f> boneModelMatrices = new LinkedHashMap<>(bones.size());
        Map<String, Matrix4f> boneWorldMatrices = new LinkedHashMap<>(bones.size());
        Map<String, BendSegmentPose> bendSegments = new LinkedHashMap<>(5);

        Matrix4f bodyCenterModel = new Matrix4f(bodyModelMat).translate(0.0F, 12.0F * PIXEL_TO_BLOCK, 0.0F);
        boneModelMatrices.put("body", bodyCenterModel);
        boneWorldMatrices.put("body", new Matrix4f(entityRootWorld).mul(bodyCenterModel));

        for (String name : List.of("head", "torso", "right_arm", "left_arm", "right_leg", "left_leg", "cape", "elytra")) {
            PlayerBonePose pose = bones.getOrDefault(name, identityBone(name));
            float[] pivotPx = STANDARD_PIVOTS_PX.get(name);
            Matrix4f boneModel = new Matrix4f(modelPartSpace);
            applyStandardBoneTransform(boneModel, pivotPx, pose);
            Matrix4f boneWorldYUp = toWorldRightHanded(entityRootWorld, boneModel);
            boneModelMatrices.put(name, boneModel);
            boneWorldMatrices.put(name, boneWorldYUp);
        }

        // Compute bend segment matrices (P15)
        addTorsoBendSegment(bendSegments, entityRootWorld, boneModelMatrices.get("torso"), bones.getOrDefault("torso", identityBone("torso")));
        addLimbBendSegment(bendSegments, "right_arm_bend", "right_arm", 4.0F, entityRootWorld, boneModelMatrices.get("right_arm"), bones.getOrDefault("right_arm", identityBone("right_arm")));
        addLimbBendSegment(bendSegments, "left_arm_bend", "left_arm", 4.0F, entityRootWorld, boneModelMatrices.get("left_arm"), bones.getOrDefault("left_arm", identityBone("left_arm")));
        addLimbBendSegment(bendSegments, "right_leg_bend", "right_leg", 6.0F, entityRootWorld, boneModelMatrices.get("right_leg"), bones.getOrDefault("right_leg", identityBone("right_leg")));
        addLimbBendSegment(bendSegments, "left_leg_bend", "left_leg", 6.0F, entityRootWorld, boneModelMatrices.get("left_leg"), bones.getOrDefault("left_leg", identityBone("left_leg")));

        // Compute held-item matrices inheriting arm bend + dynamic pivot + item-local transform (P08 / P16)
        computeHeldItemMatrices(
                "right_item", false,
                boneModelMatrices.get("right_arm"),
                bones.getOrDefault("right_arm", identityBone("right_arm")),
                bones.getOrDefault("right_item", identityBone("right_item")),
                entityRootWorld, boneModelMatrices, boneWorldMatrices
        );
        computeHeldItemMatrices(
                "left_item", true,
                boneModelMatrices.get("left_arm"),
                bones.getOrDefault("left_arm", identityBone("left_arm")),
                bones.getOrDefault("left_item", identityBone("left_item")),
                entityRootWorld, boneModelMatrices, boneWorldMatrices
        );

        Map<String, Vec3> velocities = PlayerPoseCache.instance().computeVelocities(
                previous, gameTime, partialTick, boneWorldMatrices
        );

        return new PlayerPoseSnapshot(
                entityId,
                entityUuid,
                gameTime,
                partialTick,
                animationTick,
                animationActive,
                mirrored,
                firstPersonPass,
                worldX,
                worldY,
                worldZ,
                bodyYawDeg,
                safeScale,
                bones,
                boneModelMatrices,
                boneWorldMatrices,
                bendSegments,
                velocities
        );
    }

    @SuppressWarnings("removal")
    public static PlayerBonePose fromAnimBone(PlayerAnimBone bone) {
        float nativeBendX = bone.bend;
        float bendX = nativeBendX;
        float bendY = 0.0F;
        float bendZ = 0.0F;
        float bendPosX = 0.0F;
        float bendPosY = 0.0F;
        float bendPosZ = 0.0F;
        float bendScaleX = 1.0F;
        float bendScaleY = 1.0F;
        float bendScaleZ = 1.0F;
        float bendPivotX = 0.0F;
        float bendPivotY = 0.0F;
        float bendPivotZ = 0.0F;
        boolean hasVector = false;
        boolean hasTransform = false;
        boolean hasPivot = false;

        if (bone instanceof PalMoreBendHolder holder) {
            hasVector = holder.palMore$hasBendVectorOverride();
            if (hasVector) {
                bendX = holder.palMore$getBendX();
                bendY = holder.palMore$getBendY();
                bendZ = holder.palMore$getBendZ();
            }
            hasTransform = holder.palMore$hasBendTransformOverride();
            if (hasTransform) {
                bendPosX = holder.palMore$getBendPositionX();
                bendPosY = holder.palMore$getBendPositionY();
                bendPosZ = holder.palMore$getBendPositionZ();
                bendScaleX = holder.palMore$getBendScaleX();
                bendScaleY = holder.palMore$getBendScaleY();
                bendScaleZ = holder.palMore$getBendScaleZ();
            }
            hasPivot = holder.palMore$hasBendPivotOverride();
            if (hasPivot) {
                bendPivotX = holder.palMore$getBendPivotX();
                bendPivotY = holder.palMore$getBendPivotY();
                bendPivotZ = holder.palMore$getBendPivotZ();
            }
        }

        return new PlayerBonePose(
                bone.getName(),
                bone.position.x, bone.position.y, bone.position.z,
                bone.rotation.x, bone.rotation.y, bone.rotation.z,
                bone.scale.x, bone.scale.y, bone.scale.z,
                nativeBendX,
                bendX, bendY, bendZ,
                bendPosX, bendPosY, bendPosZ,
                bendScaleX, bendScaleY, bendScaleZ,
                bendPivotX, bendPivotY, bendPivotZ,
                hasVector, hasTransform, hasPivot
        );
    }

    private static PlayerBonePose identityBone(String name) {
        return new PlayerBonePose(
                name,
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
    }

    private static void applyBodyTransform(Matrix4f mat, PlayerBonePose body) {
        mat.translate(
                -body.posX() * PIXEL_TO_BLOCK,
                body.posY() * PIXEL_TO_BLOCK + 12.0F * PIXEL_TO_BLOCK,
                body.posZ() * PIXEL_TO_BLOCK
        );
        applyRotationZYX(mat, -body.rotX(), -body.rotY(), body.rotZ());
        mat.scale(safeScale(body.scaleX()), safeScale(body.scaleY()), safeScale(body.scaleZ()));
        mat.translate(0.0F, -12.0F * PIXEL_TO_BLOCK, 0.0F);
    }

    private static void applyStandardBoneTransform(Matrix4f mat, float[] pivotPx, PlayerBonePose bone) {
        mat.translate(
                (-pivotPx[0] + bone.posX()) * PIXEL_TO_BLOCK,
                (24.0F - pivotPx[1] - bone.posY()) * PIXEL_TO_BLOCK,
                (pivotPx[2] + bone.posZ()) * PIXEL_TO_BLOCK
        );
        applyRotationZYX(mat, bone.rotX(), bone.rotY(), bone.rotZ());
        mat.scale(safeScale(bone.scaleX()), safeScale(bone.scaleY()), safeScale(bone.scaleZ()));
    }

    private static void addTorsoBendSegment(
            Map<String, BendSegmentPose> out,
            Matrix4f entityRootWorld,
            Matrix4f torsoModelMat,
            PlayerBonePose torso
    ) {
        float hingeX = torso.bendPivotX();
        float hingeY = 6.0F - torso.bendPivotY();
        float hingeZ = torso.bendPivotZ();
        Matrix4f local = buildBendLocalMatrix(torso, hingeX, hingeY, hingeZ);
        local.translate(0.0F, -3.0F * PIXEL_TO_BLOCK, 0.0F);
        Matrix4f model = new Matrix4f(torsoModelMat).mul(local);
        Matrix4f world = toWorldRightHanded(entityRootWorld, model);
        Quaternionf bendRot = torso.bendQuaternion();
        out.put("torso_bend", new BendSegmentPose(
                "torso_bend", "torso", new Vector3f(hingeX, hingeY, hingeZ), bendRot, local, model, world
        ));
    }

    private static void addLimbBendSegment(
            Map<String, BendSegmentPose> out,
            String segmentName,
            String parentBone,
            float defaultHingeDropPx,
            Matrix4f entityRootWorld,
            Matrix4f parentModelMat,
            PlayerBonePose parent
    ) {
        float hingeX = parent.bendPivotX();
        float hingeY = defaultHingeDropPx - parent.bendPivotY();
        float hingeZ = parent.bendPivotZ();
        Matrix4f local = buildBendLocalMatrix(parent, hingeX, hingeY, hingeZ);
        Matrix4f model = new Matrix4f(parentModelMat).mul(local);
        Matrix4f world = toWorldRightHanded(entityRootWorld, model);
        Quaternionf bendRot = parent.bendQuaternion();
        out.put(segmentName, new BendSegmentPose(
                segmentName, parentBone, new Vector3f(hingeX, hingeY, hingeZ), bendRot, local, model, world
        ));
    }

    /**
     * Builds the bend segment local matrix around the effective hinge (default hinge + dynamic bend.pivot):
     * {@code T(bend.pos) * T(hinge) * S(bend.scale) * Rz(bendZ) * Ry(bendY) * Rx(bendX)}.
     */
    public static Matrix4f buildBendLocalMatrix(PlayerBonePose bone, float hingePxX, float hingePxY, float hingePxZ) {
        Matrix4f mat = new Matrix4f();
        if (bone.hasNonTrivialBendTransform()) {
            mat.translate(
                    bone.bendPosX() * PIXEL_TO_BLOCK,
                    -bone.bendPosY() * PIXEL_TO_BLOCK,
                    bone.bendPosZ() * PIXEL_TO_BLOCK
            );
        }
        mat.translate(hingePxX * PIXEL_TO_BLOCK, hingePxY * PIXEL_TO_BLOCK, hingePxZ * PIXEL_TO_BLOCK);
        if (bone.hasNonTrivialBendTransform()) {
            mat.scale(safeScale(bone.bendScaleX()), safeScale(bone.bendScaleY()), safeScale(bone.bendScaleZ()));
        }
        if (Math.abs(bone.bendZ()) > EPSILON) {
            mat.rotateZ(bone.bendZ());
        }
        if (Math.abs(bone.bendY()) > EPSILON) {
            mat.rotateY(bone.bendY());
        }
        float rx = bone.hasBendVectorOverride() ? bone.bendX() : bone.nativeBendX();
        if (Math.abs(rx) > EPSILON) {
            mat.rotateX(rx);
        }
        return mat;
    }

    private static void computeHeldItemMatrices(
            String itemBoneName,
            boolean isLeft,
            Matrix4f armModelMat,
            PlayerBonePose arm,
            PlayerBonePose item,
            Matrix4f entityRootWorld,
            Map<String, Matrix4f> boneModelMatrices,
            Map<String, Matrix4f> boneWorldMatrices
    ) {
        Matrix4f mat = new Matrix4f(armModelMat);
        if (arm.hasAnyBend()) {
            float hingeX = arm.bendPivotX();
            float hingeY = 4.0F - arm.bendPivotY();
            float hingeZ = arm.bendPivotZ();
            Matrix4f bendLocal = buildBendLocalMatrix(arm, hingeX, hingeY, hingeZ);
            bendLocal.translate(-hingeX * PIXEL_TO_BLOCK, -hingeY * PIXEL_TO_BLOCK, -hingeZ * PIXEL_TO_BLOCK);
            mat.mul(bendLocal);
        }

        mat.translate(
                item.posX() * PIXEL_TO_BLOCK,
                -item.posY() * PIXEL_TO_BLOCK,
                item.posZ() * PIXEL_TO_BLOCK
        );

        float negHalfPi = (float) (-Math.PI * 0.5);
        float pi = (float) Math.PI;
        mat.rotateX(negHalfPi);
        mat.rotateY(pi);
        mat.translate((isLeft ? -1.0F : 1.0F) * PIXEL_TO_BLOCK, 2.0F * PIXEL_TO_BLOCK, -10.0F * PIXEL_TO_BLOCK);

        if (Math.abs(item.rotZ()) > EPSILON) {
            mat.rotateZ(-item.rotZ());
        }
        if (Math.abs(item.rotY()) > EPSILON) {
            mat.rotateY(-item.rotY());
        }
        if (Math.abs(item.rotX()) > EPSILON) {
            mat.rotateX(-item.rotX());
        }
        mat.scale(safeScale(item.scaleX()), safeScale(item.scaleY()), safeScale(item.scaleZ()));
        mat.rotateY(-pi);
        mat.rotateX(-negHalfPi);

        boneModelMatrices.put(itemBoneName, mat);
        boneWorldMatrices.put(itemBoneName, toWorldRightHanded(entityRootWorld, mat));
    }

    private static Matrix4f toWorldRightHanded(Matrix4f entityRootWorld, Matrix4f modelPartMatrix) {
        return new Matrix4f(entityRootWorld)
                .mul(modelPartMatrix)
                .scale(-1.0F, -1.0F, 1.0F);
    }

    private static void applyRotationZYX(Matrix4f mat, float rotX, float rotY, float rotZ) {
        if (Math.abs(rotX) > EPSILON || Math.abs(rotY) > EPSILON || Math.abs(rotZ) > EPSILON) {
            mat.rotateZYX(rotZ, rotY, rotX);
        }
    }

    private static float safeScale(float value) {
        return Float.isFinite(value) && Math.abs(value) >= EPSILON ? value : 1.0F;
    }
}
