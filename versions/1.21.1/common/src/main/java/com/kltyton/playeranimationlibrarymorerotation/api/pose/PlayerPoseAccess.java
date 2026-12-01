package com.kltyton.playeranimationlibrarymorerotation.api.pose;

import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreRenderStateAccess;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Zero-hard-dependency cross-library entry point for querying cached player pose snapshots,
 * bend segment matrices, and 6DoF bone/item sockets (P14 / P15 / P16 / P20 / P21 / C10 / C12).
 *
 * <p>Safe to load on dedicated servers (returns empty when no client pose provider is active).</p>
 */
public final class PlayerPoseAccess {
    private static volatile @Nullable Provider provider;
    private static final List<PlayerPoseListener> LISTENERS = new CopyOnWriteArrayList<>();

    private PlayerPoseAccess() {
    }

    /** Internal registration called by the physical client runtime. */
    public static void setProvider(@Nullable Provider poseProvider) {
        provider = poseProvider;
    }

    public static Optional<PlayerPoseSnapshot> getSnapshot(@Nullable Entity entity) {
        if (entity == null) {
            return Optional.empty();
        }
        Provider active = provider;
        if (active == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(active.getSnapshot(entity));
    }

    public static Optional<PlayerPoseSnapshot> getSnapshot(@Nullable UUID entityUuid) {
        if (entityUuid == null) {
            return Optional.empty();
        }
        Provider active = provider;
        if (active == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(active.getSnapshot(entityUuid));
    }

    /**
     * Reads the immutable snapshot attached to a Minecraft RenderState instance (P01 / C01),
     * avoiding live mutable entity lookups during drawing passes.
     */
    public static Optional<PlayerPoseSnapshot> getRenderStateSnapshot(@Nullable Object renderState) {
        if (renderState instanceof PalMoreRenderStateAccess access) {
            return Optional.ofNullable(access.palMore$getPoseSnapshot());
        }
        return Optional.empty();
    }

    public static Optional<SocketWorldPose> sampleSocket(@Nullable Entity entity, String socketOrLocatorName) {
        return getSnapshot(entity).flatMap(snapshot -> snapshot.socketWorldPose(socketOrLocatorName));
    }

    public static Optional<BendSegmentPose> getBendSegment(@Nullable Entity entity, String segmentName) {
        return getSnapshot(entity).map(snapshot -> snapshot.bendSegmentPose(segmentName));
    }

    public static void addPoseListener(PlayerPoseListener listener) {
        LISTENERS.add(Objects.requireNonNull(listener, "listener"));
    }

    public static void removePoseListener(PlayerPoseListener listener) {
        if (listener != null) {
            LISTENERS.remove(listener);
        }
    }

    public static void dispatchPoseExtracted(PlayerPoseSnapshot snapshot) {
        if (snapshot == null || LISTENERS.isEmpty()) {
            return;
        }
        for (PlayerPoseListener listener : LISTENERS) {
            listener.onPoseExtracted(snapshot);
        }
    }

    public interface Provider {
        @Nullable PlayerPoseSnapshot getSnapshot(Entity entity);

        @Nullable PlayerPoseSnapshot getSnapshot(UUID entityUuid);
    }
}
