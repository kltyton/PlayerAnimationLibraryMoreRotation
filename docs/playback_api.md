# PAL playback sync API

This library exposes a small PlayerAnimationLibrary playback API so downstream
mods do not need to copy their own payload, server broadcaster, or client
receiver.

## Payload

Clientbound payload id:

```text
playeranimationlibrarymorerotation:player_animation
```

Payload fields:

```text
avatarEntityId: VarInt
animationId: Identifier (ResourceLocation on 1.20.1 / 1.21.1)
stop: Boolean
controllerId: Identifier (ResourceLocation on 1.20.1 / 1.21.1)
fadeInTicks: Float
fadeOutTicks: Float
mirrored: Boolean
firstPersonMask: Byte
quaternionBlend: Boolean
```

The entity id is only meaningful inside the current client dimension. The
server API therefore broadcasts only to viewers in the same server level as the
animated player.

## Fade transitions, mirroring, and `PalMorePlayOptions` (1.3.0)

Use `PalMorePlayOptions` (or the convenience overloads) to play or stop animations
with smooth fade-in, fade-out, interruption blending, left/right hand mirroring, and
synced first-person display flags—without attaching custom modifiers or custom packets:

```java
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimations;
import com.kltyton.playeranimationlibrarymorerotation.PalMoreFirstPersonOptions;
import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;

// Convenience overload: fadeInTicks=2, fadeOutTicks=4, mirrored=true
PalMoreAnimations.play(serverPlayer, animationId, 2.0F, 4.0F, true);

// Builder with first-person flags
PalMorePlayOptions options = PalMorePlayOptions.builder()
        .fadeInTicks(2.0F)
        .fadeOutTicks(4.0F)
        .mirrored(true)
        .firstPersonOptions(PalMoreFirstPersonOptions.SHOW_ARMS_AND_ITEMS)
        .build();
PalMoreAnimations.play(serverPlayer, animationId, options);

// Smooth stop fade-out
PalMoreAnimations.stop(serverPlayer, 4.0F);
```

`PalMoreClientAnimations.playLocal(...)`, `stopLocal(avatar, fadeOutTicks)`, and
`isMirrored(avatar)` provide the symmetric client-side entry points.

## Pose snapshot, sockets, armor compat, capabilities, and diagnostics (1.3.0)

All classes under `com.kltyton.playeranimationlibrarymorerotation.api.*` are safe to
load on dedicated servers and introduce zero hard dependencies on downstream libraries:

- **`PlayerPoseAccess`**: query cached immutable `PlayerPoseSnapshot` by `Entity`, `UUID`, or `AvatarRenderState` (`getSnapshot`, `getRenderStateSnapshot`, `sampleSocket`, `getBendSegment`, `addPoseListener`).
- **`PlayerPoseSnapshot`**: exposes `bonePose(name)`, `boneWorldMatrix(name)`, `boneWorldPosition(name)`, `boneWorldVelocity(name)`, `bendSegmentPose(name)`, and `socketWorldPose(name)` in right-handed Y-up world coordinates.
- **`PlayerBoneSocketRegistry`**: register custom 6DoF sockets anchored to any standard bone, bend segment (`torso_bend`, `right_arm_bend`, `left_arm_bend`, `right_leg_bend`, `left_leg_bend`), or held-item bone (`right_item`, `left_item`).
- **`PalMoreArmorCompat` / `ArmorSyncHook`**: synchronize third-party armor models or individual `ModelPart`s with the player's cached snapshot.
- **`PalMoreCapabilities`**: query supported features via `supports(PalMoreCapability)` or `hasCapability("palmore:<id>")` (e.g. `palmore:render_state_snapshot`, `palmore:playback_fade_and_mirror`, `palmore:cross_library_pose_api`).
- **`PalMoreDiagnostics`**: toggleable runtime performance counters (`setEnabled(boolean)`, `snapshot()`).

## Initialization

The library registers its clientbound payload codec and client receiver from each loader's entrypoint:

- Fabric main: `com.kltyton.playeranimationlibrarymorerotation.fabric.PlayeranimationlibrarymorerotationFabric`
- Fabric client: `com.kltyton.playeranimationlibrarymorerotation.fabric.client.PlayeranimationlibrarymorerotationFabricClient`
- NeoForge mod: `com.kltyton.playeranimationlibrarymorerotation.neoforge.PlayeranimationlibrarymorerotationNeoForge`
- NeoForge client: `com.kltyton.playeranimationlibrarymorerotation.neoforge.PlayeranimationlibrarymorerotationNeoForgeClient`

Downstream mods that depend on this mod do not need to register this payload or receiver again.

## Animation resources

PlayerAnimationLibrary still loads animation JSON from:

```text
assets/<namespace>/player_animations/*.json
```

The runtime animation id is:

```text
<resource namespace>:<key under the top-level animations object>
```

For example, if a downstream mod `mob_battle` has:

```text
assets/mob_battle/player_animations/poison_knife_animation.json
```

and the JSON contains:

```json
{
  "animations": {
    "poison_knife_animation": {}
  }
}
```

then the animation id is:

```text
mob_battle:poison_knife_animation
```

## Server API

Use the common API from server-side item, skill, event, or command logic:

```java
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimations;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

Identifier animation = Identifier.fromNamespaceAndPath("mob_battle", "poison_knife_animation");

PalMoreAnimations.play((ServerPlayer) player, animation);
PalMoreAnimations.stop((ServerPlayer) player);
```

`play` and `stop` send to every same-dimension viewer that reports support for
`playeranimationlibrarymorerotation:player_animation`.

The two-argument `play` method uses the default controller. To select a
controller for keyframe handling, pass a PalMore controller or a controller id:

```java
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimations;
import net.minecraft.resources.Identifier;

Identifier animation = Identifier.fromNamespaceAndPath("mob_battle", "poison_knife_animation");
Identifier controllerId = Identifier.fromNamespaceAndPath("mob_battle", "attack_controller");
PalMoreAnimationController controller = PalMoreAnimationController.create(controllerId);

PalMoreAnimations.play((ServerPlayer) player, animation, controller);
```

Only the controller id is sent over the network. Java lambdas are not serialized
to remote clients. Do not rely on
`PalMoreAnimations.play(...).setCustomInstructionKeyframeHandler(...)` on a
dedicated server to install client handlers. Register the same controller id
from client initialization before the server triggers the animation.

## Client API

Use the client API only from client code:

```java
import com.kltyton.playeranimationlibrarymorerotation.client.PalMoreClientAnimations;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;

PalMoreClientAnimations.playLocal(avatar, Identifier.fromNamespaceAndPath("mob_battle", "poison_knife_animation"));
PalMoreClientAnimations.stopLocal(avatar);
```

Optional first-person rendering flags are provided by
`PalMoreFirstPersonOptions`:

```java
PalMoreClientAnimations.playLocal(
        avatar,
        animation,
        PalMoreFirstPersonOptions.SHOW_ARMS_AND_ITEMS
);
```

First-person display flags (`PalMoreFirstPersonOptions`) can also be synced from the
server via `PalMorePlayOptions.builder().firstPersonOptions(...)` (encoded in the
payload's `firstPersonMask` byte).

## Keyframe controller API

PAL already parses Blockbench/Bedrock effect tracks:

```json
{
  "timeline": {
    "0.3333": "runAttack;"
  }
}
```

PAL stores those as custom instruction keyframes. It also parses
`sound_effects` and `particle_effects`. PalMore exposes controller-local
handlers for the three PAL keyframe streams:

```java
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.client.PalMoreClientAnimations;
import net.minecraft.resources.Identifier;

public static final Identifier ATTACK_CONTROLLER =
        Identifier.fromNamespaceAndPath("mob_battle", "attack_controller");

public static final PalMoreAnimationController ATTACK_PLAYBACK =
        PalMoreAnimationController.create(ATTACK_CONTROLLER)
                .setCustomInstructionKeyframeHandler(s -> {
                    String instruction = s.instructions().replaceAll("\\s+", "");
                    if ("runAttack;".equals(instruction)) {
                        // client-side visual or client packet request here
                    }
                })
                .setParticleKeyframeHandler(s -> {
                    String effect = s.effect();
                    String locator = s.locator();
                    String script = s.script();
                })
                .setSoundKeyframeHandler(s -> {
                    String sound = s.sound();
                });

public static void onClientInit() {
    PalMoreClientAnimations.registerController(ATTACK_PLAYBACK);
}
```

When the server plays with this id:

```java
PalMoreAnimations.play((ServerPlayer) player, animation, ATTACK_PLAYBACK);
```

the receiving client resolves `mob_battle:attack_controller` from its local
registry and installs that controller's handlers before triggering the PAL
animation.

Direct local playback can also chain the handler setup:

```java
PalMoreClientAnimations.playLocal(avatar, animation, PalMoreAnimationController.create(ATTACK_CONTROLLER))
        .setCustomInstructionKeyframeHandler(s -> {
            String instruction = s.keyframeData().getInstructions().replaceAll("\\s+", "");
            if ("runAttack;".equals(instruction)) {
                // local-only action
            }
        });
```

Void handlers consume the keyframe and return `EventResult.SUCCESS`
internally. If a mod wants PAL's global handler to continue after its controller
handler, use the return-value overload and explicitly return `EventResult.PASS`.
This matters most for `sound_effects`, because PAL registers a global sound
handler by default.

## Mob Battle replacement notes

Mob Battle can replace:

```java
ModPlayerAnimationServerHandler.play((ServerPlayer) player, animationId);
ModPlayerAnimationServerHandler.stop((ServerPlayer) player);
```

with:

```java
PalMoreAnimations.play((ServerPlayer) player, animationId);
PalMoreAnimations.stop((ServerPlayer) player);
```

After depending on this library, Mob Battle can remove its generic PAL pieces:

- `ModPlayerAnimationClientHandler`
- `ModPlayerAnimationServerHandler`
- `PlayerAnimationPayload`
- the `PlayerAnimationPayload` registration in `ModPackets`
- the `PlayerAnimationPayload` receiver in `ClientPlayNetwork`

Keep Mob Battle project-specific logic in Mob Battle, including items, skills,
BGM, boss bars, permissions, configs, and GeckoLib player replacement rendering.
