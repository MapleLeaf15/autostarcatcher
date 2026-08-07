# Vanilla Fishing Support Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add vanilla Minecraft fishing rod auto-fishing to AutoStarCatcher, auto-detecting rod type at runtime.

**Architecture:** `AutoFishHandler.onClientTick()` branches on rod type — Star Catcher rods go through existing minigame logic, vanilla rods go through a simpler bobber-state loop. A new Mixin accessor exposes `FishingHook.biting` to detect fish bites client-side.

**Tech Stack:** Java 17, Minecraft Forge 1.20.1, Mixin 0.8.5, official Mojang mappings

---

## File Map

| Action | File | Purpose |
|--------|------|---------|
| Create | `src/main/java/.../mixin/FishingHookAccessor.java` | Mixin accessor for vanilla `FishingHook.biting` |
| Modify | `src/main/java/.../AutoFishHandler.java` | Add vanilla fishing branch + helpers |

No other files change. Keybindings, config screen, HUD, and state are shared.

---

### Task 1: Create FishingHookAccessor Mixin

**Files:**
- Create: `src/main/java/com/xianren/autostarcatcher/mixin/FishingHookAccessor.java`

- [ ] **Step 1: Write the Mixin accessor interface**

```java
package com.xianren.autostarcatcher.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes {@link FishingHook#biting} so AutoFishHandler can detect
 * when a fish is actively biting the vanilla bobber.
 */
@Mixin(FishingHook.class)
public interface FishingHookAccessor {

    @Accessor("biting")
    boolean getBiting();
}
```

- [ ] **Step 2: Build to verify Mixin compiles**

Run: `./gradlew build`

Expected: BUILD SUCCESSFUL. If `biting` field name doesn't match Mojang mappings, try `nibble`, `fishAngle`, or `caughtFish` — the correct Mojang field name for the bite indicator.

### Task 2: Add vanilla fishing logic to AutoFishHandler

**Files:**
- Modify: `src/main/java/com/xianren/autostarcatcher/AutoFishHandler.java`

- [ ] **Step 1: Add new imports**

Add at the top of the file, after the existing imports:

```java
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;
import com.xianren.autostarcatcher.mixin.FishingHookAccessor;
```

- [ ] **Step 2: Add vanilla fishing fields**

Add after the existing static fields (`wasMinigameOpen`):

```java
/** Cooldown ticks remaining for vanilla fishing. Separate from Star Catcher cooldown. */
private static int vanillaCooldown = 0;
```

- [ ] **Step 3: Add vanilla rod detection to getRodHand()**

Replace the existing `getRodHand` method (lines 140-148) with:

```java
/** Find which hand holds a fishing rod (Star Catcher or vanilla), or null. */
private static InteractionHand getRodHand(Minecraft mc) {
    // Star Catcher rods (check first — preserves existing priority)
    if (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(SCTags.RODS)) {
        return InteractionHand.MAIN_HAND;
    }
    if (mc.player.getItemInHand(InteractionHand.OFF_HAND).is(SCTags.RODS)) {
        return InteractionHand.OFF_HAND;
    }
    // Vanilla fishing rod
    if (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.FISHING_ROD)) {
        return InteractionHand.MAIN_HAND;
    }
    if (mc.player.getItemInHand(InteractionHand.OFF_HAND).is(Items.FISHING_ROD)) {
        return InteractionHand.OFF_HAND;
    }
    return null;
}
```

- [ ] **Step 4: Add rod-type branching in onClientTick()**

Replace the `onClientTick` body (lines 35-89, from `Minecraft mc = ...` to the end) with:

```java
@SubscribeEvent
public static void onClientTick(TickEvent.ClientTickEvent event) {
    if (event.phase != TickEvent.Phase.END) return;
    if (!AutoFishState.getInstance().isEnabled()) return;

    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null || mc.level == null) return;

    InteractionHand rodHand = getRodHand(mc);
    if (rodHand == null) return;

    boolean isVanilla = mc.player.getItemInHand(rodHand).is(Items.FISHING_ROD);

    if (isVanilla) {
        onVanillaTick(mc, rodHand);
    } else {
        onStarCatcherTick(mc, rodHand);
    }
}
```

- [ ] **Step 5: Rename existing tick logic to onStarCatcherTick()**

Take the old body (everything after `Minecraft mc = Minecraft.getInstance()` through the end of the method) and wrap it in a new private method. The method needs to accept `Minecraft mc` and `InteractionHand rodHand` as parameters. Replace `getRodHand(mc)` calls inside with the passed-in `rodHand` parameter.

Create the private method (place it after `onClientTick`):

```java
/** Star Catcher auto-fishing logic (minigame sweet spots, treasure priority). */
private static void onStarCatcherTick(Minecraft mc, InteractionHand rodHand) {
    // Don't interfere when the player is in another GUI
    if (mc.screen != null && !(mc.screen instanceof FishingMinigameScreen)) return;

    boolean minigameOpen = mc.screen instanceof FishingMinigameScreen;

    // Detect when the minigame just closed (fish caught / cancelled)
    if (wasMinigameOpen && !minigameOpen) {
        needsReel = true;
        cooldown = 5;
    }
    wasMinigameOpen = minigameOpen;

    // While minigame is open, the Mixin handles hitting sweet spots
    if (minigameOpen) {
        needsReel = false;
        return;
    }

    // Tick down the cooldown
    if (cooldown > 0) {
        cooldown--;
        return;
    }

    // If we just finished a minigame, reel in the bobber first
    if (needsReel) {
        if (hasActiveBobber(mc)) {
            useRod(mc, rodHand);
        }
        needsReel = false;
        cooldown = randomRecastDelay();
        return;
    }

    // If a bobber has a fish biting, reel in to trigger the minigame
    if (isAnyBobberBiting(mc)) {
        useRod(mc, rodHand);
        cooldown = 10;
        return;
    }

    // Don't recast if the player already has a bobber in the water
    if (hasActiveBobber(mc)) return;

    // Cast the rod
    useRod(mc, rodHand);
    cooldown = 20;
}
```

- [ ] **Step 6: Add vanilla tick method**

Add after `onStarCatcherTick`:

```java
/** Vanilla auto-fishing logic (bobber bite detection, no minigame). */
private static void onVanillaTick(Minecraft mc, InteractionHand hand) {
    // Don't interfere when the player is in another GUI
    if (mc.screen != null) return;

    // Tick down the vanilla cooldown
    if (vanillaCooldown > 0) {
        vanillaCooldown--;
        return;
    }

    FishingHook bobber = getVanillaBobber(mc);

    if (bobber != null) {
        // Check if a fish is actively biting via Mixin accessor
        boolean isBiting = ((FishingHookAccessor) bobber).getBiting();
        if (isBiting) {
            useRod(mc, hand);
            vanillaCooldown = randomRecastDelay();
        }
        // else: bobber is in water, waiting for bite — do nothing
    } else {
        // No bobber — cast the rod
        useRod(mc, hand);
        vanillaCooldown = 20;
    }
}

/** Find the player's vanilla FishingHook entity, or null. */
private static FishingHook getVanillaBobber(Minecraft mc) {
    for (Entity entity : mc.level.entitiesForRendering()) {
        if (entity instanceof FishingHook hook && hook.getPlayerOwner() == mc.player) {
            return hook;
        }
    }
    return null;
}

/** Right-click with the rod in the given hand (unified for cast and reel). */
private static void useRod(Minecraft mc, InteractionHand hand) {
    mc.gameMode.useItem(mc.player, hand);
}
```

- [ ] **Step 7: Remove old reelIn() and castRod() methods**

Delete the old `reelIn(Minecraft mc)` and `castRod(Minecraft mc)` methods (lines 114-127). They are replaced by `useRod(Minecraft mc, InteractionHand hand)`.

- [ ] **Step 8: Build the full mod**

Run: `./gradlew build`

Expected: BUILD SUCCESSFUL. Fix any compilation errors.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/xianren/autostarcatcher/mixin/FishingHookAccessor.java
git add src/main/java/com/xianren/autostarcatcher/AutoFishHandler.java
git commit -m "feat: add vanilla fishing rod auto-fishing support

- Auto-detects rod type: Star Catcher vs vanilla Fishing Rod
- Shared toggle, no new keybindings needed
- Vanilla mode detects fish bite via Mixin accessor"
```
