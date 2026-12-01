package com.kltyton.playeranimationlibrarymorerotation.api.diagnostics;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Zero-overhead toggleable performance statistics and debug inspection entry point (C15).
 * Disabled by default; counters only update when explicitly enabled.
 */
public final class PalMoreDiagnostics {
    private static final AtomicBoolean ENABLED = new AtomicBoolean(false);
    private static final AtomicLong POSE_EXTRACTIONS = new AtomicLong();
    private static final AtomicLong POSE_CACHE_HITS = new AtomicLong();
    private static final AtomicLong POSE_CACHE_MISSES = new AtomicLong();
    private static final AtomicLong LAST_EXTRACTION_NANOS = new AtomicLong();
    private static final AtomicLong TOTAL_EXTRACTION_NANOS = new AtomicLong();
    private static final AtomicLong EXTENDED_BEND_APPLICATIONS = new AtomicLong();
    private static final AtomicInteger CACHED_ENTITY_COUNT = new AtomicInteger();
    private static final AtomicInteger ACTIVE_PLAYBACK_TRACKERS = new AtomicInteger();

    private PalMoreDiagnostics() {
    }

    public static boolean isEnabled() {
        return ENABLED.get();
    }

    public static void setEnabled(boolean enabled) {
        ENABLED.set(enabled);
    }

    public static void reset() {
        POSE_EXTRACTIONS.set(0L);
        POSE_CACHE_HITS.set(0L);
        POSE_CACHE_MISSES.set(0L);
        LAST_EXTRACTION_NANOS.set(0L);
        TOTAL_EXTRACTION_NANOS.set(0L);
        EXTENDED_BEND_APPLICATIONS.set(0L);
    }

    public static void recordPoseExtraction(long elapsedNanos) {
        if (!ENABLED.get()) {
            return;
        }
        POSE_EXTRACTIONS.incrementAndGet();
        LAST_EXTRACTION_NANOS.set(elapsedNanos);
        TOTAL_EXTRACTION_NANOS.addAndGet(elapsedNanos);
    }

    public static void recordCacheHit() {
        if (ENABLED.get()) {
            POSE_CACHE_HITS.incrementAndGet();
        }
    }

    public static void recordCacheMiss() {
        if (ENABLED.get()) {
            POSE_CACHE_MISSES.incrementAndGet();
        }
    }

    public static void recordExtendedBendApplication() {
        if (ENABLED.get()) {
            EXTENDED_BEND_APPLICATIONS.incrementAndGet();
        }
    }

    public static void updateCachedEntityCount(int count) {
        CACHED_ENTITY_COUNT.set(Math.max(0, count));
    }

    public static void updateActivePlaybackTrackers(int count) {
        ACTIVE_PLAYBACK_TRACKERS.set(Math.max(0, count));
    }

    public static PalMoreMetricsSnapshot snapshot() {
        return new PalMoreMetricsSnapshot(
                ENABLED.get(),
                POSE_EXTRACTIONS.get(),
                POSE_CACHE_HITS.get(),
                POSE_CACHE_MISSES.get(),
                LAST_EXTRACTION_NANOS.get(),
                TOTAL_EXTRACTION_NANOS.get(),
                EXTENDED_BEND_APPLICATIONS.get(),
                CACHED_ENTITY_COUNT.get(),
                ACTIVE_PLAYBACK_TRACKERS.get()
        );
    }
}
