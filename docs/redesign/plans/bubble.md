# Bubble Shooter — glass reef
Reference: bank-shot color puzzles. Glass spheres with spectral rim, contact AO, gradient reef depth, dotted bounce guide and pooled cascade spray. Color glyphs, bomb, rainbow and next-shot indicators stay distinct.

## Phase C — G7 implementation
- **Juice:** shot impacts get a decaying ring, a small pooled spark burst and a medium haptic on a clear; collision and scoring rules are unchanged.
- **Atmosphere:** cached multi-stop reef lighting with seeded motes and two depth silhouettes.
- **Materials:** each bubble uses a cached radial glass gradient, upper-left specular glint, rim and contact edge; B/R indicators remain legible.
- **Audio:** action cues route through procedural click/move/hit/bubble sounds; cascade notes retain rising combo pitch.
- **Progression/replay:** StageSession level selection, 30 authored + 30 generated boards, stars, rewarded hints and AdsService are retained; the in-flight round now serializes board, shot and outcome state.
- **Allocation cleanup:** cascade/grid data stays preallocated, visual shaders are reused, and pop sparks reuse a bounded ArcadePool.
