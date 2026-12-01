# PlayerAnimationLibraryMoreRotation

Language: English | [中文](README_zh.md)

PlayerAnimationLibraryMoreRotation is a multi-loader (Fabric / NeoForge / Forge) runtime library that extends Player Animation Library (`playerAnimator` + `bendy-lib` on 1.20.1) and Bendable Cuboids with full 3-axis bend deformation, built-in fade/mirror playback sync, and a dedicated-server-safe pose & socket API for downstream mods.

## Supported Versions (`1.3.0`)

| Minecraft | Loaders | Java | Animation Backend | Bend Library |
| --- | --- | --- | --- | --- |
| `1.20.1` | Fabric / Forge | 17 | `playerAnimator 1.0.2-rc1+1.20` | `bendy-lib 4.0.0` (external) |
| `1.21.1` | Fabric / NeoForge | 21 | `PAL 1.1.6+mc.1.21.1` | `Bendable Cuboids 2.0.0+alpha.1` (bundled) |
| `26.1.2` | Fabric / NeoForge | 25 | `PAL 1.2.9+mc.26.1` | `Bendable Cuboids 2.0.2` (bundled) |
| `26.2` (root) | Fabric / NeoForge | 25 | `PAL 1.2.9+mc.26.2` | `Bendable Cuboids 2.0.4` (bundled) |
| `26.3` | Fabric / NeoForge | 25 | `PAL 1.2.9+mc.26.3` | `Bendable Cuboids 2.1.0` (bundled) |

The root project targets Minecraft `26.2`; other maintained targets live under `versions/<Minecraft>/`. Full dependency and release links are listed in [the version matrix](docs/version-matrix.md).

- On `1.21.1` and `26.x`, matching Bendable Cuboids is bundled via Jar-in-Jar; Player Animation Library (and Fabric API on Fabric) remain required external dependencies.
- On `1.20.1`, `playerAnimator` and `bendy-lib` (plus Fabric API on Fabric) are required external dependencies.
- On `1.21.1`, default EMF player and armor CEM model definitions are included out of the box while keeping EMF's native resource-pack priority for custom player models.

## Features

### 3-Axis Bend & Rendering
- Full 3-axis `bend.rotation` (X/Y/Z), bend-local `bend.position`, `bend.scale`, and custom `bend.pivot` overrides on real player bones (`torso`, `right_arm`, `left_arm`, `right_leg`, `left_leg`).
- Continuous bend mesh deformation with recomputed vertex normals and negative-scale winding preservation for accurate lighting and backface culling.
- Smooth 3-axis bend transitions, channel-mask isolation, and dynamic Molang evaluation (`mochafloats` / PAL Molang 6.2 on `1.21.1`/`26.x`, built-in `PalMoreMolang` on `1.20.1`).
- Held-item (`left_item` / `right_item`) Y/Z rotation fix, skin overlay / armor pose sync, and cape/elytra torso-bend inheritance.
- Automatic JSON keyframe timestamp sorting with full compatibility for legacy scalar `bend: 35` and standard PAL / `playerAnimator` animations.

### Synced Playback, Fade Transitions & Mirroring
- Built-in smooth fade-in, fade-out, interruption quaternion SLERP blending, left/right hand mirroring, and synced first-person display options via `PalMorePlayOptions`.
- Reusable server-to-client playback synchronization (`PalMoreAnimations`, `PalMoreClientAnimations`) with zero boilerplate payload setup for downstream mods.
- Named controller-local keyframe handlers (`PalMoreAnimationController`) for `timeline`, `sound_effects`, and `particle_effects`.

### Cross-Library Pose, Socket & Armor API (`com.kltyton.playeranimationlibrarymorerotation.api.*`)
- Dedicated-server-safe, zero-hard-dependency API surface decoupled from render state.
- `PlayerPoseAccess` & immutable `PlayerPoseSnapshot`: read cached world-space bone poses, matrices, velocities, bend segments (`BendSegmentPose`), and sockets by `Entity`, `UUID`, or `AvatarRenderState`.
- `PlayerBoneSocketRegistry` / `PlayerBoneSocket`: register 6DoF sockets attached to standard bones, bend segments (`torso_bend`, `right_arm_bend`, `left_arm_bend`, `right_leg_bend`, `left_leg_bend`), or held-item bones (`right_item`, `left_item`).
- `PalMoreArmorCompat` / `ArmorSyncHook`: synchronize custom armor models and `ModelPart`s with player bone and bend poses.
- `PalMoreCapabilities` (`supports(...)` / `hasCapability("palmore:...")`) and `PalMoreDiagnostics` (`setEnabled(...)` / `snapshot()`).

## Gradle Dependency

Published Maven Local artifact IDs include the loader and Minecraft version:

```gradle
repositories {
    mavenLocal()
}

dependencies {
    modImplementation "com.kltyton:playeranimationlibrarymorerotation-fabric-26.2:1.3.0"
    // or:
    implementation "com.kltyton:playeranimationlibrarymorerotation-neoforge-26.2:1.3.0"
}
```

## Animation Resource Path

Animations are loaded from:

```text
assets/<namespace>/player_animations/*.json
```

The runtime animation ID is `<namespace>:<key inside the animations object>` (for example, `mob_battle:poison_knife_animation`).

## Bend JSON Format

Write `bend` channels directly on real player bones (`torso`, `right_arm`, `left_arm`, `right_leg`, `left_leg`). Do not export virtual helper bones for runtime use.

### 1. Legacy scalar or 3-axis vector rotation

```json
{
  "bones": {
    "right_arm": {
      "bend": 35
    },
    "torso": {
      "bend": [35, 10, -15]
    }
  }
}
```

### 2. Full bend channels (`rotation`, `position`, `scale`, `pivot`)

```json
{
  "bones": {
    "left_arm": {
      "bend": {
        "pivot": [0, -4, 0],
        "rotation": {
          "0.0": { "post": [0, 0, 0] },
          "0.5": { "post": [95, 60, -50] },
          "1.0": { "post": [0, 0, 0] }
        },
        "position": {
          "0.0": { "post": [0, 0, 0] },
          "0.5": { "post": [2, 1, 0] },
          "1.0": { "post": [0, 0, 0] }
        },
        "scale": {
          "0.0": { "post": [1, 1, 1] },
          "0.5": { "post": [1.25, 0.8, 1] },
          "1.0": { "post": [1, 1, 1] }
        }
      }
    }
  }
}
```

- `post`, `pre`, `vector`, `{"value": ...}`, and Molang string expressions are supported.
- `position` and `pivot` use Minecraft model pixel units (16 px = 1 block).
- `scale` is a multiplier (`1` = original size).

## Playback Sync API

### Server Side

```java
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimations;
import com.kltyton.playeranimationlibrarymorerotation.PalMoreFirstPersonOptions;
import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;
import net.minecraft.resources.Identifier; // ResourceLocation on 1.20.1 / 1.21.1
import net.minecraft.server.level.ServerPlayer;

Identifier animation = Identifier.fromNamespaceAndPath("example", "slash");

// Basic play / stop
PalMoreAnimations.play(serverPlayer, animation);
PalMoreAnimations.stop(serverPlayer);

// Smooth fade-in (2 ticks), fade-out (4 ticks), and left/right mirroring
PalMoreAnimations.play(serverPlayer, animation, 2.0F, 4.0F, true);
PalMoreAnimations.stop(serverPlayer, 4.0F);

// Full options builder (fade, mirror, first-person visibility, quaternion SLERP)
PalMorePlayOptions options = PalMorePlayOptions.builder()
        .fadeInTicks(2.0F)
        .fadeOutTicks(4.0F)
        .mirrored(true)
        .firstPersonOptions(PalMoreFirstPersonOptions.SHOW_ARMS_AND_ITEMS)
        .quaternionBlend(true)
        .build();
PalMoreAnimations.play(serverPlayer, animation, options);
```

### Client Side & Keyframe Controllers

```java
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.client.PalMoreClientAnimations;

Identifier ATTACK_CONTROLLER = Identifier.fromNamespaceAndPath("example", "attack_controller");

PalMoreAnimationController controller = PalMoreAnimationController.create(ATTACK_CONTROLLER)
        .setCustomInstructionKeyframeHandler(s -> {
            if ("runAttack;".equals(s.instructions().replaceAll("\\s+", ""))) {
                // Client-side visual effect
            }
        })
        .setParticleKeyframeHandler(s -> {
            String effect = s.effect();
            String locator = s.locator();
        })
        .setSoundKeyframeHandler(s -> {
            String sound = s.sound();
        });

// Register once during client initialization
PalMoreClientAnimations.registerController(controller);

// Trigger from server with the same controller ID
PalMoreAnimations.play(serverPlayer, animation, ATTACK_CONTROLLER, options);
```

See [docs/playback_api.md](docs/playback_api.md) for full playback, pose snapshot, socket, armor compatibility, and diagnostics examples.

## Network Payload

Clientbound payload ID: `playeranimationlibrarymorerotation:player_animation`

Fields:
- `avatarEntityId: VarInt`
- `animationId: Identifier` (`ResourceLocation` on `1.20.1` / `1.21.1`)
- `stop: Boolean`
- `controllerId: Identifier` (`ResourceLocation` on `1.20.1` / `1.21.1`)
- `fadeInTicks: Float`
- `fadeOutTicks: Float`
- `mirrored: Boolean`
- `firstPersonMask: Byte`
- `quaternionBlend: Boolean`

Downstream mods do not need to register this payload or its client receiver.

## Entrypoints

- Fabric main: `com.kltyton.playeranimationlibrarymorerotation.fabric.PlayeranimationlibrarymorerotationFabric`
- Fabric client: `com.kltyton.playeranimationlibrarymorerotation.fabric.client.PlayeranimationlibrarymorerotationFabricClient`
- NeoForge mod: `com.kltyton.playeranimationlibrarymorerotation.neoforge.PlayeranimationlibrarymorerotationNeoForge`
- NeoForge client: `com.kltyton.playeranimationlibrarymorerotation.neoforge.PlayeranimationlibrarymorerotationNeoForgeClient`

## Documentation

- [Playback, Pose & Socket API](docs/playback_api.md)
- [Version Matrix](docs/version-matrix.md)
- [Implementation Overview](docs/implementation.md)

## Build

```powershell
.\gradlew.bat build
.\gradlew.bat :fabric:runClient
.\gradlew.bat :neoforge:runClient
```
