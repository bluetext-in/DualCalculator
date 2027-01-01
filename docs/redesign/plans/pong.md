# Pong — ion court
Reference: two-paddle sports. Mirrored neon court, crisp ball core with additive trail, impact deformation and rising rally tones. Spin remains controllable; reflections never look like a second ball.

## Phase C — G7 implementation
- **Juice:** paddle/point hits now add bounded hit-stop, sparks, flash, small shake, paddle squash and haptics; scoring still uses the existing seven-point rule.
- **Atmosphere:** cached graphite-to-ion court gradient, inset luminous court geometry and faint reflected lane bands.
- **Materials:** bevel edge passes on both paddles, a radial gloss/specular ball, and the existing Solar/Void ball cosmetics rendered in Pong.
- **Audio:** paddle impacts use the procedural hit cue with rally pitch climb; wall taps retain glass; points use coin/hit cues.
- **Progression/replay:** rival unlocks, AI-only results, stars, saves and AdsService remain unchanged; the best rally is now persisted and shown alongside the live rally.
- **Allocation cleanup:** trail/digit arrays remain fixed; new court shaders/paints are cached and frame rendering uses no temporary art objects.
