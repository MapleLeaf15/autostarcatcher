# AutoStarCatcher — 设计文档

> 自动钓鱼模组，使用 Mixin 注入 Star Catcher 小游戏，在甜蜜点到来时自动命中。
> 目标平台：Minecraft Forge 1.20.1，香草纪元 2.7.1 整合包。

---

## 1. 功能概述

- **自动命中甜蜜点**：当 Star Catcher 钓鱼小游戏激活且指针进入绿色甜蜜点区域时，自动触发命中判定
- **一键开关**：默认 V 键切换自动钓鱼开/关，按键可在原版按键设置中更改
- **HUD 状态显示**：屏幕右上角显示当前自动钓鱼状态（开启=绿色，关闭=红色）
- **聊天栏提示**：切换时在聊天栏显示一条提示消息

## 2. 不做的事情（YAGNI）

- 不模拟人类失误率
- 不做 GUI 配置界面（只有按键设置）
- 不做多语言（仅简体中文）
- 不修改 Star Catcher 的其他行为

## 3. 架构

```
autostarcatcher/
├── src/main/java/com/xianren/autostarcatcher/
│   ├── AutoStarCatcher.java            ← @Mod 入口，注册事件
│   ├── AutoFishState.java              ← 开关状态单例，存储是否启用
│   ├── config/
│   │   └── KeyBindings.java            ← 注册按键绑定（默认 V 键）
│   ├── hud/
│   │   └── AutoFishHudOverlay.java     ← Forge 覆盖层，渲染状态文字
│   └── mixin/
│       └── MixinFishingMinigame.java   ← Mixin 注入小游戏的 tick，自动命中
├── src/main/resources/
│   ├── META-INF/mods.toml              ← Forge 模组元信息
│   ├── mixins.autostarcatcher.json     ← Mixin 配置（指定注入的类）
│   └── assets/autostarcatcher/
│       └── lang/zh_cn.json             ← 中文文本
└── build.gradle                        ← ForgeGradle + MixinGradle
```

## 4. 组件设计

### 4.1 AutoStarCatcher（主类）

- `@Mod("autostarcatcher")` 标注
- 在构造器中注册事件监听和按键绑定
- 不涉及复杂初始化

### 4.2 AutoFishState（状态）

- 单例，持有 `boolean enabled` 字段
- 提供 `toggle()` 方法切换状态
- 状态仅在内存中，不持久化（重启游戏后默认关闭）

### 4.3 KeyBindings（按键）

- 注册一个 `KeyMapping`：默认 `V` 键，分类 "AutoStarCatcher"
- 在 `ClientTickEvent` 中检测按键按下，切换 `AutoFishState`
- 切换时通过 `Minecraft.getInstance().player.displayClientMessage()` 发送聊天提示

### 4.4 AutoFishHudOverlay（HUD）

- 监听 `RenderGuiOverlayEvent`（或 Forge 的 HUD 渲染事件）
- 在屏幕右上角（`screenWidth - 120, 10`）绘制半透明背景 + 状态文字
- 开启时：绿色文字 "自动钓鱼: 开启 ✓"
- 关闭时：红色文字 "自动钓鱼: 关闭 ✗"

### 4.5 MixinFishingMinigame（核心 Mixin）

- `@Mixin` 目标：Star Catcher 小游戏的核心类（需反编译确认具体类名）
- `@Inject` 到小游戏的 `tick()` 方法头部
- 逻辑：
  1. 检查 `AutoFishState.isEnabled()` — 未开启则直接返回
  2. 检查小游戏是否激活（是否在钓鱼中）
  3. 获取当前指针角度（pointerAngle）和甜蜜点范围（sweetSpotStart, sweetSpotEnd）
  4. 判断指针是否在甜蜜点内
  5. 如果在甜蜜点内，调用 Star Catcher 的 `onHit()` / `triggerHit()` 等命中方法
- 需要处理环形角度判断（0° = 360° 边界情况）

## 5. 技术细节

### 5.1 Mixin 目标发现

Star Catcher 2.3.x FORGE-1.20.1 的 JAR 需要反编译（使用 JD-GUI 或 Fernflower）来确认：
- 小游戏核心类名（可能的命名：`FishingMinigame`、`MinigameScreen`、`StarcatcherHud` 等）
- tick 方法签名
- 命中方法签名（参数和返回类型）
- 指针、甜蜜点相关字段名

### 5.2 角度重叠判断

指针在表盘上的位置和甜蜜点范围都使用角度表示。判断逻辑：

```java
// 假设 sweetSpot 是 [startAngle, endAngle]，指针当前在 pointerAngle
// 需要处理跨越 0° 边界的情况
boolean isInSweetSpot(float pointer, float start, float end) {
    if (start <= end) {
        return pointer >= start && pointer <= end;
    } else {
        // 跨越 0° 边界
        return pointer >= start || pointer <= end;
    }
}
```

### 5.3 构建配置

```gradle
plugins {
    id 'net.minecraftforge.gradle' version '6.0.+'
    id 'org.spongepowered.mixin' version '0.7.+'
}

mixin {
    add sourceSets.main, "mixins.autostarcatcher.refmap.json"
    config "mixins.autostarcatcher.json"
}
```

## 6. 依赖版本

| 依赖 | 版本 |
|------|------|
| Minecraft | 1.20.1 |
| Forge | 47.2+ |
| Mixin | 0.8.5（Forge 内置） |
| Star Catcher | 2.3.x FORGE-1.20.1 |

## 7. 测试验收

- [ ] 按 V 键切换，聊天栏显示提示，右上角 HUD 颜色变化
- [ ] 开启自动钓鱼后，抛出 Star Catcher 钓竿，鱼上钩时自动命中所有甜蜜点，完美收杆
- [ ] 关闭自动钓鱼后，小游戏恢复原始行为，需要手动按空格
- [ ] 按键可在原版设置 → 按键绑定中看到并自定义
- [ ] 兼容香草纪元 2.7.1 整合包，不与其他模组冲突
