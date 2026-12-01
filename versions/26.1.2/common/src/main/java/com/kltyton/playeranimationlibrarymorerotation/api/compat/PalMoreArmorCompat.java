package com.kltyton.playeranimationlibrarymorerotation.api.compat;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.BendSegmentPose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Public zero-hard-dependency compatibility contract for custom armor renderers (P19 / C09 / C10).
 *
 * <p>Uses {@link Object} parameters for client-only Minecraft model/part types so dedicated servers
 * can safely reference this class without triggering client classloading.</p>
 */
public final class PalMoreArmorCompat {
    private static final List<ArmorSyncHook> HOOKS = new CopyOnWriteArrayList<>();
    private static volatile @Nullable ClientApplier clientApplier;

    private PalMoreArmorCompat() {
    }

    /** Internal registration called by client initialization. */
    public static void setClientApplier(@Nullable ClientApplier applier) {
        clientApplier = applier;
    }

    public static void registerHook(ArmorSyncHook hook) {
        HOOKS.add(Objects.requireNonNull(hook, "hook"));
    }

    public static void unregisterHook(ArmorSyncHook hook) {
        if (hook != null) {
            HOOKS.remove(hook);
        }
    }

    public static void dispatchHooks(Object armorModel, PlayerPoseSnapshot snapshot) {
        if (armorModel == null || snapshot == null || HOOKS.isEmpty()) {
            return;
        }
        for (ArmorSyncHook hook : HOOKS) {
            hook.onSyncArmor(armorModel, snapshot);
        }
    }

    /**
     * Synchronizes a single armor {@code ModelPart} (scale + extended bend if bendable)
     * with the named bone in the given snapshot.
     */
    public static boolean syncArmorPart(@Nullable Object modelPart, @Nullable PlayerPoseSnapshot snapshot, String boneName) {
        ClientApplier applier = clientApplier;
        if (applier == null || modelPart == null || snapshot == null || boneName == null) {
            return false;
        }
        return applier.syncArmorPart(modelPart, snapshot, boneName);
    }

    /**
     * Synchronizes a {@code HumanoidModel} (all standard armor parts) with the snapshot attached to
     * {@code renderState}.
     */
    public static boolean syncHumanoidArmorModel(@Nullable Object humanoidModel, @Nullable Object renderState) {
        Optional<PlayerPoseSnapshot> snapshot = PlayerPoseAccess.getRenderStateSnapshot(renderState);
        if (snapshot.isEmpty() || humanoidModel == null) {
            return false;
        }
        ClientApplier applier = clientApplier;
        if (applier == null) {
            return false;
        }
        return applier.syncHumanoidArmorModel(humanoidModel, snapshot.get());
    }

    public static Optional<PlayerBonePose> bonePose(@Nullable Object renderState, String boneName) {
        return PlayerPoseAccess.getRenderStateSnapshot(renderState)
                .map(snapshot -> snapshot.bonePose(boneName));
    }

    public static Optional<BendSegmentPose> bendSegment(@Nullable Object renderState, String segmentName) {
        return PlayerPoseAccess.getRenderStateSnapshot(renderState)
                .map(snapshot -> snapshot.bendSegmentPose(segmentName));
    }

    public interface ClientApplier {
        boolean syncArmorPart(Object modelPart, PlayerPoseSnapshot snapshot, String boneName);

        boolean syncHumanoidArmorModel(Object humanoidModel, PlayerPoseSnapshot snapshot);
    }
}
