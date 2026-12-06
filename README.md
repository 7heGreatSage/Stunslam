# mcstnslm (Minecraft 1.21.11 Fabric)

Client-side Fabric mod for Minecraft **1.21.11** (Yarn `1.21.11+build.4`, Fabric Loader `0.18.4`, Fabric API `0.141.2+1.21.11`).

## Behavior

When you hit a player who is blocking with a shield while holding an **Axe** or **Spear**:

1. **No Mace in hotbar**: Does nothing extra and lets your axe/spear break the shield normally.
2. **Normal (non-falling) state**:
   - Prefers a **Density** mace in your hotbar.
   - If no Density mace is present and a **Breach** mace is present, uses the **Breach** mace.
   - Otherwise falls back to any mace in your hotbar.
3. **Falling state**:
   - Fell **less than 9 blocks** (`fallDistance < 9.0`): prefers **Breach** mace (Breach stun slam).
   - Fell **9 or more blocks** (`fallDistance >= 9.0`): prefers **Density** mace (Density stun slam).
4. **Legit-paced timing (not a 1-tick stun slam)**:
   - Waits `ticksBeforeSwap` (default `2` ticks) after the shield-break hit.
   - Swaps to the selected mace slot.
   - Waits `ticksBeforeMaceHit` (default `2` ticks) before attacking with the mace.
   - Waits `ticksBeforeSwapBack` (default `2` ticks) and swaps back to your original slot.

## In-Game Commands

- `/mcstnslm toggle` — Enable or disable the mod.
- `/mcstnslm status` — Show current settings.
- `/mcstnslm delay <beforeSwap> <beforeHit> <beforeSwapBack>` — Adjust tick delays (1–20 ticks each).

Settings are saved to `config/mcstnslm.properties`.

## Building

Requires **Java 21**. Run from the project root:

```bash
./gradlew build
```

The compiled JAR will be in `build/libs/mcstnslm-1.0.0.jar`.
