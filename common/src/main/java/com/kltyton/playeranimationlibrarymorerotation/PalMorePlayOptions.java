package com.kltyton.playeranimationlibrarymorerotation;

import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Immutable playback options for PALMore synced and local player animations,
 * covering smooth fade-in / fade-out transitions, left/right hand mirroring,
 * first-person display flags, and quaternion rotation blending.
 */
public record PalMorePlayOptions(
        float fadeInTicks,
        float fadeOutTicks,
        boolean mirrored,
        PalMoreFirstPersonOptions firstPersonOptions,
        boolean quaternionBlend
) {
    public static final PalMorePlayOptions DEFAULT = new PalMorePlayOptions(
            0.0F,
            0.0F,
            false,
            PalMoreFirstPersonOptions.DISABLED,
            true
    );

    public PalMorePlayOptions {
        fadeInTicks = sanitizeTicks(fadeInTicks);
        fadeOutTicks = sanitizeTicks(fadeOutTicks);
        firstPersonOptions = firstPersonOptions == null ? PalMoreFirstPersonOptions.DISABLED : firstPersonOptions;
    }

    public static PalMorePlayOptions of(float fadeInTicks, float fadeOutTicks, boolean mirrored) {
        return new PalMorePlayOptions(fadeInTicks, fadeOutTicks, mirrored, PalMoreFirstPersonOptions.DISABLED, true);
    }

    public static PalMorePlayOptions of(
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored,
            @Nullable PalMoreFirstPersonOptions firstPersonOptions
    ) {
        return new PalMorePlayOptions(
                fadeInTicks,
                fadeOutTicks,
                mirrored,
                firstPersonOptions == null ? PalMoreFirstPersonOptions.DISABLED : firstPersonOptions,
                true
        );
    }

    public static PalMorePlayOptions mirroredOnly(boolean mirrored) {
        return new PalMorePlayOptions(0.0F, 0.0F, mirrored, PalMoreFirstPersonOptions.DISABLED, true);
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean hasFade() {
        return this.fadeInTicks > 0.0F || this.fadeOutTicks > 0.0F;
    }

    public byte encodeFirstPersonMask() {
        PalMoreFirstPersonOptions fp = this.firstPersonOptions;
        if (fp == null || !fp.enabled()) {
            return 0;
        }
        int mask = 1;
        if (fp.showArmor()) mask |= 1 << 1;
        if (fp.showRightArm()) mask |= 1 << 2;
        if (fp.showLeftArm()) mask |= 1 << 3;
        if (fp.showRightItem()) mask |= 1 << 4;
        if (fp.showLeftItem()) mask |= 1 << 5;
        return (byte) mask;
    }

    public static PalMoreFirstPersonOptions decodeFirstPersonMask(byte mask) {
        int bits = mask & 0xFF;
        if ((bits & 1) == 0) {
            return PalMoreFirstPersonOptions.DISABLED;
        }
        return new PalMoreFirstPersonOptions(
                true,
                (bits & (1 << 1)) != 0,
                (bits & (1 << 2)) != 0,
                (bits & (1 << 3)) != 0,
                (bits & (1 << 4)) != 0,
                (bits & (1 << 5)) != 0
        );
    }

    private static float sanitizeTicks(float ticks) {
        if (!Float.isFinite(ticks) || ticks < 0.0F) {
            return 0.0F;
        }
        return ticks;
    }

    public static final class Builder {
        private float fadeInTicks;
        private float fadeOutTicks;
        private boolean mirrored;
        private PalMoreFirstPersonOptions firstPersonOptions = PalMoreFirstPersonOptions.DISABLED;
        private boolean quaternionBlend = true;

        private Builder() {
        }

        public Builder fadeInTicks(float fadeInTicks) {
            this.fadeInTicks = fadeInTicks;
            return this;
        }

        public Builder fadeOutTicks(float fadeOutTicks) {
            this.fadeOutTicks = fadeOutTicks;
            return this;
        }

        public Builder mirrored(boolean mirrored) {
            this.mirrored = mirrored;
            return this;
        }

        public Builder firstPersonOptions(PalMoreFirstPersonOptions firstPersonOptions) {
            this.firstPersonOptions = Objects.requireNonNull(firstPersonOptions, "firstPersonOptions");
            return this;
        }

        public Builder quaternionBlend(boolean quaternionBlend) {
            this.quaternionBlend = quaternionBlend;
            return this;
        }

        public PalMorePlayOptions build() {
            return new PalMorePlayOptions(
                    this.fadeInTicks,
                    this.fadeOutTicks,
                    this.mirrored,
                    this.firstPersonOptions,
                    this.quaternionBlend
            );
        }
    }
}
