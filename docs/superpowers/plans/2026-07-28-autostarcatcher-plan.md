# AutoStarCatcher Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a Forge 1.20.1 client-side mod that uses Mixin to auto-hit sweet spots in the Star Catcher fishing minigame, toggled by a keybind with a HUD indicator.

**Architecture:** Five files in a single package `com.xianren.autostarcatcher`: a `@Mod` entry point, a state singleton, a keybinding registrar, a Forge HUD overlay, and one Mixin targeting Star Catcher's minigame tick. The Mixin checks `AutoFishState.enabled` each tick and calls the minigame's own hit method when the pointer is inside the sweet spot.

**Tech Stack:** Java 17, Forge 1.20.1 (47.2+), Mixin 0.8.5, ForgeGradle 6.0+

---

### Task 1: Initialize Gradle project

**Files:**
- Create: `autostarcatcher/build.gradle`
- Create: `autostarcatcher/settings.gradle`
- Create: `autostarcatcher/gradle.properties`

- [ ] **Step 1: Create `settings.gradle`**

```gradle
pluginManagement {
    repositories {
        gradlePluginPortal()
        maven { url = 'https://maven.minecraftforge.net/' }
    }
}

plugins {
    id 'org.gradle.toolchains.foojay-resolver-convention' version '0.7.0'
}
```

- [ ] **Step 2: Create `gradle.properties`**

```properties
org.gradle.jvmargs=-Xmx3G
org.gradle.daemon=false

mod_version=1.0.0
mod_group_id=com.xianren
mod_id=autostarcatcher
minecraft_version=1.20.1

mapping_channel=parchment
mapping_version=2023.09.03-1.20.1
```

- [ ] **Step 3: Create `build.gradle`**

```gradle
plugins {
    id 'eclipse'
    id 'idea'
    id 'maven-publish'
    id 'net.minecraftforge.gradle' version '[6.0,6.2)'
    id 'org.spongepowered.mixin' version '0.7.+'
}

version = mod_version
group = mod_group_id

base {
    archivesName = mod_id
}

java.toolchain.languageVersion = JavaLanguageVersion.of(17)

println "Java: ${System.getProperty 'java.version'}, JVM: ${System.getProperty 'java.vm.version'} (${System.getProperty 'java.vendor'}), Arch: ${System.getProperty 'os.arch'}"

minecraft {
    mappings channel: mapping_channel, version: mapping_version

    runs {
        client {
            workingDirectory project.file('run')
            property 'forge.logging.markers', 'REGISTRIES'
            property 'forge.logging.console.level', 'debug'
            property 'forge.enabledGameTestNamespaces', mod_id
            mods {
                "${mod_id}" {
                    source sourceSets.main
                }
            }
        }
    }
}

sourceSets.main.resources { srcDir 'src/generated/resources' }

repositories {
}

dependencies {
    minecraft 'net.minecraftforge:forge:1.20.1-47.2.0'
    annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'
}

mixin {
    add sourceSets.main, 'mixins.autostarcatcher.refmap.json'
    config 'mixins.autostarcatcher.json'
}

jar {
    manifest {
        attributes([
            "Specification-Title"     : "autostarcatcher",
            "Specification-Vendor"    : "xianren",
            "Specification-Version"   : "1",
            "Implementation-Title"    : project.name,
            "Implementation-Version"  : project.jar.archiveVersion,
            "Implementation-Vendor"   : "xianren",
        ])
    }
}

jar.finalizedBy('reobfJar')

publishing {
    publications {
        mavenJava(MavenPublication) {
            artifact jar
        }
    }
    repositories {
        maven {
            url "file://${project.projectDir}/mcmodsrepo"
        }
    }
}

tasks.withType(JavaCompile).configureEach {
    options.encoding = 'UTF-8'
}
```

- [ ] **Step 4: Initialize Gradle wrapper**

Run:
```bash
cd ~/autostarcatcher
gradle wrapper
```

Expected: `gradlew` and `gradlew.bat` created, `gradle/wrapper/` directory created.

- [ ] **Step 5: Create directory structure**

Run:
```bash
mkdir -p src/main/java/com/xianren/autostarcatcher/config
mkdir -p src/main/java/com/xianren/autostarcatcher/hud
mkdir -p src/main/java/com/xianren/autostarcatcher/mixin
mkdir -p src/main/resources/META-INF
mkdir -p src/main/resources/assets/autostarcatcher/lang
```

---

### Task 2: Create `pack.mcmeta` and `mods.toml`

**Files:**
- Create: `autostarcatcher/src/main/resources/pack.mcmeta`
- Create: `autostarcatcher/src/main/resources/META-INF/mods.toml`

- [ ] **Step 1: Create `pack.mcmeta`**

```json
{
    "pack": {
        "description": "AutoStarCatcher resources",
        "pack_format": 15
    }
}
```

- [ ] **Step 2: Create `mods.toml`**

```toml
modLoader = "javafml"
loaderVersion = "[47,)"
license = "MIT"

[[mods]]
modId = "autostarcatcher"
version = "${file.jarVersion}"
displayName = "AutoStarCatcher"
logoFile = ""
credits = "xianren"
authors = "xianren"
description = '''
Auto-hit sweet spots in the Star Catcher fishing minigame.
Press V (configurable) to toggle auto-fishing on/off.
'''

[[dependencies.autostarcatcher]]
    modId = "forge"
    mandatory = true
    versionRange = "[47,)"
    ordering = "NONE"
    side = "CLIENT"

[[dependencies.autostarcatcher]]
    modId = "minecraft"
    mandatory = true
    versionRange = "[1.20.1,1.21)"
    ordering = "NONE"
    side = "CLIENT"

[[mixins]]
    config = "mixins.autostarcatcher.json"
```

---

### Task 3: Create language file and Mixin config JSON

**Files:**
- Create: `autostarcatcher/src/main/resources/assets/autostarcatcher/lang/zh_cn.json`
- Create: `autostarcatcher/src/main/resources/mixins.autostarcatcher.json`

- [ ] **Step 1: Create `zh_cn.json`**

```json
{
    "key.autostarcatcher.toggle": "切换自动钓鱼",
    "category.autostarcatcher": "AutoStarCatcher",
    "autostarcatcher.enabled": "自动钓鱼已开启",
    "autostarcatcher.disabled": "自动钓鱼已关闭",
    "autostarcatcher.hud.on": "自动钓鱼: 开启 ✓",
    "autostarcatcher.hud.off": "自动钓鱼: 关闭 ✗"
}
```

- [ ] **Step 2: Create `mixins.autostarcatcher.json`**

```json
{
    "required": true,
    "minVersion": "0.8",
    "package": "com.xianren.autostarcatcher.mixin",
    "compatibilityLevel": "JAVA_17",
    "refmap": "mixins.autostarcatcher.refmap.json",
    "client": [
        "MixinFishingMinigame"
    ],
    "injectors": {
        "defaultRequire": 1
    }
}
```

---

### Task 4: Create `AutoFishState` — the toggle state singleton

**Files:**
- Create: `autostarcatcher/src/main/java/com/xianren/autostarcatcher/AutoFishState.java`

- [ ] **Step 1: Write `AutoFishState.java`**

```java
package com.xianren.autostarcatcher;

/**
 * Singleton holding the auto-fishing enabled/disabled state.
 * Reset to false on game restart (not persisted).
 */
public class AutoFishState {

    private static final AutoFishState INSTANCE = new AutoFishState();
    private boolean enabled = false;

    private AutoFishState() {}

    public static AutoFishState getInstance() {
        return INSTANCE;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void toggle() {
        this.enabled = !this.enabled;
    }
}
```

- [ ] **Step 2: Verify compilation**

Run:
```bash
cd ~/autostarcatcher
./gradlew compileJava
```

Expected: BUILD SUCCESSFUL (only this file compiles, no main class yet).

---

### Task 5: Create `KeyBindings` — keybinding registration and handler

**Files:**
- Create: `autostarcatcher/src/main/java/com/xianren/autostarcatcher/config/KeyBindings.java`

- [ ] **Step 1: Write `KeyBindings.java`**

```java
package com.xianren.autostarcatcher.config;

import com.mojang.blaze3d.platform.InputConstants;
import com.xianren.autostarcatcher.AutoFishState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class KeyBindings {

    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
            "key.autostarcatcher.toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "category.autostarcatcher"
    );

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_KEY);
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(KeyBindings::onKeyInput);
    }

    private static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (TOGGLE_KEY.consumeClick()) {
            AutoFishState state = AutoFishState.getInstance();
            state.toggle();

            String translationKey = state.isEnabled()
                    ? "autostarcatcher.enabled"
                    : "autostarcatcher.disabled";
            mc.player.displayClientMessage(Component.translatable(translationKey), true);
        }
    }
}
```

> Note: `@SubscribeEvent` on `onRegisterKeyMappings` is a static Forge event subscriber (mod bus), while `init()` registers on the Forge event bus for `InputEvent.Key`. The mod bus subscriber is auto-registered by the `@Mod.EventBusSubscriber` annotation.

- [ ] **Step 2: Verify compilation**

Run:
```bash
cd ~/autostarcatcher
./gradlew compileJava
```

Expected: BUILD SUCCESSFUL.

---

### Task 6: Create `AutoStarCatcher` — the main mod class

**Files:**
- Create: `autostarcatcher/src/main/java/com/xianren/autostarcatcher/AutoStarCatcher.java`

- [ ] **Step 1: Write `AutoStarCatcher.java`**

```java
package com.xianren.autostarcatcher;

import com.xianren.autostarcatcher.config.KeyBindings;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(AutoStarCatcher.MOD_ID)
public class AutoStarCatcher {

    public static final String MOD_ID = "autostarcatcher";

    public AutoStarCatcher() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onClientSetup);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        KeyBindings.init();
        // AutoFishHudOverlay is registered automatically via @EventBusSubscriber
    }
}
```

- [ ] **Step 2: Verify compilation**

Run:
```bash
cd ~/autostarcatcher
./gradlew compileJava
```

Expected: BUILD SUCCESSFUL (AutoFishHudOverlay not needed by the main class — it's registered via `@EventBusSubscriber`).

---

### Task 7: Implement `AutoFishHudOverlay` — the HUD status indicator

**Files:**
- Modify: `autostarcatcher/src/main/java/com/xianren/autostarcatcher/hud/AutoFishHudOverlay.java`

- [ ] **Step 1: Replace the stub with full implementation**

```java
package com.xianren.autostarcatcher.hud;

import com.xianren.autostarcatcher.AutoFishState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class AutoFishHudOverlay {

    private static final int BACKGROUND_COLOR = 0x88000000;  // semi-transparent black
    private static final int ON_COLOR  = 0xFF55FF55;         // green
    private static final int OFF_COLOR = 0xFFFF5555;         // red

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.renderDebug) return;

        AutoFishState state = AutoFishState.getInstance();
        String translationKey = state.isEnabled()
                ? "autostarcatcher.hud.on"
                : "autostarcatcher.hud.off";
        Component text = Component.translatable(translationKey);

        GuiGraphics graphics = event.getGuiGraphics();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int textWidth = mc.font.width(text);
        int x = screenWidth - textWidth - 16;
        int y = 10;
        int padding = 4;

        int color = state.isEnabled() ? ON_COLOR : OFF_COLOR;

        // Draw background
        graphics.fill(x - padding, y - padding, x + textWidth + padding, y + 12 + padding, BACKGROUND_COLOR);
        // Draw text
        graphics.drawString(mc.font, text, x, y, color);
    }
}
```

- [ ] **Step 2: Verify compilation**

Run:
```bash
cd ~/autostarcatcher
./gradlew compileJava
```

Expected: BUILD SUCCESSFUL.

---

### Task 8: Discover Star Catcher's minigame class — decompile the JAR

**Files:** None created — this is a research task.

- [ ] **Step 1: Locate the Star Catcher JAR**

The JAR lives in your modpack's `mods/` folder. Find it:

Run (adjust path to your actual modpack location):
```bash
ls ~/AppData/Roaming/.minecraft/mods/ | grep -i starcatcher
```

Or, for a third-party launcher, the path may differ. Common locations:
- Official launcher: `%APPDATA%/.minecraft/mods/starcatcher-*.jar`
- PCL2/HMCL: `<launcher>/.minecraft/versions/<version>/mods/starcatcher-*.jar`

Expected: Find a file like `starcatcher-2.3.8-FORGE-1.20.1.jar` or similar.

- [ ] **Step 2: Extract and decompile the JAR**

Use IntelliJ IDEA (which has a built-in decompiler) or JD-GUI:

**Option A — IntelliJ (recommended):**
1. Create a temporary IntelliJ project for the Star Catcher JAR
2. Add the JAR as a library dependency
3. Browse classes under `com.wdiscute.starcatcher` or similar package

**Option B — JD-GUI:**
1. Open the JAR directly in JD-GUI
2. Browse the package tree

**Option C — Command line (quick check):**
```bash
# List all classes in the JAR
jar tf ~/path/to/starcatcher-*.jar | grep -i "minigame\|minigame\|fishing\|hud\|gui\|screen" | head -30

# Or extract and grep for the hit/key method
cd /tmp
jar xf ~/path/to/starcatcher-*.jar
```

- [ ] **Step 3: Identify the target class and method**

Look for a class that contains the minigame logic. Use these heuristics:

1. **Package name**: likely `com.wdiscute.starcatcher.client.minigame.*` or `com.wdiscute.starcatcher.client.gui.*`
2. **Class name candidates**: look for names containing `Minigame`, `FishingHud`, `FishingScreen`, `StarcatcherHud`, `FishingOverlay`, `MinigameRenderer`, `FishingMinigame`
3. **Method to find**: look for:
   - A `tick()` method that advances the pointer position
   - A method called on key press like `onKeyPress()`, `onHit()`, `handleKey()`, `checkHit()`, `onSuccess()`, `hit()`, `tryHit()`, `triggerHit()`, `performHit()`
   - Fields representing pointer angle (`pointerAngle`, `currentAngle`, `needleAngle`, `angle` — float)
   - Fields representing sweet spot (`sweetSpotStart`, `sweetSpotEnd`, `sweetSpotMin`, `sweetSpotMax`, `zoneStart`, `zoneEnd` — float)
   - A boolean field like `isActive`, `isFishing`, `minigameActive`

4. **Method signature**: the hit handler likely looks like one of:
   ```java
   void tick()
   void onKeyPress(int key, int action)
   void handleInput()
   boolean tryHit()
   void hit()
   void checkHit(float angle)
   ```

- [ ] **Step 4: Document the findings**

Write down the exact information needed for the Mixin:

```
Target class (fully qualified):  e.g., com.wdiscute.starcatcher.client.minigame.MinigameScreen
tick method name:                e.g., tick
tick method descriptor:          e.g., ()V
hit method name:                 e.g., onHit / tryHit
hit method descriptor:           e.g., ()V / ()Z
pointer angle field:             e.g., pointerAngle (F)
sweet spot start field:          e.g., sweetSpotStart (F)
sweet spot end field:            e.g., sweetSpotEnd (F)
is active field:                 e.g., active (Z)
```

**Important**: If there is no tick method on the minigame class itself, check parent classes or look for a separate renderer/overlay class. The Mixin can target whichever class updates the pointer each frame.

- [ ] **Step 5: If the JAR is obfuscated**

Star Catcher JARs are typically NOT obfuscated (they're built with ForgeGradle which publishes deobfuscated JARs). If you do encounter obfuscated names, use the Forge MDK's mappings to deobfuscate them. But this is very unlikely for a CurseForge/Modrinth distribution.

---

### Task 9: Create the Mixin — auto-hit sweet spots

**Files:**
- Create: `autostarcatcher/src/main/java/com/xianren/autostarcatcher/mixin/MixinFishingMinigame.java`

**Prerequisite:** Task 8 must be complete. Replace the placeholder class/method names below with the actual names discovered from decompilation.

- [ ] **Step 1: Write `MixinFishingMinigame.java`**

Below is the template. Replace `TARGET_CLASS`, `TICK_METHOD`, `HIT_METHOD`, `POINTER_ANGLE_FIELD`, `SWEET_START_FIELD`, `SWEET_END_FIELD`, and `IS_ACTIVE_FIELD` with actual names from Task 8.

```java
package com.xianren.autostarcatcher.mixin;

import com.xianren.autostarcatcher.AutoFishState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Replace TARGET_CLASS with the actual fully qualified class name from Task 8.
// Example: @Mixin(com.wdiscute.starcatcher.client.minigame.MinigameScreen.class)
@Mixin(targets = "TARGET_CLASS", remap = false)
public abstract class MixinFishingMinigame {

    // --- Shadow fields — replace names with actual field names from Task 8 ---

    @Shadow(remap = false)
    private float POINTER_ANGLE_FIELD;   // the current angle of the spinning pointer

    @Shadow(remap = false)
    private float SWEET_START_FIELD;     // start angle of the current sweet spot

    @Shadow(remap = false)
    private float SWEET_END_FIELD;       // end angle of the current sweet spot

    @Shadow(remap = false)
    private boolean IS_ACTIVE_FIELD;     // whether the minigame is currently active

    // --- If the hit method doesn't exist as a separate method ---
    // You may need to copy the sweet-spot-in-range check logic here instead.
    // See the fallback approach at the bottom of this task.

    /**
     * Inject at the HEAD of the minigame's tick method.
     * If auto-fishing is enabled and the pointer is inside the sweet spot,
     * call the hit method to register a successful hit.
     */
    @Inject(method = "TICK_METHOD", at = @At("HEAD"), remap = false)
    private void autoHit(CallbackInfo ci) {
        if (!AutoFishState.getInstance().isEnabled()) {
            return;
        }

        if (!this.IS_ACTIVE_FIELD) {
            return;
        }

        if (isPointerInSweetSpot()) {
            this.HIT_METHOD();  // call the minigame's own hit handler
        }
    }

    /**
     * Check if the pointer angle falls within the sweet spot range.
     * Handles the case where the sweet spot wraps around the 0°/360° boundary.
     */
    private boolean isPointerInSweetSpot() {
        float pointer = this.POINTER_ANGLE_FIELD;
        float start = this.SWEET_START_FIELD;
        float end = this.SWEET_END_FIELD;

        // Normalize angles to [0, 360)
        pointer = normalizeAngle(pointer);
        start = normalizeAngle(start);
        end = normalizeAngle(end);

        if (start <= end) {
            return pointer >= start && pointer <= end;
        } else {
            // Sweet spot crosses the 0° boundary, e.g. start=350°, end=10°
            return pointer >= start || pointer <= end;
        }
    }

    private static float normalizeAngle(float angle) {
        angle = angle % 360.0f;
        if (angle < 0) {
            angle += 360.0f;
        }
        return angle;
    }

    // --- Shadow method: the hit handler ---

    @Shadow(remap = false)
    private void HIT_METHOD() {}   // replaced by Mixin — we never call the body, only invoke it
}
```

- [ ] **Step 2: Alternative — if there's no standalone hit method**

If decompilation reveals that the hit logic is inline in the input handler (e.g., the key-event handler checks the sweet spot and increments progress directly), use this alternative approach instead:

```java
package com.xianren.autostarcatcher.mixin;

import com.xianren.autostarcatcher.AutoFishState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "TARGET_CLASS", remap = false)
public abstract class MixinFishingMinigame {

    @Shadow(remap = false)
    private float POINTER_ANGLE_FIELD;

    @Shadow(remap = false)
    private float SWEET_START_FIELD;

    @Shadow(remap = false)
    private float SWEET_END_FIELD;

    @Shadow(remap = false)
    private boolean IS_ACTIVE_FIELD;

    @Shadow(remap = false)
    private float PROGRESS_FIELD;       // current progress toward reeling in

    @Shadow(remap = false)
    private float PROGRESS_REQUIRED_FIELD;  // total progress needed

    @Shadow(remap = false)
    private float MISS_PENALTY_FIELD;   // progress lost on miss

    /**
     * Inject at the HEAD of tick. If auto-fishing is enabled and minigame is active,
     * check sweet spot and either increment progress (hit) or decrement (miss).
     */
    @Inject(method = "TICK_METHOD", at = @At("HEAD"), remap = false)
    private void autoHit(CallbackInfo ci) {
        if (!AutoFishState.getInstance().isEnabled()) {
            return;
        }

        if (!this.IS_ACTIVE_FIELD) {
            return;
        }

        float pointer = normalizeAngle(this.POINTER_ANGLE_FIELD);
        float start = normalizeAngle(this.SWEET_START_FIELD);
        float end = normalizeAngle(this.SWEET_END_FIELD);

        boolean hit;
        if (start <= end) {
            hit = pointer >= start && pointer <= end;
        } else {
            hit = pointer >= start || pointer <= end;
        }

        if (hit) {
            this.PROGRESS_FIELD += 1.0f;  // increment by one hit's worth
            if (this.PROGRESS_FIELD >= this.PROGRESS_REQUIRED_FIELD) {
                // Fish caught — the mod's own tick will handle the completion logic
            }
        }
        // Note: we don't apply miss penalty in auto mode — we only act on hits.
        // The mod's own tick may apply decay separately; that's fine, we'll catch
        // the next hit.
    }

    private static float normalizeAngle(float angle) {
        angle = angle % 360.0f;
        if (angle < 0) {
            angle += 360.0f;
        }
        return angle;
    }
}
```

Choose the approach that matches what you find in Task 8. If there's a dedicated hit method, use **Step 1** (cleaner). If hit logic is inline, use **Step 2**.

- [ ] **Step 3: Verify compilation**

Run:
```bash
cd ~/autostarcatcher
./gradlew compileJava
```

Expected: BUILD SUCCESSFUL.

If compilation fails with "Cannot find symbol" for Shadow members, double-check the field/method names against Task 8 findings.

---

### Task 10: Build the JAR and test in-game

**Files:** None created — this is a build and test task.

- [ ] **Step 1: Build the JAR**

Run:
```bash
cd ~/autostarcatcher
./gradlew build
```

Expected: BUILD SUCCESSFUL. The JAR is at `build/libs/autostarcatcher-1.0.0.jar`.

- [ ] **Step 2: Install into modpack**

Copy the built JAR into your modpack's mods folder:

```bash
cp build/libs/autostarcatcher-1.0.0.jar /path/to/your/modpack/mods/
```

Also verify Star Catcher JAR is present in the same mods folder.

- [ ] **Step 3: Launch Minecraft and test**

1. Launch Minecraft Forge 1.20.1 with the modpack
2. Load into a world
3. Press **V** — you should see "自动钓鱼已开启" in chat and "自动钓鱼: 开启 ✓" in the top-right corner
4. Press V again — it should toggle off with "自动钓鱼已关闭" in chat and red text in HUD
5. Get a Star Catcher fishing rod and cast into water
6. When a fish bites and the minigame starts:
   - **With auto-fishing ON**: the mod should auto-hit every sweet spot, resulting in a perfect catch
   - **With auto-fishing OFF**: the minigame should behave normally (you need to press spacebar manually)
7. Go to Options → Controls → Key Binds → find "切换自动钓鱼" under the "AutoStarCatcher" category — verify you can rebind it

- [ ] **Step 4: Troubleshooting**

If the Mixin doesn't fire (no auto-hits):
1. Check `logs/latest.log` for Mixin errors — look for lines containing `[mixin]` or `MixinFishingMinigame`
2. Verify the target class name in `@Mixin` matches exactly what's in Star Catcher's JAR
3. If Star Catcher uses remapped names, change `remap = false` to `remap = true` in annotations
4. Verify the `mixins.autostarcatcher.json` config is properly referenced in `mods.toml`

If HUD doesn't show:
1. Check that `RenderGuiOverlayEvent.Post` is the correct event — some modpacks may use a different overlay layer. Try `RenderGuiOverlayEvent.Pre` instead. Or try `ForgeGui` overlay events.

---

### Summary: File checklist

| File | Purpose |
|------|---------|
| `build.gradle` | ForgeGradle + MixinGradle build config |
| `settings.gradle` | Gradle settings |
| `gradle.properties` | Version and JVM properties |
| `src/main/resources/pack.mcmeta` | Resource pack metadata |
| `src/main/resources/META-INF/mods.toml` | Forge mod metadata and mixin registration |
| `src/main/resources/mixins.autostarcatcher.json` | Mixin config (which mixins to apply) |
| `src/main/resources/assets/autostarcatcher/lang/zh_cn.json` | Chinese translations |
| `src/main/java/.../AutoStarCatcher.java` | `@Mod` entry point |
| `src/main/java/.../AutoFishState.java` | Toggle state singleton |
| `src/main/java/.../config/KeyBindings.java` | V-key toggle and chat messages |
| `src/main/java/.../hud/AutoFishHudOverlay.java` | Corner HUD overlay |
| `src/main/java/.../mixin/MixinFishingMinigame.java` | Core: auto-hit sweet spots |
