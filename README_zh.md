# PlayerAnimationLibraryMoreRotation

语言：[English](README.md) | 中文

PlayerAnimationLibraryMoreRotation 是一个面向 Fabric / NeoForge / Forge 多加载器的玩家动画运行时扩展库。它在 Player Animation Library（`1.20.1` 为 `playerAnimator` + `bendy-lib`）与 Bendable Cuboids 之上提供完整的三轴 bend 变形、内置淡入淡出与镜像同步播放，以及专服安全的跨库姿态与骨骼挂点 API。

## 支持版本（`1.3.0`）

| Minecraft | 加载器 | Java | 动画后端 | 弯曲库 |
| --- | --- | --- | --- | --- |
| `1.20.1` | Fabric / Forge | 17 | `playerAnimator 1.0.2-rc1+1.20` | `bendy-lib 4.0.0`（外部前置） |
| `1.21.1` | Fabric / NeoForge | 21 | `PAL 1.1.6+mc.1.21.1` | `Bendable Cuboids 2.0.0+alpha.1`（内置） |
| `26.1.2` | Fabric / NeoForge | 25 | `PAL 1.2.9+mc.26.1` | `Bendable Cuboids 2.0.2`（内置） |
| `26.2`（根项目） | Fabric / NeoForge | 25 | `PAL 1.2.9+mc.26.2` | `Bendable Cuboids 2.0.4`（内置） |
| `26.3` | Fabric / NeoForge | 25 | `PAL 1.2.9+mc.26.3` | `Bendable Cuboids 2.1.0`（内置） |

根项目对应 Minecraft `26.2`；其他活跃版本位于 `versions/<Minecraft版本>/` 下，完整依赖与发布索引见[版本表](docs/version-matrix.md)。

- `1.21.1` 与 `26.x` 已通过 Jar-in-Jar 内置匹配版本的 Bendable Cuboids；Player Animation Library（Fabric 侧另需 Fabric API）仍为必需外部前置。
- `1.20.1` 需安装 `playerAnimator` 与 `bendy-lib`（Fabric 侧另需 Fabric API）。
- `1.21.1` 内置默认玩家与盔甲 EMF 模型定义，开箱即用，同时保留 EMF 原有的自定义玩家模型资源包优先级。

## 核心功能

### 三轴 Bend 与渲染增强
- 在真实玩家骨骼（`torso`、`right_arm`、`left_arm`、`right_leg`、`left_leg`）上支持完整三轴 `bend.rotation`（X/Y/Z）、`bend.position`、`bend.scale` 及自定义弯曲支点 `bend.pivot`。
- 连续弯曲网格变形，同步重算变形面法线并在负缩放/镜像下保持正确绕序，避免着色异常或背面剔除翻转。
- 平滑三轴弯曲过渡、通道掩码隔离与动态 Molang 表达式求值（`1.21.1`/`26.x` 使用 PAL Molang 6.2，`1.20.1` 内置 `PalMoreMolang`）。
- 补齐 `left_item` / `right_item` 手持物品 Y/Z 轴旋转，同步皮肤外层、盔甲姿态以及披风/鞘翅对躯干弯曲的继承。
- 自动按时间戳排序 JSON keyframe，完整兼容旧版标量 `bend: 35` 及原版 PAL / `playerAnimator` 动画。

### 同步播放、淡入淡出与镜像
- 内置 `PalMorePlayOptions`：原生支持平滑淡入（`fadeInTicks`）、淡出（`fadeOutTicks`）、打断四元数 SLERP 过渡、左右手镜像（`mirrored`）与第一人称显示掩码网络同步。
- 复用式服务端广播与客户端收包播放入口（`PalMoreAnimations`、`PalMoreClientAnimations`），下游模组无需重复编写网络包样板。
- 命名控制器级关键帧处理器（`PalMoreAnimationController`），支持 `timeline`、`sound_effects` 与 `particle_effects`。

### 跨库姿态、骨骼挂点与盔甲兼容 API（`com.kltyton.playeranimationlibrarymorerotation.api.*`）
- 全量 API 专服可安全加载，对下游生态库零硬依赖，并与 `RenderState` 抽取/绘制阶段解耦。
- `PlayerPoseAccess` 与不可变 `PlayerPoseSnapshot`：按 `Entity`、`UUID` 或 `AvatarRenderState` 读取玩家骨骼世界姿态、矩阵、速度、弯曲分段姿态（`BendSegmentPose`）与挂点世界位姿。
- `PlayerBoneSocketRegistry` / `PlayerBoneSocket`：在任意标准骨骼、弯曲分段（`torso_bend`、`right_arm_bend`、`left_arm_bend`、`right_leg_bend`、`left_leg_bend`）或手持骨骼（`right_item`、`left_item`）上注册 6DoF 挂点。
- `PalMoreArmorCompat` / `ArmorSyncHook`：将自定义盔甲模型或独立 `ModelPart` 与玩家动画及弯曲姿态同步。
- `PalMoreCapabilities`（`supports(...)` / `hasCapability("palmore:...")`）与 `PalMoreDiagnostics`（`setEnabled(...)` / `snapshot()`）。

## Gradle 依赖

发布到 Maven Local 的 artifact ID 包含加载器与 Minecraft 版本：

```gradle
repositories {
    mavenLocal()
}

dependencies {
    modImplementation "com.kltyton:playeranimationlibrarymorerotation-fabric-26.2:1.3.0"
    // 或：
    implementation "com.kltyton:playeranimationlibrarymorerotation-neoforge-26.2:1.3.0"
}
```

## 动画资源路径

动画仍按 PAL 规则放置于：

```text
assets/<namespace>/player_animations/*.json
```

运行时动画 ID 为 `<namespace>:<animations 对象中的键名>`（例如 `mob_battle:poison_knife_animation`）。

## Bend JSON 格式

仅在真实玩家骨骼（`torso`、`right_arm`、`left_arm`、`right_leg`、`left_leg`）上编写 `bend` 通道，不要将辅助弯曲骨骼导出到运行时动画文件中。

### 1. 旧版标量或三轴向量旋转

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

### 2. 完整弯曲通道（`rotation`、`position`、`scale`、`pivot`）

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

- 支持 `post`、`pre`、`vector`、`{"value": ...}` 以及 Molang 字符串表达式。
- `position` 与 `pivot` 沿用 Minecraft 模型像素单位（16 px = 1 方块）。
- `scale` 为倍率，`1` 表示原始尺寸。

## 播放同步 API

### 服务端

```java
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimations;
import com.kltyton.playeranimationlibrarymorerotation.PalMoreFirstPersonOptions;
import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;
import net.minecraft.resources.Identifier; // 1.20.1 / 1.21.1 为 ResourceLocation
import net.minecraft.server.level.ServerPlayer;

Identifier animation = Identifier.fromNamespaceAndPath("example", "slash");

// 基础播放与停止
PalMoreAnimations.play(serverPlayer, animation);
PalMoreAnimations.stop(serverPlayer);

// 平滑淡入（2 ticks）、淡出（4 ticks）与左右手镜像
PalMoreAnimations.play(serverPlayer, animation, 2.0F, 4.0F, true);
PalMoreAnimations.stop(serverPlayer, 4.0F);

// 完整选项构建器（淡入淡出、镜像、第一人称可见性、四元数 SLERP 过渡）
PalMorePlayOptions options = PalMorePlayOptions.builder()
        .fadeInTicks(2.0F)
        .fadeOutTicks(4.0F)
        .mirrored(true)
        .firstPersonOptions(PalMoreFirstPersonOptions.SHOW_ARMS_AND_ITEMS)
        .quaternionBlend(true)
        .build();
PalMoreAnimations.play(serverPlayer, animation, options);
```

### 客户端与关键帧控制器

```java
import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.client.PalMoreClientAnimations;

Identifier ATTACK_CONTROLLER = Identifier.fromNamespaceAndPath("example", "attack_controller");

PalMoreAnimationController controller = PalMoreAnimationController.create(ATTACK_CONTROLLER)
        .setCustomInstructionKeyframeHandler(s -> {
            if ("runAttack;".equals(s.instructions().replaceAll("\\s+", ""))) {
                // 客户端视觉表现逻辑
            }
        })
        .setParticleKeyframeHandler(s -> {
            String effect = s.effect();
            String locator = s.locator();
        })
        .setSoundKeyframeHandler(s -> {
            String sound = s.sound();
        });

// 客户端初始化阶段注册一次
PalMoreClientAnimations.registerController(controller);

// 服务端使用相同 controller ID 触发
PalMoreAnimations.play(serverPlayer, animation, ATTACK_CONTROLLER, options);
```

更多播放、姿态快照、骨骼挂点、盔甲同步与诊断接口见 [docs/playback_api.md](docs/playback_api.md)。

## 网络 Payload

Clientbound payload ID：`playeranimationlibrarymorerotation:player_animation`

字段：
- `avatarEntityId: VarInt`
- `animationId: Identifier`（`1.20.1` / `1.21.1` 为 `ResourceLocation`）
- `stop: Boolean`
- `controllerId: Identifier`（`1.20.1` / `1.21.1` 为 `ResourceLocation`）
- `fadeInTicks: Float`
- `fadeOutTicks: Float`
- `mirrored: Boolean`
- `firstPersonMask: Byte`
- `quaternionBlend: Boolean`

下游模组无需重复注册该 payload 或客户端接收器。

## 初始化入口

- Fabric 主入口：`com.kltyton.playeranimationlibrarymorerotation.fabric.PlayeranimationlibrarymorerotationFabric`
- Fabric 客户端入口：`com.kltyton.playeranimationlibrarymorerotation.fabric.client.PlayeranimationlibrarymorerotationFabricClient`
- NeoForge 入口：`com.kltyton.playeranimationlibrarymorerotation.neoforge.PlayeranimationlibrarymorerotationNeoForge`
- NeoForge 客户端入口：`com.kltyton.playeranimationlibrarymorerotation.neoforge.PlayeranimationlibrarymorerotationNeoForgeClient`

## 文档导航

- [播放同步、姿态快照与挂点 API](docs/playback_api.md)
- [版本矩阵与依赖表](docs/version-matrix.md)
- [实现架构说明](docs/implementation.md)

## 构建与运行

```powershell
.\gradlew.bat build
.\gradlew.bat :fabric:runClient
.\gradlew.bat :neoforge:runClient
```
