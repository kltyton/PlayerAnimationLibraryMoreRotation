package com.kltyton.playeranimationlibrarymorerotation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kltyton.playeranimationlibrarymorerotation.api.capability.PalMoreCapabilities;
import com.kltyton.playeranimationlibrarymorerotation.api.capability.PalMoreCapability;
import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreDiagnostics;
import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreMetricsSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.BendSegmentPose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBoneSocket;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBoneSocketRegistry;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.QuaternionTransform;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.SocketWorldPose;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendResources;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendableCuboids;
import com.kltyton.playeranimationlibrarymorerotation.client.pose.PlayerPoseCache;
import com.kltyton.playeranimationlibrarymorerotation.client.pose.PlayerPoseExtractor;
import com.zigythebird.playeranimcore.molang.MolangLoader;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.redlance.mocha.runtime.MolangInterpreter;
import org.redlance.mocha.runtime.value.MutableObjectBinding;
import org.redlance.mocha.runtime.value.NumberValue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Functional and performance regression suite for PALMore 1.3.0 (C08).
 */
class PalMoreRegressionTest {
    @AfterEach
    void cleanup() {
        PlayerBoneSocketRegistry.clear();
        PlayerPoseCache.instance().clear();
        PalMoreDiagnostics.setEnabled(false);
        PalMoreDiagnostics.reset();
    }

    @Test
    void quaternionTransformRoundTripAndShortestPathSlerp() {
        Quaternionf q = QuaternionTransform.fromEulerZYX(0.45F, -0.75F, 0.30F, new Quaternionf());
        Vector3f euler = QuaternionTransform.toEulerZYX(q, new Vector3f());
        Quaternionf q2 = QuaternionTransform.fromEulerZYX(euler.x, euler.y, euler.z, new Quaternionf());
        assertTrue(Math.abs(q.dot(q2)) > 0.9999F, "ZYX roundtrip must preserve orientation");

        // Shortest path across +/-pi boundary on Y axis (170 deg -> -170 deg should pass through 180 deg, not 0 deg)
        Vector3f from = new Vector3f(0.0F, (float) Math.toRadians(170.0), 0.0F);
        Vector3f to = new Vector3f(0.0F, (float) Math.toRadians(-170.0), 0.0F);
        Vector3f mid = QuaternionTransform.slerpEulerZYX(from, to, 0.5F, new Vector3f());
        Quaternionf midQ = QuaternionTransform.fromEulerZYX(mid);
        Vector3f fwd = new Vector3f(0.0F, 0.0F, 1.0F);
        midQ.transform(fwd);
        assertTrue(fwd.z < -0.99F, "SLERP across +/-170 deg must pass through 180 deg (-Z), got " + fwd);

        // Non-uniform scale rotation extraction: T(10,64,-5) * Rzyx(25,-45,18) * S(2,3,4)
        Quaternionf expected = QuaternionTransform.fromEulerZYX(
                (float) Math.toRadians(25.0),
                (float) Math.toRadians(-45.0),
                (float) Math.toRadians(18.0),
                new Quaternionf()
        );
        Matrix4f scaledMat = new Matrix4f()
                .translation(10.0F, 64.0F, -5.0F)
                .rotate(expected)
                .scale(2.0F, 3.0F, 4.0F);
        Quaternionf extracted = QuaternionTransform.extractNormalizedRotation(scaledMat, new Quaternionf());
        assertTrue(Math.abs(extracted.dot(expected)) > 0.999999F,
                "Non-uniform scale extraction must match exact rotation, dot=" + Math.abs(extracted.dot(expected)));

        // Negative-determinant reflection S(-2, 3, 4) recovers exact rotation
        Matrix4f reflectedMat = new Matrix4f()
                .translation(10.0F, 64.0F, -5.0F)
                .rotate(expected)
                .scale(-2.0F, 3.0F, 4.0F);
        Quaternionf extractedReflected = QuaternionTransform.extractNormalizedRotation(reflectedMat, new Quaternionf());
        assertTrue(Math.abs(extractedReflected.dot(expected)) > 0.999999F,
                "Reflected non-uniform scale must recover exact rotation, dot=" + Math.abs(extractedReflected.dot(expected)));

        // Degenerate zero-scale matrix safely returns finite identity quaternion
        Matrix4f degenerate = new Matrix4f().scale(0.0F, 1.0F, 1.0F);
        Quaternionf extractedDegenerate = QuaternionTransform.extractNormalizedRotation(degenerate, new Quaternionf());
        assertEquals(1.0F, extractedDegenerate.lengthSquared(), 1.0E-5F);
        assertEquals(1.0F, extractedDegenerate.w, 1.0E-5F);
    }

    @Test
    void quadNormalHandlesDegenerateEdgeAndNegativeWinding() {
        // Normal square in XY plane facing +Z (matching BendableCuboids Quad winding)
        Vector3f v0 = new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f v1 = new Vector3f(1.0F, 1.0F, 0.0F);
        Vector3f v2 = new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f v3 = new Vector3f(0.0F, 0.0F, 0.0F);
        Vector3f nPos = QuaternionTransform.computeQuadNormal(v0, v1, v2, v3, false, new Vector3f());
        Vector3f nNeg = QuaternionTransform.computeQuadNormal(v0, v1, v2, v3, true, new Vector3f());
        assertEquals(1.0F, nPos.length(), 1.0E-4F);
        assertEquals(-nPos.x, nNeg.x, 1.0E-4F);
        assertEquals(-nPos.y, nNeg.y, 1.0E-4F);
        assertEquals(-nPos.z, nNeg.z, 1.0E-4F);

        // Collapsed edge (v2 == v3) still yields valid unit normal without NaN
        Vector3f nCollapsed = QuaternionTransform.computeQuadNormal(v0, v1, v2, new Vector3f(v2), false, new Vector3f());
        assertTrue(Float.isFinite(nCollapsed.x) && Float.isFinite(nCollapsed.y) && Float.isFinite(nCollapsed.z));
        assertEquals(1.0F, nCollapsed.length(), 1.0E-4F);
    }

    @Test
    void molangDynamicExpressionsAndDynamicPivotParseCorrectly() {
        String json = """
                {
                  "bones": {
                    "right_arm": {
                      "bend": {
                        "rotation": {
                          "0.0": ["math.sin(query.anim_time * 90) * 45", "15 + query.anim_time * 30", -20],
                          "1.0": [45, 45, -20]
                        },
                        "position": {
                          "0.0": [0, 0, 0],
                          "1.0": ["query.anim_time * 2", 3, -1]
                        },
                        "scale": {
                          "0.0": [1, 1, 1],
                          "1.0": [1.2, 0.8, 1.1]
                        },
                        "pivot": {
                          "0.0": [0, 2, 0],
                          "1.0": [1, -2, 0.5]
                        }
                      }
                    }
                  }
                }
                """;
        JsonObject animObj = JsonParser.parseString(json).getAsJsonObject();
        Map<String, PalMoreBendResources.BendPartTracks> tracks =
                PalMoreBendResources.parseAnimationBendPartTracksForTest(animObj);
        assertTrue(tracks.containsKey("right_arm"), "right_arm bend tracks must be parsed");
        PalMoreBendResources.BendPartTracks rightArm = tracks.get("right_arm");
        assertTrue(rightArm.bend().hasKeyframes());
        assertTrue(rightArm.position().hasKeyframes());
        assertTrue(rightArm.scale().hasKeyframes());
        assertTrue(rightArm.pivot().hasKeyframes(), "bend.pivot track must be parsed (P11)");

        // Evaluate dynamic Molang expression directly with PAL Mocha runtime
        var rotXExpr = rightArm.bend().xKeyframes().getFirst().startValue();
        MolangInterpreter<?> runtime = MolangLoader.createNewEngine();
        float evaluatedDegrees = runtime.eval(rotXExpr, scope -> {
            MutableObjectBinding query = new MutableObjectBinding();
            query.set("anim_time", NumberValue.of(1.0F));
            scope.set("query", query);
        });
        assertEquals(45.0F, evaluatedDegrees, 1.0E-3F,
                "Dynamic Molang sin(1*90)*45 deg must evaluate to 45.0 degrees prior to controller radian conversion (P03)");
        assertFalse(MolangLoader.isConstant(rotXExpr));
        assertTrue(MolangLoader.isConstant(rightArm.bend().xKeyframes().get(1).endValue()));
    }

    @Test
    void continuousBendMeshAndDynamicPivotDeformPredictably() {
        Vector3f lowerEnd = new Vector3f(0.0F, 10.0F, 0.0F);
        Vector3f defaultPivotResult = PalMoreBendableCuboids.deformPointForTest(
                lowerEnd, Direction.UP,
                0.0F, 4.0F, 0.0F, 12.0F,
                (float) Math.toRadians(120.0), (float) Math.toRadians(30.0), 0.0F,
                0.0F, 0.0F, 0.0F,
                1.0F, 1.0F, 1.0F
        );
        Vector3f shiftedPivotResult = PalMoreBendableCuboids.deformPointForTest(
                lowerEnd, Direction.UP,
                0.0F, 6.0F, 0.0F, 12.0F,
                (float) Math.toRadians(120.0), (float) Math.toRadians(30.0), 0.0F,
                0.0F, 0.0F, 0.0F,
                1.0F, 1.0F, 1.0F
        );
        assertTrue(defaultPivotResult.distance(shiftedPivotResult) > 0.5F,
                "Shifting dynamic pivot must change bend deformation arc (P11)");

        // Continuous bend smoothing at extreme angle (120 deg) softens mid-hinge transition vs linear
        float linearHalf = 0.25F;
        float smoothExtreme = QuaternionTransform.smoothBendFactor(linearHalf, (float) Math.toRadians(120.0));
        assertTrue(smoothExtreme < linearHalf, "Continuous bend factor must ease near hinge at 120 deg (P12)");
        assertEquals(0.0F, QuaternionTransform.smoothBendFactor(0.0F, 2.0F), 1.0E-6F);
        assertEquals(1.0F, QuaternionTransform.smoothBendFactor(1.0F, 2.0F), 1.0E-6F);
    }

    @Test
    void poseSnapshotSocketsSegmentsCacheAndVelocity() {
        PalMoreDiagnostics.setEnabled(true);
        UUID uuid = UUID.randomUUID();
        Map<String, PlayerBonePose> bones = new LinkedHashMap<>();
        bones.put("right_arm", new PlayerBonePose(
                "right_arm",
                0, 0, 0,
                -0.5F, 0.2F, 0.1F,
                1.0F, 1.0F, 1.0F,
                0.4F,
                0.4F, 0.3F, -0.2F,
                1.0F, 0.5F, 0.0F,
                1.0F, 1.2F, 1.0F,
                0.0F, 1.0F, 0.0F,
                true, true, true
        ));

        PlayerPoseSnapshot frame0 = PlayerPoseExtractor.buildSnapshot(
                42, uuid, 100L, 0.0F, 10.0F, true, false, false,
                10.0, 64.0, -5.0, 90.0F, 1.0F, bones, null
        );
        PlayerPoseCache.instance().put(frame0);

        // Defensive copy immutability check (P02 / C03)
        Matrix4f m1 = frame0.boneWorldMatrix("right_arm").orElseThrow();
        m1.translation(999.0F, 999.0F, 999.0F);
        Matrix4f m2 = frame0.boneWorldMatrix("right_arm").orElseThrow();
        assertNotEquals(999.0F, m2.m30(), "Snapshot matrices must return defensive copies");

        // Bend segment & alias socket lookup (P15 / P16 / C11)
        BendSegmentPose armSeg = frame0.bendSegmentPose("right_arm_bend");
        assertNotNull(armSeg);
        assertEquals("right_arm", armSeg.parentBone());
        assertTrue(frame0.socketWorldPose("right_forearm").isPresent(), "Alias right_forearm -> right_arm_bend must resolve");

        // Custom socket registration (P16 / C11)
        PlayerBoneSocket bladeTip = PlayerBoneSocket.ofPixelsDegrees("blade_tip", "right_item", 0, 12, 0, 0, 0, 0);
        PlayerBoneSocketRegistry.register(bladeTip);
        Optional<SocketWorldPose> tipPose = frame0.socketWorldPose("blade_tip");
        assertTrue(tipPose.isPresent());
        assertEquals(1.0, tipPose.get().normal().length(), 1.0E-4);

        // Cache hit/miss & velocity on frame 1 (P20 / C12)
        assertSame(frame0, PlayerPoseCache.instance().getIfFresh(42, 100L, 0.0F, 10.0F, false));
        PlayerPoseSnapshot frame1 = PlayerPoseExtractor.buildSnapshot(
                42, uuid, 101L, 0.0F, 11.0F, true, false, false,
                11.0, 64.0, -5.0, 90.0F, 1.0F, bones, frame0
        );
        Vec3 vel = frame1.boneWorldVelocity("right_arm");
        assertEquals(1.0, vel.x, 1.0E-3, "1 block movement in 1 tick must report +1.0 X velocity");

        PalMoreMetricsSnapshot metrics = PalMoreDiagnostics.snapshot();
        assertTrue(metrics.enabled());
        assertEquals(1L, metrics.poseCacheHits());
    }

    @Test
    void playOptionsFirstPersonMaskAndCapabilities() {
        PalMoreFirstPersonOptions fp = new PalMoreFirstPersonOptions(true, true, true, false, true, false);
        PalMorePlayOptions opts = PalMorePlayOptions.builder()
                .fadeInTicks(3.0F)
                .fadeOutTicks(5.0F)
                .mirrored(true)
                .firstPersonOptions(fp)
                .build();
        assertEquals(fp, PalMorePlayOptions.decodeFirstPersonMask(opts.encodeFirstPersonMask()));
        var payloadFalse = new com.kltyton.playeranimationlibrarymorerotation.network.payload.PlayerAnimationPayload(
                7,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("test", "slash"),
                false,
                PalMoreAnimationController.DEFAULT_ID,
                2.0F,
                4.0F,
                true,
                opts.encodeFirstPersonMask(),
                false
        );
        assertFalse(payloadFalse.playOptions().quaternionBlend(), "Payload must preserve quaternionBlend=false");
        assertTrue(payloadFalse.playOptions().mirrored());
        assertEquals(2.0F, payloadFalse.playOptions().fadeInTicks(), 1.0E-5F);
        assertEquals(4.0F, payloadFalse.playOptions().fadeOutTicks(), 1.0E-5F);
        assertTrue(PalMoreCapabilities.supports(PalMoreCapability.RENDER_STATE_SNAPSHOT));
        assertTrue(PalMoreCapabilities.supports(PalMoreCapability.PLAYBACK_FADE_AND_MIRROR));
        assertTrue(PalMoreCapabilities.supports(PalMoreCapability.CROSS_LIBRARY_POSE_API));
    }

    @Test
    void poseExtractionPerformanceSmoke() {
        UUID uuid = UUID.randomUUID();
        Map<String, PlayerBonePose> bones = Map.of("torso", PlayerBonePose.IDENTITY);
        long start = System.nanoTime();
        for (int i = 0; i < 1000; i++) {
            PlayerPoseExtractor.buildSnapshot(
                    1, uuid, i, 0.5F, i, true, false, false,
                    0, 64, 0, 0, 1.0F, bones, null
            );
        }
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
        assertTrue(elapsedMs < 2000L, "1000 snapshot builds should complete quickly, took " + elapsedMs + "ms");
    }
}
