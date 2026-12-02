# LushFoliage Dynamic Effects Audit — Falling Leaves, Rising Soul and Wind

Branch: `fabric-26.3`
Status: inspected the legacy particle implementations and their settings. This document specifies behavior; it does not claim a modern particle system has been implemented.

## Falling leaves

Legacy source: `EntityFallingLeavesFX`, `EntityFallingLeavesModernFX`, `LeafParticleRegistry`, `LeafRegistry`.

### Shared behavior
- Spawned from a leaf block position and uses that block's tint plus registered leaf texture metadata.
- Selects a randomized frame/texture from the leaf's particle texture set; unknown leaf types fall back to the default particle texture set.
- Particle color combines texture average color and block tint in HSB space, with a brightness reduction for biome/environment appearance.
- Supports randomized mirroring, size, lifetime, fade-out and collision response.
- Detects ground, water and lava contact; stops motion on collision. Fade behavior differs for lava.
- Uses the global leaf wind vector to influence motion in the classic mode.
- The legacy `Modernized Leaves` option selects a separate motion implementation with longer fixed lifetime, gravity, swirl and spin rather than the classic wind-driven flutter. Preserve this as an intentional behavior choice only if the modern rewrite still needs both styles.

### Classic motion
- Lifetime is randomized to 60–100% of configured lifetime (default 10 seconds).
- Falls at configured speed (default 0.05), while horizontal flutter rotates through a 128-step lookup and reverses direction occasionally.
- Horizontal motion combines periodic perturbation and current wind.
- Size default 0.75; chance default 0.05; perturb default 0.25.
- Fade-out default true; legacy opacity/depth-mask hack default false.

### Modernized motion
- Fixed particle age of 300 ticks in the inspected class.
- Uses a small gravity value, randomized initial spin direction/acceleration, and an age-scaled sinusoidal swirl.
- Stops on ground/water/lava or when horizontal motion becomes zero after the initial tick.
- Still uses configured size and fade-out; its movement does not use the classic wind tracker directly.

### Settings to preserve

| Setting | Default |
|---|---:|
| Enabled | true |
| Speed | 0.05 |
| Wind Strength | 0.5 |
| Storm Strength | 2.0 |
| Size | 0.75 |
| Chance | 0.05 |
| Perturb | 0.25 |
| Lifetime | 10.0 seconds |
| Opacity Hack | false |
| Fade Out | true |
| Modernized Leaves | false |

Migration notes:
- Use the modern particle provider/tick/render APIs and standard particle vertex pipeline.
- Do not reproduce direct GL depth-mask manipulation. Remove the opacity hack or replace it only with a supported, documented renderer behavior.
- Cache leaf texture/color metadata at reload; particle construction should not process images.
- Bound particle count and ensure world unload clears particle and leaf-state references.
- Particle chance should be applied at spawn sites; inspect the spawn hook before finalizing exact frequency semantics.

## Rising soul

Legacy source: `EntityRisingSoulFX`, `RisingSoulResources`.

- Spawns at block center, one block above the source.
- Uses a random head texture from a 256-entry set.
- Moves upward at configured speed with sinusoidal horizontal perturbation.
- Maintains a newest-first trail of historical positions, bounded by configured trail length.
- Renders a head plus segments between prior positions, skipping segments according to trail density.
- Trail segment scale and opacity decay progressively; head/trail fade near end of life.
- Uses dedicated head and track textures.

Settings:

| Setting | Default |
|---|---:|
| Enabled | true |
| Chance | 0.02 |
| Speed | 0.1 |
| Perturb | 0.05 |
| Head Size | 1.0 |
| Trail Size | 0.75 |
| Opacity | 0.5 |
| Size Decay | 0.97 |
| Opacity Decay | 0.97 |
| Lifetime | 4.0 seconds |
| Trail Length | 48 |
| Trail Density | 3 |

Migration notes:
- Replace the linked-list trail with a bounded ring buffer or fixed-capacity array; no unbounded allocation.
- Clamp trail length/density and protect against zero/invalid values.
- Use a modern particle render layer and correct camera-facing/segment geometry.
- Verify resource reload updates texture references without retaining old atlas objects.

## Wind tracker

Legacy source: `LeafWindTracker`.

- Maintains target and current horizontal wind vectors.
- Changes target after a randomized interval of 120–199 world ticks.
- Target direction is random; speed uses absolute Gaussian magnitude scaled by wind strength.
- Rain adds a second Gaussian storm contribution.
- Current wind approaches target with per-tick clamped changes: 0.005 in dry weather and 0.015 while raining.
- Initializes on client world load and updates at client tick start.

Migration notes:
- Make wind a client-world-scoped service; reset on disconnect/world change.
- Use a deterministic/seeded source if reproducibility is desirable, but do not accidentally synchronize cosmetic wind as gameplay state.
- Avoid retaining a World reference in a static singleton.
- Keep wind tick independent of chunk mesh rebuilds. If static foliage sways, use supported renderer animation/vertex data rather than rebuilding chunks every tick.

## Dynamic effects validation

- Classic and modernized falling leaves: tint, default fallback, mirrored variants, age/fade, ground/water/lava collision, no stale texture after reload.
- Rising soul: head texture selection, trail length 0/1/max, density boundaries, lifetime/fade and world unload.
- Wind: dry/rain transition, target changes, world time changes, disconnect/rejoin and no cross-world state.
- Stress test high particle counts; measure allocation rate, particle tick CPU and frame-time p95/p99/max.
- Ensure no raw OpenGL state changes and no Sodium dependency.
