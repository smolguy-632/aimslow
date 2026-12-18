# Aim Slow — Minecraft 1.12.2 (Forge)

Reduces mouse sensitivity while your crosshair rests on a visible entity, so aiming and tracking
gets smoother. Works with any living entity (mobs, players, armor stands), requires line of sight
(walls block the effect) and eases in/out over ~100ms so it never snaps.

## Requirements

* Minecraft 1.12.2, Forge, client side only
* **MixinBooter** (Celeritas already requires it)

## Config

`config/aimslow.cfg`, or Mods → Aim Slow → Config. Changes apply immediately.

| Option | Default | Meaning |
|---|---|---|
| `enabled` | `true` | `false` = vanilla behaviour |
| `reductionPercent` | `65` | How much sensitivity is dropped while aiming at an entity (65 = mouse moves at 35% speed, 100 = frozen). |
| `range` | `16` | How far away (blocks) an entity can be and still trigger the slow-down. |
| `rampMs` | `100` | How long (ms) the sensitivity eases in/out. `0` = instant. |

## How it works

`EntityTurnMixin` scales the yaw/pitch arguments of `Entity.turn` — the exact place where mouse
deltas become camera rotation (`EntityRenderer.updateCameraAndRender` calls `player.turn(...)`
once per frame). `AimSlowState` decides once per frame whether a living entity sits on the look
ray within range (own AABB sweep + block raytrace for line of sight) and ramps the smoothing
factor towards the configured reduction over `rampMs`.

## Building

```
./gradlew build
```

The jar is `build/libs/aimslow-1.0.0.jar`. Releases are built by GitHub Actions on `v*` tags.

## License

CC0-1.0 (same template as Frame to the Trash port).
