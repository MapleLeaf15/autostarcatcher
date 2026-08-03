# AutoStarCatcher 🎣⭐

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green)](https://www.minecraft.net/)
[![Forge](https://img.shields.io/badge/Forge-47.3.0-orange)](https://files.minecraftforge.net/)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

一个为 [Star Catcher（捕星者）](https://www.mcmod.cn/class/16003.html) 模组设计的 Minecraft Forge 辅助模组，提供**自动钓鱼**功能，能自动命中钓鱼小游戏中的甜蜜点（Sweet Spot）。

> A Minecraft Forge 1.20.1 client-side mod that automates the Star Catcher fishing minigame — auto-hits sweet spots so you can AFK fish.

---

## ✨ 功能 / Features

- 🎯 **自动命中甜蜜点** — 通过 Mixin 注入钓鱼小游戏，指针进入甜蜜点区域时自动点击，精准命中
- 🔄 **全自动钓鱼循环** — 自动抛竿 → 检测鱼咬钩 → 自动收线触发小游戏 → 自动命中 → 自动收竿 → 重新抛竿
- 💎 **宝藏优先模式** — 优先命中宝藏甜蜜点，没有宝藏时才命中普通鱼点。可配置阈值：进度达到阈值后只打宝藏
- ⚙️ **可视化配置面板** — 按 **V 键**打开 GUI 配置界面，包含多个开关和数值调节
- 📦 **纯客户端** — 不需要在服务端安装

---

## 📋 前置要求 / Requirements

| 组件 | 版本 |
|------|------|
| Minecraft | **1.20.1** |
| Forge | **47.2+** (推荐 47.3.0) |
| Star Catcher（捕星者） | **2.3.x** FORGE-1.20.1 |
| Java | **17+** |

> ⚠️ 需要 **Star Catcher** 模组作为前置依赖，请先安装。

---

## 📥 安装 / Installation

### 方式一：直接下载 JAR

1. 前往 [Releases](https://github.com/xianren/autostarcatcher/releases) 下载最新版 `autostarcatcher-1.0.0.jar`
2. 放入 Minecraft 的 `mods` 文件夹
3. 确保 `mods` 文件夹中已安装 **Star Catcher** 模组
4. 启动游戏

### 方式二：从源码构建

```bash
# 克隆仓库
git clone https://github.com/xianren/autostarcatcher.git
cd autostarcatcher

# 下载 Star Catcher 的 JAR 文件放到 libs/ 目录
mkdir libs
# 将 starcatcher-2.3.x-forge-1.20.1.jar 放入 libs/ 目录

# 构建
./gradlew build
# Windows: gradlew.bat build
```

构建产物在 `build/libs/autostarcatcher-1.0.0.jar`。

> ℹ️ `libs/starcatcher.jar` 不会随仓库分发。你需要自行将 Star Catcher 的 JAR 文件放入 `libs/` 目录后构建。

---

## 🎮 使用方法 / How to Use

### 基本操作

| 按键 | 功能 |
|------|------|
| **V** | 打开/关闭配置面板 |
| - | 在配置面板中调节各项参数 |

### 使用流程

1. 进入游戏，手持钓鱼竿（Star Catcher 模组的钓竿）
2. 按 **V 键** 打开配置面板
3. 打开 **自动钓鱼** 开关
4. 可选：开启 **宝藏优先** 模式
5. 关闭面板，模组会自动完成：抛竿 → 等鱼咬钩 → 收线 → 命中甜蜜点 → 收竿 → 冷却 → 重新抛竿

### 自动钓鱼状态提示

开启/关闭自动钓鱼时，屏幕上方会显示 action bar 消息提示当前状态。

---

## ⚙️ 配置说明 / Configuration

按 **V 键** 打开配置面板，可调节以下选项：

| 设置项 | 默认值 | 说明 |
|--------|--------|------|
| **自动钓鱼** | 关闭 | 总开关，控制是否启用自动钓鱼 |
| **宝藏优先** | 关闭 | 开启后优先命中宝藏甜蜜点 |
| **宝藏阈值** | 80% | 宝藏优先模式下，进度达此值后只打宝藏 |
| **最小重抛延迟** | 30 ticks (1.5s) | 收竿后重新抛竿的最小冷却时间 |
| **最大重抛延迟** | 60 ticks (3.0s) | 收竿后重新抛竿的最大冷却时间（随机取值） |

> 💡 **宝藏阈值**的工作原理：当宝藏优先开启且当前有宝藏甜蜜点时，如果进度低于阈值 → 正常打所有甜蜜点以积累进度；进度达到阈值后 → 只打宝藏，在普通鱼点上"停手"等待指针转到宝藏位置。

---

## 🏗️ 构建 / Build

```bash
# 清理构建
./gradlew clean

# 构建 JAR
./gradlew build

# 输出: build/libs/autostarcatcher-1.0.0.jar
```

### 技术栈

- Java 17
- ForgeGradle 6.0+
- Mixin 0.8.5
- SpongePowered Mixin Gradle 0.7+

---

## 📁 项目结构 / Project Structure

```
autostarcatcher/
├── src/main/java/com/xianren/autostarcatcher/
│   ├── AutoStarCatcher.java          # @Mod 主入口
│   ├── AutoFishState.java            # 单例状态管理
│   ├── AutoFishHandler.java          # 全自动钓鱼循环
│   ├── config/
│   │   ├── ConfigScreen.java         # 配置 GUI
│   │   └── KeyBindings.java          # 按键绑定
│   ├── hud/
│   │   └── AutoFishHudOverlay.java   # HUD 覆盖层（已禁用）
│   └── mixin/
│       └── MixinFishingMinigame.java  # 核心 Mixin：自动命中甜蜜点
├── src/main/resources/
│   ├── META-INF/mods.toml            # Forge 模组元数据
│   ├── mixins.autostarcatcher.json   # Mixin 配置
│   └── assets/autostarcatcher/lang/  # 语言文件
├── libs/                             # 第三方 JAR（不随仓库分发）
├── build.gradle
├── settings.gradle
└── gradle.properties
```

---

## 📄 许可证 / License

本项目采用 **MIT** 许可证。详见 [LICENSE](LICENSE)。

---

## 🙏 致谢 / Credits

- [Star Catcher（捕星者）](https://www.mcmod.cn/class/16003.html) — 钓鱼小游戏玩法由该模组提供
- [Minecraft Forge](https://files.minecraftforge.net/) — 模组加载框架
- [Mixin](https://github.com/SpongePowered/Mixin) — 字节码注入框架
