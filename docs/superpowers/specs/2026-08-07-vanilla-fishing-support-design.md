# Vanilla Fishing Support Design

**Date:** 2026-08-07
**Status:** Draft

## Overview

Add vanilla Minecraft fishing rod support to AutoStarCatcher. The mod currently only works with the Star Catcher mod's custom fishing rods (identified by `SCTags.RODS`). After this change, it will also work with vanilla fishing rods (`Items.FISHING_ROD`).

## Behavior

**Shared toggle:** Both Star Catcher and vanilla auto-fishing share the same enable/disable toggle. No new keybinding or config option needed.

**Auto-detection:** On each client tick, `AutoFishHandler` checks what rod the player is holding:
- Star Catcher rod (`SCTags.RODS`) → existing Star Catcher logic (minigame, sweet spots)
- Vanilla fishing rod (`Items.FISHING_ROD`) → new vanilla logic (bobber detection, reel on bite)
- Neither → nothing happens

## Vanilla Fishing Logic

Vanilla fishing has no minigame screen. The flow is:

```
┌──────────────┐
│  无浮漂      │ ──→ 抛竿 (右键使用钓竿)
└──────────────┘
       ↓
┌──────────────┐
│  等待鱼上钩  │ ← 检测 FishingHook 实体状态
└──────────────┘
       ↓
┌──────────────┐
│  鱼咬钩了!   │ ← 检测 nibble/biting 状态 → 收竿 (右键)
└──────────────┘
       ↓
┌──────────────┐
│  冷却等待    │ ──→ 重新抛竿 (循环)
└──────────────┘
```

### Key Entities

- **Vanilla bobber:** `net.minecraft.world.entity.projectile.FishingHook`
- **Owner check:** `FishingHook.getPlayerOwner()` returns the player who cast it
- **Bite detection:** Use the hook's internal `nibble` field (int) — when `nibble > 0`, a fish is biting and we should reel in. This field needs a Mixin accessor since it's private.

### Detection via Mixin Accessor

Add a new Mixin to expose `FishingHook.nibble`:

```java
@Mixin(FishingHook.class)
public interface FishingHookAccessor {
    @Accessor("nibble")
    int getNibble();
}
```

### Handler Logic (in AutoFishHandler)

In the tick handler, after the Star Catcher branch, add a vanilla branch:

```
if (手持StarCatcher竿):
    现有逻辑 (minigame sweet spots etc.)
else if (手持原版钓竿):
    原版逻辑:
    - 如果有 FishingHook 且 nibble > 0 → 收竿
    - 如果有 FishingHook 且 nibble == 0 → 等待（不操作）
    - 如果无 FishingHook → 抛竿
```

## Code Changes

Only **one file** needs modification:

### `AutoFishHandler.java`

| Change | Detail |
|--------|--------|
| `getRodHand()` | Add vanilla rod check: `Items.FISHING_ROD` |
| New import | `net.minecraft.world.entity.projectile.FishingHook` |
| New import | `net.minecraft.world.item.Items` |
| `onClientTick()` | Add `isVanillaRod()` check and vanilla fishing branch |
| New method | `hasVanillaBobber(Minecraft mc)` — check for player's FishingHook |
| New method | `isVanillaBobberBiting(Minecraft mc)` — check nibble > 0 via accessor |
| New Mixin | `mixin/FishingHookAccessor.java` — expose `nibble` field |

### `getRodHand()` after change

```java
private static InteractionHand getRodHand(Minecraft mc) {
    // Star Catcher rods
    if (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(SCTags.RODS))
        return InteractionHand.MAIN_HAND;
    if (mc.player.getItemInHand(InteractionHand.OFF_HAND).is(SCTags.RODS))
        return InteractionHand.OFF_HAND;
    // Vanilla fishing rod
    if (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.FISHING_ROD))
        return InteractionHand.MAIN_HAND;
    if (mc.player.getItemInHand(InteractionHand.OFF_HAND).is(Items.FISHING_ROD))
        return InteractionHand.OFF_HAND;
    return null;
}
```

## Config / HUD / Keybindings

**No changes needed.** The existing toggle (V key → config panel), HUD overlay, recast delay settings, and treasure priority settings all remain as-is.

## Testing

1. Hold a vanilla fishing rod, enable auto-fish → should cast, wait for bite, reel in, repeat
2. Hold a Star Catcher rod, enable auto-fish → existing behavior unchanged
3. Switch rods mid-fishing → should seamlessly switch logic
4. Disable auto-fish → both modes stop immediately

## Mixin JSON

No changes to `mixins.autostarcatcher.json` needed — the new `FishingHookAccessor` Mixin is an interface with `@Accessor`, which registers automatically.
