# Game Center reference style

This guide is based on the three B6 reference games and their emulator captures. Use the shared
`GameHostFrame`, `GameTheme`, `ConsoleControls`, `GameJuice`, and `GameViewport`; each game keeps
its existing rules, save model, progression service, and game-specific identity.

## Visual system

- Keep the field near-black (`#05070D`–`#0B1220`), glass controls translucent with a fine light rim,
  and reserve one bright accent for the game category.
- Draw the playfield in Canvas under the fixed 56dp host bar and inside `GameViewport`. Keep safe
  areas centralized in the viewport rather than adding per-game offsets.
- Construct `Paint`, `Path`, `RectF`, `Shader`, arrays, and matrices once. Change cached shader
  local matrices for motion; do not create them in `onDraw` or `update`.
- Establish depth with a top-left key highlight, a darker contact edge, and a soft shadow. Add
  only a few atmospheric planes; the player, obstacles, and score must remain the highest-contrast
  shapes.
- Draw text from the system sans-serif family. Keep the title in the host bar and gameplay HUD
  concise; draw scores from a reusable digit buffer rather than interpolated strings each frame.

## Motion and feedback

- Use `FixedStepClock` for simulation and interpolate the previous/current positions while drawing.
  Keep all moving actors in bounded pools and use index loops in hot paths.
- Feedback is tied to input or a result: a short squash on flap, a small pooled burst on flap,
  near-miss slow motion, and hit-stop/shake on collision. Pair important actions with the shared
  audio and haptic ports.
- Start, pause, retry, and results belong to shared cards. Do not let an attached view advance its
  score or settle rewards before Start; guard result settlement with `RoundCredit`.
- Level thresholds, stars, best score, and rewards are submitted through `ProgressionService`.
  Keep rewarded continuation optional and preserve the same round credit after continuing.

## Reference captures and quality gate

| Game | Native emulator capture | Scores (1–8) | Result |
|---|---|---|---|
| Tic Tac Toe | `b6-after.png` | 5, 5, 4, 5, 4, 5, 5, 4 | Pass |
| Piano Tiles | `b6-after.png` | 5, 5, 5, 5, 4, 4, 5, 4 | Pass |
| Flappy Sky | `b6-after.png` | 5, 5, 5, 4, 4, 4, 4, 4 | Pass |

The score columns follow the eight-item rubric in `GAMES_REDESIGN.md`: native controls, title and
framing, safe play area, material lighting, shared HUD, hierarchy, action feedback, and overall
store-quality finish. The side-by-side baseline and updated captures are in
[`b6-before-after.png`](b6-before-after.png); updated references are in [`b6-after.png`](b6-after.png).

## Game-specific patterns

- **Tic Tac Toe:** render the board as a glass inset with cached gradients; draw X/O as two-tone
  strokes with a glow pass, then sweep the winning segment. Keep local play, 3×3/4×4 sizing, undo,
  and AI outside the drawing code.
- **Piano Tiles:** use four edge-to-edge lanes, a glossy tile face with a narrow specular band,
  reflected lane content, and impact particles. Anchor combo feedback inside the safe lane bounds.
- **Flappy Sky:** use the fixed-step flight model, pooled pipes/clouds, interpolated bird motion,
  themed world changes, parallax cloud/hill layers, sunset ADD-blended rays, and a shaded bird.
  Keep HUD labels separated at native Canvas coordinates and render shields/boosts only while active.

## Validation limits

The Android emulator confirms routing and visual behavior at the captured size; it does not establish
physical-device frame pacing, sustained thermals, speaker quality, vibration strength, or production
rewarded-ad rendering. Those remain device checks.
