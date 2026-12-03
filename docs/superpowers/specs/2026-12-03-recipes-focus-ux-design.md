# Recipes Wet-Hand Focus UX Redesign

**Date:** 2026-12-03  
**Status:** Draft (pending user approval)

## Intent & Why
Users cooking in the kitchen have wet or messy hands and cannot scroll dense lists or tap small checkboxes accurately. This redesign replaces the scrolling 9-card Cooking Mode with a **One-Step Focus Mode** featuring large counter-readable typography, knuckle-friendly bottom controls, and automatic keep-screen-awake.

## Approaches Considered
1. **Option 1: One-Step Focus Mode + Keep Screen Awake — Chosen**
   - Shows one active step at a time in a large focus card with a giant `"DONE • NEXT →"` button and `KEEP_SCREEN_ON` while cooking.
2. **Option 2: Voice Readout + Auto-Advance** — Deferred (can be layered on Option 1 later if desired).
3. **Option 3: Glanceable Large-Text View** — Rejected (loses step-by-step progress tracking).

## Design

### 1. Prep View (Fast Setup)
- Keep chicken weight selector (quick preset chips `500g`, `800g`, `1000g`, `1200g`, `1400g`, `-50g`/`+50g`, slider), out-of-range advisory notice, and `tbsp` → `tsp` toggle.
- Display scaled ingredients cleanly with bold quantities (optional tap-to-dim, no small checkboxes required) and a large `56.dp`-tall **"Start Cooking"** button.

### 2. Cooking Mode (One-Step Focus)
- **Keep Screen Awake:** Set `window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)` (or `view.keepScreenOn = true`) while `selectedTab == RECIPES && stage == COOKING`, clearing it when leaving Cooking Mode or the Recipes tab.
- **Top Header:** Recipe title, `"Prep"` button, `"All Steps"` button (opens a `ModalBottomSheet` showing all steps so the user can peek ahead or jump to any step), and `LinearProgressIndicator` with `"Step X of Y"`.
- **Main Focus Card (no scrolling needed for normal steps):**
  - `STEP X OF Y` label, large step title (`24.sp` bold), and large high-contrast instruction text (`18.sp`, `26.sp` line height).
  - Optional `tip` callout.
  - **Inline Timer (`timerSeconds != null`):** Large `36.sp` `MM:SS` countdown + `56.dp`-tall Start/Pause and Reset buttons; triggers haptic feedback + subtle completion cue at `00:00`.
  - **Cooker Whistle Action (`whistleCount != null`):** Full-width `56.dp` button `"Set N Whistle(s) & Start"` routing through the existing atomic `ACTION_START_WITH_TARGET` handoff.
- **Bottom Action Bar (Knuckle-Friendly):**
  - Left: `←` Back button (`56.dp` height) to return to the previous step.
  - Right (fills remaining width): Giant `64.dp`-tall **"DONE • NEXT →"** button (or **"FINISH RECIPE ✓"** on the final step) that marks the current step complete and advances.
- **Completion View:** Shown once the final step is finished (with `"Cook Again"` and `"All Recipes"` buttons).

### 3. State Changes (`RecipeSessionRepository`)
- Add `currentStepIndex: Int = 0` and `isCompleted: Boolean = false` to `RecipeSessionState`.
- Add `completeCurrentAndNext()`, `previousStep()`, `goToStep(index: Int)` while keeping existing `toggleStepCompleted`, `resetCooking`, and timer methods working cleanly.

