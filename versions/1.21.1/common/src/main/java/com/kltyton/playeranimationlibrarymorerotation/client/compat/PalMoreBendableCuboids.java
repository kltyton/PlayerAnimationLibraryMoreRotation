package com.kltyton.playeranimationlibrarymorerotation.client.compat;

import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreDiagnostics;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.QuaternionTransform;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.bendable_cuboids.api.BendableCube;
import com.zigythebird.bendable_cuboids.api.BendableModelPart;
import com.zigythebird.bendable_cuboids.impl.BendUtil;
import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/**
 * Applies PALMore 3-axis bend, bend-local position/scale, dynamic bend pivot (P11),
 * continuous bend mesh smoothing (P12), and tracks inverted-winding state for deformed
 * normal correction (P13) on BendableCuboids model parts and held items.
 */
public final class PalMoreBendableCuboids {
    private static final float EPSILON = 1.0E-5F;
    private static final Map<ModelPart, BendVectorState> LAST_VECTOR_BEND = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<BendableCuboid, Boolean> INVERTED_WINDING = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Boolean> CURRENT_COMPILE_INVERTED = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private PalMoreBendableCuboids() {
    }

    public static void applyVectorBend(ModelPart part, PalMoreBendHolder bend) {
        applyVectorBendState(part, BendVectorState.from(bend));
    }

    public static void applyVectorBend(ModelPart part, PlayerBonePose bonePose) {
        if (part == null || bonePose == null) {
            return;
        }
        applyVectorBendState(part, BendVectorState.from(bonePose));
    }

    private static void applyVectorBendState(ModelPart part, BendVectorState state) {
        boolean hasExtendedBend = hasExtendedBend(state);
        BendVectorState previous = LAST_VECTOR_BEND.get(part);

        if (!hasExtendedBend && previous == null) {
            return;
        }

        if (!((Object) part instanceof BendableModelPart bendablePart)) {
            LAST_VECTOR_BEND.remove(part);
            return;
        }

        if (!hasExtendedBend) {
            resetNativeBend(bendablePart, state.bendX());
            LAST_VECTOR_BEND.remove(part);
            return;
        }

        if (state.equals(previous)) {
            return;
        }

        int appliedCount = applyExtendedBend(bendablePart, state);
        if (appliedCount == 0) {
            LAST_VECTOR_BEND.remove(part);
            return;
        }

        LAST_VECTOR_BEND.put(part, state);
        PalMoreDiagnostics.recordExtendedBendApplication();
    }

    public static boolean hasInvertedWinding(BendableCuboid cuboid) {
        return Boolean.TRUE.equals(INVERTED_WINDING.get(cuboid));
    }

    public static void enterCuboidCompile(BendableCuboid cuboid) {
        CURRENT_COMPILE_INVERTED.set(hasInvertedWinding(cuboid));
    }

    public static void exitCuboidCompile() {
        CURRENT_COMPILE_INVERTED.remove();
    }

    public static boolean isCurrentCompileInvertedWinding() {
        return Boolean.TRUE.equals(CURRENT_COMPILE_INVERTED.get());
    }

    private static int resetNativeBend(BendableModelPart part, float bendX) {
        int count = 0;
        for (int index = 0; ; index++) {
            BendableCube cube = part.bc$getCuboid(index);
            if (cube == null) {
                break;
            }
            applyNativeBendDirect(cube, bendX);
            if (cube instanceof BendableCuboid cuboid) {
                INVERTED_WINDING.remove(cuboid);
            }
            count++;
        }
        return count;
    }

    private static int applyExtendedBend(BendableModelPart part, BendVectorState state) {
        int count = 0;
        for (int index = 0; ; index++) {
            BendableCube cube = part.bc$getCuboid(index);
            if (cube == null) {
                break;
            }
            applyExtendedBend(cube, state);
            count++;
        }
        return count;
    }

    private static void applyExtendedBend(BendableCube cube, BendVectorState state) {
        if (!(cube instanceof BendableCuboid cuboid)) {
            cube.applyBend(state.bendX());
            return;
        }

        boolean customPivot = hasPivot(state);
        float pivotX = cube.getBendX() + (customPivot ? state.pivotX() : 0.0F);
        float pivotY = cube.getBendY() + (customPivot ? -state.pivotY() : 0.0F);
        float pivotZ = cube.getBendZ() + (customPivot ? state.pivotZ() : 0.0F);
        float height = Math.max(EPSILON, cube.bendHeight());
        float totalBendMagnitude = (float) Math.sqrt(
                state.bendX() * state.bendX()
                        + state.bendY() * state.bendY()
                        + state.bendZ() * state.bendZ()
        );

        Function<Vector3f, Vector3f> nativeBend = customPivot ? null : BendUtil.getBend(cube, state.bendX());
        boolean negativeScaleDet = hasTransform(state) && (state.scaleX() * state.scaleY() * state.scaleZ() < 0.0F);
        if (negativeScaleDet) {
            INVERTED_WINDING.put(cuboid, Boolean.TRUE);
        } else {
            INVERTED_WINDING.remove(cuboid);
        }

        cuboid.iteratePositions(original -> {
            float linearFactor = bendSegmentFactor(cube, original.y, pivotY, height);
            float factor = QuaternionTransform.smoothBendFactor(linearFactor, totalBendMagnitude);

            Vector3f vector;
            if (nativeBend != null) {
                vector = nativeBend.apply(original);
            } else {
                vector = new Vector3f(original);
                if (!isZero(state.bendX())) {
                    float dirSign = cube.getBendDirection() == Direction.DOWN ? -1.0F : 1.0F;
                    rotateX(vector, pivotX, pivotY, pivotZ, state.bendX() * factor * dirSign);
                }
            }

            if (hasTransform(state)) {
                applyBendOnlyTransform(vector, factor, pivotX, pivotY, pivotZ, state);
            }
            if (!isZero(state.bendZ())) {
                rotateZ(vector, pivotX, pivotY, pivotZ, state.bendZ() * factor);
            }
            if (!isZero(state.bendY())) {
                rotateY(vector, pivotX, pivotY, pivotZ, state.bendY() * factor);
            }
            return vector;
        });
    }

    public static void clearPartState(ModelPart part) {
        BendVectorState previous = LAST_VECTOR_BEND.remove(part);
        if (previous != null && (Object) part instanceof BendableModelPart bendablePart) {
            resetNativeBend(bendablePart, 0.0F);
        }
    }

    public static void applyArmItemBend(PoseStack poseStack, PalMoreBendHolder bend) {
        applyArmItemBendState(poseStack, BendVectorState.from(bend));
    }

    public static void applyArmItemBend(PoseStack poseStack, PlayerBonePose armBone) {
        if (armBone == null) {
            return;
        }
        applyArmItemBendState(poseStack, BendVectorState.from(armBone));
    }

    private static void applyArmItemBendState(PoseStack poseStack, BendVectorState state) {
        float bendX = state.bendX();
        boolean hasBendY = !isZero(state.bendY());
        boolean hasBendZ = !isZero(state.bendZ());
        boolean hasTransform = hasTransform(state);
        boolean hasPivot = hasPivot(state);
        if (!hasBendY && !hasBendZ && !hasTransform && !hasPivot) {
            return;
        }

        float nativePivotY = 0.25F;
        if (!isZero(bendX)) {
            poseStack.translate(0.0F, nativePivotY, 0.0F);
            poseStack.mulPose(Axis.XP.rotation(-bendX));
            poseStack.translate(0.0F, -nativePivotY, 0.0F);
        }

        if (hasTransform) {
            poseStack.translate(
                    state.positionX() / 16.0F,
                    -state.positionY() / 16.0F,
                    state.positionZ() / 16.0F
            );
        }

        float pivotX = hasPivot ? state.pivotX() / 16.0F : 0.0F;
        float pivotY = nativePivotY + (hasPivot ? -state.pivotY() / 16.0F : 0.0F);
        float pivotZ = hasPivot ? state.pivotZ() / 16.0F : 0.0F;

        poseStack.translate(pivotX, pivotY, pivotZ);
        if (hasTransform) {
            poseStack.scale(state.scaleX(), state.scaleY(), state.scaleZ());
        }
        if (hasBendZ) {
            poseStack.mulPose(Axis.ZP.rotation(state.bendZ()));
        }
        if (hasBendY) {
            poseStack.mulPose(Axis.YP.rotation(state.bendY()));
        }
        if (!isZero(bendX)) {
            poseStack.mulPose(Axis.XP.rotation(bendX));
        }
        poseStack.translate(-pivotX, -pivotY, -pivotZ);
    }

    /** Pure-math helper exposed for JUnit P11/P12 deformation tests. */
    public static Vector3f deformPointForTest(
            Vector3f original,
            Direction bendDirection,
            float pivotX, float pivotY, float pivotZ,
            float height,
            float bendX, float bendY, float bendZ,
            float posX, float posY, float posZ,
            float scaleX, float scaleY, float scaleZ
    ) {
        float halfHeight = Math.max(EPSILON, height * 0.5F);
        float linearFactor = bendDirection == Direction.DOWN
                ? Math.clamp((pivotY - original.y) / halfHeight, 0.0F, 1.0F)
                : Math.clamp((original.y - pivotY) / halfHeight, 0.0F, 1.0F);
        float magnitude = (float) Math.sqrt(bendX * bendX + bendY * bendY + bendZ * bendZ);
        float factor = QuaternionTransform.smoothBendFactor(linearFactor, magnitude);
        Vector3f vector = new Vector3f(original);
        if (!isZero(bendX)) {
            float dirSign = bendDirection == Direction.DOWN ? -1.0F : 1.0F;
            rotateX(vector, pivotX, pivotY, pivotZ, bendX * factor * dirSign);
        }
        float sx = lerp(1.0F, scaleX, factor);
        float sy = lerp(1.0F, scaleY, factor);
        float sz = lerp(1.0F, scaleZ, factor);
        vector.x = pivotX + (vector.x - pivotX) * sx + posX * factor;
        vector.y = pivotY + (vector.y - pivotY) * sy - posY * factor;
        vector.z = pivotZ + (vector.z - pivotZ) * sz + posZ * factor;
        if (!isZero(bendZ)) {
            rotateZ(vector, pivotX, pivotY, pivotZ, bendZ * factor);
        }
        if (!isZero(bendY)) {
            rotateY(vector, pivotX, pivotY, pivotZ, bendY * factor);
        }
        return vector;
    }

    private static void applyNativeBendDirect(BendableCube cube, float bendX) {
        if (cube instanceof BendableCuboid cuboid) {
            cuboid.iteratePositions(BendUtil.getBend(cube, bendX));
        } else {
            cube.applyBend(bendX);
        }
    }

    private static float bendSegmentFactor(BendableCube cube, float y, float hingeY, float height) {
        float halfHeight = Math.max(EPSILON, height * 0.5F);
        if (cube.getBendDirection() == Direction.DOWN) {
            return Math.clamp((hingeY - y) / halfHeight, 0.0F, 1.0F);
        }
        return Math.clamp((y - hingeY) / halfHeight, 0.0F, 1.0F);
    }

    private static void applyBendOnlyTransform(Vector3f vector, float factor, float pivotX, float pivotY, float pivotZ, BendVectorState state) {
        float scaleX = lerp(1.0F, state.scaleX(), factor);
        float scaleY = lerp(1.0F, state.scaleY(), factor);
        float scaleZ = lerp(1.0F, state.scaleZ(), factor);

        vector.x = pivotX + (vector.x - pivotX) * scaleX + state.positionX() * factor;
        vector.y = pivotY + (vector.y - pivotY) * scaleY - state.positionY() * factor;
        vector.z = pivotZ + (vector.z - pivotZ) * scaleZ + state.positionZ() * factor;
    }

    private static boolean hasExtendedBend(BendVectorState state) {
        return !isZero(state.bendY()) || !isZero(state.bendZ()) || hasTransform(state) || hasPivot(state);
    }

    private static boolean hasTransform(BendVectorState state) {
        return state.transformOverride()
                && (!isZero(state.positionX())
                || !isZero(state.positionY())
                || !isZero(state.positionZ())
                || !isZero(state.scaleX() - 1.0F)
                || !isZero(state.scaleY() - 1.0F)
                || !isZero(state.scaleZ() - 1.0F));
    }

    private static boolean hasPivot(BendVectorState state) {
        return state.pivotOverride()
                && (!isZero(state.pivotX())
                || !isZero(state.pivotY())
                || !isZero(state.pivotZ()));
    }

    private static float lerp(float start, float end, float delta) {
        return start + (end - start) * delta;
    }

    private static void rotateX(Vector3f vector, float pivotX, float pivotY, float pivotZ, float angle) {
        float y = vector.y - pivotY;
        float z = vector.z - pivotZ;
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        vector.y = pivotY + y * cos - z * sin;
        vector.z = pivotZ + y * sin + z * cos;
    }

    private static void rotateY(Vector3f vector, float pivotX, float pivotY, float pivotZ, float angle) {
        float x = vector.x - pivotX;
        float z = vector.z - pivotZ;
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        vector.x = pivotX + x * cos + z * sin;
        vector.z = pivotZ - x * sin + z * cos;
    }

    private static void rotateZ(Vector3f vector, float pivotX, float pivotY, float pivotZ, float angle) {
        float x = vector.x - pivotX;
        float y = vector.y - pivotY;
        float sin = (float) Math.sin(angle);
        float cos = (float) Math.cos(angle);
        vector.x = pivotX + x * cos - y * sin;
        vector.y = pivotY + x * sin + y * cos;
    }

    private static boolean isZero(float value) {
        return Math.abs(value) <= EPSILON;
    }

    private record BendVectorState(
            float bendX,
            float bendY,
            float bendZ,
            float positionX,
            float positionY,
            float positionZ,
            float scaleX,
            float scaleY,
            float scaleZ,
            boolean transformOverride,
            float pivotX,
            float pivotY,
            float pivotZ,
            boolean pivotOverride
    ) {
        static BendVectorState from(PalMoreBendHolder bend) {
            return new BendVectorState(
                    bend.palMore$getBendX(),
                    bend.palMore$getBendY(),
                    bend.palMore$getBendZ(),
                    bend.palMore$getBendPositionX(),
                    bend.palMore$getBendPositionY(),
                    bend.palMore$getBendPositionZ(),
                    bend.palMore$getBendScaleX(),
                    bend.palMore$getBendScaleY(),
                    bend.palMore$getBendScaleZ(),
                    bend.palMore$hasBendTransformOverride(),
                    bend.palMore$getBendPivotX(),
                    bend.palMore$getBendPivotY(),
                    bend.palMore$getBendPivotZ(),
                    bend.palMore$hasBendPivotOverride()
            );
        }

        static BendVectorState from(PlayerBonePose bone) {
            return new BendVectorState(
                    bone.hasBendVectorOverride() ? bone.bendX() : bone.nativeBendX(),
                    bone.bendY(),
                    bone.bendZ(),
                    bone.bendPosX(),
                    bone.bendPosY(),
                    bone.bendPosZ(),
                    bone.bendScaleX(),
                    bone.bendScaleY(),
                    bone.bendScaleZ(),
                    bone.hasBendTransformOverride(),
                    bone.bendPivotX(),
                    bone.bendPivotY(),
                    bone.bendPivotZ(),
                    bone.hasBendPivotOverride()
            );
        }
    }
}
