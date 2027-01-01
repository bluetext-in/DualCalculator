# Game Center redesign

## Owner brief (verbatim)

ROLE: Lead Android game designer, art director and engineer, coordinating parallel sub-agents. Repo: DualCalculator (master). Read AGENTS.md, docs/GAMES_PLAN.md, docs/GAMES_TODO.md and your QA report (qa-data, index.html findings). Owner verdict: current games "look like a kid made it". Goal: every game must look and feel like a Play Store top-100 title, inside one console-quality Game Center. Run ALL phases end to end. Never stop, never ask questions, never wait for review. Log decisions in docs/GAMES_REDESIGN.md.

GOLDEN RULE: never apply vague "make it better/realistic" changes. Every change must name a concrete rendering, animation, audio or gameplay technique from the TECHNIQUE LIBRARY below.

FIRST: write docs/GAMES_REDESIGN.md containing this entire brief so you and every sub-agent can re-read it after any reconnect. Before coding each game, write a short design plan for it (genre references, which techniques apply, what "top-100 quality" means for that game) into docs/redesign/plans/<game>.md.

ENGINEERING RULES
- Do not rewrite games from scratch; upgrade existing code. Keep GameSession, StageSession, ProgressionService, AdsService, save data.
- Files <= 200 lines (split into Ext files). No new third-party libraries or game engines. 2D Canvas only. Fonts only as bundled res/font under SIL OFL (record name + license); fallback sans-serif-black/condensed.
- AGSL RuntimeShader allowed on API 33+ with a Canvas fallback for API 24–32.
- No allocation in onDraw/update; pool objects and particles; cache gradients, shaders, glow bitmaps and textures; 60 fps target; fixed-timestep simulation with render interpolation.
- Same build command (JetBrains JDK 25). Commit + push after each ticket per game. Never stage app/release/*. Never commit a red build.

ORCHESTRATION
- Lead owns shared code: games/core/*, games/ui/*, audio engine, GamesActivity, GamesHub*, GamesLauncher, GamesCatalog, GamesTopBar, theme, fonts. Build Phase A and Phase B first.
- Then spawn sub-agents in parallel (groups below). A sub-agent edits only its own game files plus new files for that game. Shared-code needs go to docs/redesign/requests.md; the lead implements them. Lead merges one game at a time: rebase, build, test, commit, push.

TECHNIQUE LIBRARY (2D Canvas translations of the 3D techniques)
Lighting & atmosphere
- Directional light: every piece gets a top-left highlight (LinearGradient light→base), a darker bottom edge, and a soft drop shadow (offset blurred shape, cached bitmap).
- Ambient occlusion: darker radial gradient where pieces touch boards/cells/each other.
- Distance fog / depth: far parallax layers desaturated and lighter; gradient fog band at the horizon.
- God rays / light shafts: semi-transparent rotated gradient quads with ADD blending, slow drift.
- Sky atmosphere: multi-stop sky gradients per time of day (day, sunset, night, storm, space), sun/moon glow.
Materials & surfaces (PBR look in 2D)
- Wood: procedural grain texture (generated once into a Bitmap, BitmapShader) + varnish highlight.
- Stone/marble: noise texture + specular spot. Felt: fine noise + vignette. Metal/chrome: banded gradient + sharp white specular line. Glass: transparent fill, rim light, inner reflection streak. Clear-coat/glossy pieces: base gradient + elliptical white highlight.
- Surface wear: subtle scratches/noise overlay at 5–10% alpha.
- Emissive: neon/glowing elements drawn twice (blurred glow bitmap with ADD blend + sharp core) = bloom.
- Reflections: mirrored, faded copy of nearby pieces on glossy floors/boards (wet-asphalt look in Ball Run, Pong court, Piano Tiles lanes).
- Water/liquid: wave displacement (sin offsets on the surface path), foam line, depth gradient, transparency (Water Sort, Flappy/Ball Run backgrounds).
- Color grading: a per-game final overlay (warm, cool or neon tint, vignette) for a cinematic look.
Density & world
- Instancing: dense, varied background props (skyline windows, stars, clouds, foliage, debris) generated from seeded variations, drawn from cached bitmaps.
- Parallax: 3–4 layers at different speeds.
Game feel (juice)
- Screen shake with decay on impacts; hit-stop 40–80 ms on big hits; slow-motion on near-misses or the final moment.
- Squash-and-stretch on landing, jumping, merging and pressing; spring easing for UI and pieces.
- Particles: sparks, dust, debris, confetti, smoke, splash, tire/trail smoke, magic trails (pooled).
- Interactive feedback: on hit → hit-stop + object shake + debris + crisp impact sound + haptic.
- Controls: input buffering, coyote time where jumping/falling exists, sub-pixel smooth movement, jitter-free interpolation.
- Multi-state animation: idle / move / action / hit / win states with clean transitions for characters (Flappy bird, Chatty Cat, moles, aliens).
Audio
- A distinct procedural sound for every action (move, place, merge, hit, clear, combo, UI click, reward, win, lose), layered (attack + body + tail), with pitch variation on repeats and a rising pitch for combos. No harsh square-wave beeps. Music quieter than SFX, ducking on big events, one theme per genre.
Progression & loop
- Crisp start screen, combo/streak multiplier, high scores, stars, instant restart with no lag.
- Arcade/endless: 3 escalating speed tiers, risk-reward breakables for bonus points, tactical power-ups (shield, boost, slow-mo), visual zone changes at score milestones, unlockable skins wired to the cosmetics shop.

GENRE RECIPES (apply on top of the library)
- Arcade/endless (Flappy Sky, Ball Run, Tower Stacker, Alien Wave, Pong, Piano Tiles, Whack-A-Mole, Bubble Shooter, Snake, Asteroids, Brick Breaker, Swat): parallax + emissive bloom + particles + speed tiers + zone themes + power-ups + skins.
- Board (Checkers, Connect Four, Reversi, Gomoku, Tic Tac Toe, Dots & Boxes): real material boards (wood, stone, felt, glass), glossy lit pieces with shadows and AO, smooth piece motion with bounce, last-move glow, animated win line.
- Puzzle/sort (2048, Water Sort, Wood Block, Falling Blocks, Sudoku, Minesweeper, Lights Out, Memory): tactile tiles with bevels and press depth, satisfying merge/clear bursts, liquid shader feel in Water Sort, clean readable typography.
- Word/card (Word Guess, Hangman, Word Scramble, Trivia, Blackjack): premium tile/card faces with shadows and flip animation, felt table and chip stacks with realistic shading, letter-tile spring physics, clear typographic hierarchy.
- Pet/sim (Chatty Cat): multi-state character animation (idle breath, blink, tail, happy, sleepy), room with lighting and soft shadows.
- Aim/physics (Arrow Duel): trajectory guide, wind particles, arrow trail, terrain layers with fog.

QUALITY GATE (replaces owner review — apply to every changed screen)
Capture with the emulator QA harness (phone.py snap). Score 1–5: (1) no default Android widgets, (2) one-line title, uncluttered frame, (3) play area fills the safe area and is centered, (4) pieces have light, shadow and highlight, (5) consistent design-system HUD and buttons, (6) clear hierarchy and contrast, (7) juice present on main actions, (8) feels like a top-100 Play Store game. Any score < 4 → fix and re-capture (up to 3 iterations), then log the remaining gap in GAMES_TODO.md. Save before/after contact sheets per batch in docs/redesign/.

PHASE A — BUG FIXES (lead, one commit each)
A1 No simulation, timers or rewards until Start (Flappy Sky, Ball Run, all real-time games); award each result exactly once.
A2 Daily missions update from the same result path as Profile stats (StageSession/ProgressionService/DailyService) + unit test.
A3 Brick Breaker init crash (updateBoosterButtons before widePaddleBtn is assigned).
A4 Hub search must not filter Home/Profile; clear the query when leaving Library; fix the "1 GAMES" counter.
A5 Migrate the 5 Word/Card and 6 board games still on legacy constructors to StageSession + host.
A6 Non-game bugs: Draw & Markup export maps preview coordinates to bitmap space; Insert to Calc returns the result; Files refreshes after permission is granted; Bin long-press offers Restore; Files opens audio/video in the app's own players ("Open with…" secondary); Ctrl+N adds a session; financial results rounded to 2 decimals; Rotate & Flip gets Flip; Discount, Tax & Tip gets tax and tip inputs.

PHASE B — CONSOLE DESIGN SYSTEM (lead, games/ui/)
B1 GameTheme.kt tokens: dark console palette (#05070D→#0B1220), glass surfaces (white 6–10%, 1dp light border), category accents (Board amber, Puzzle cyan, Word lime, Card emerald, Arcade magenta), radii 20/28dp, spacing 4/8/12/16/24/32, type scale (display 34sp black, title 22sp bold, label 13sp medium caps +0.08), coloured glow elevation, motion 180ms easeOutCubic, press = scale 0.96 + light haptic.
B2 Custom-drawn components: ConsoleButton (primary/secondary/icon), Chip, Segmented control, HUD bar, Star row, Coin/XP pill, Modal card (Start/Pause/End with cover-art header), Toast, drawn icon set (no emoji anywhere).
B3 GameHostFrame: immersive full screen; back chevron, one-line title with ellipsis, pause button; sound/music/haptics/orientation move into the Pause card and hub Settings sheet; fixed bar height; one HUD component for all games.
B4 GameCoverArt.kt: unique procedural cover for each of the 33 games using the technique library (genre gradient, lit hero motif, bloom, vignette, light sweep), cached Bitmap per size.
B5 Hub (PS5/Xbox style): animated dark gradient shifting to the focused game's accent; "Continue playing" hero; horizontal category shelves of 16:10 covers, focused tile scales 1.08 with glow; Library grid with chips + search; Profile with level ring, XP bar, coins, stars, achievement badges, daily mission cards; solid bottom nav with drawn icons; banner only in its reserved hub slot.
B6 Reference games built by the lead to set the bar: Tic Tac Toe (glass board, glowing animated X/O strokes, win-line sweep), Piano Tiles (4 full-screen lanes, glossy tiles with press depth, lane reflections, tap bursts, falling-note background), Flappy Sky (4-layer parallax, god rays at sunset, shaded multi-state bird, textured pipes, feather particles). Pass the quality gate, then write docs/redesign/STYLE_GUIDE.md (screenshots + code patterns) for the sub-agents.

PHASE C — ALL OTHER GAMES (parallel sub-agents, 6 tickets per game, build + commit after each ticket)
Ticket 1 Game feel / juice. Ticket 2 Lighting & atmosphere. Ticket 3 Materials, surfaces & emissive. Ticket 4 Audio feedback. Ticket 5 Progression & loop (start screen, combos, high scores, stars, instant restart, skins where relevant). Ticket 6 Performance cleanup (pooling, cached bitmaps, no per-frame allocation, 60 fps check).
Groups:
  G1 Minesweeper, Water Sort, 2048, Lights Out
  G2 Sudoku, Wood Block, Falling Blocks
  G3 Word Guess, Hangman, Word Scramble, Trivia
  G4 Blackjack, Chatty Cat, Whack-A-Mole
  G5 Checkers, Connect Four, Reversi
  G6 Gomoku, Dots & Boxes (+ shared board AI: Easy/Medium/Hard, alpha-beta with time limit off the UI thread, if missing)
  G7 Pong, Bubble Shooter, Alien Wave
  G8 Tower Stacker, Ball Run
  G9 Brick Breaker, Asteroids Field, Arrow Duel, Snake, Swat, Memory (finish GAMES_PLAN.md P7 features; lead enables them in GamesCatalog)
Every game must pass the quality gate before merge.

FINAL (lead)
- All 33 games launch from the hub; none on LegacyGameSessionAdapter.
- Full regression capture of hub + all 33 games; docs/redesign/all-games-after.png and all-games-before-after.png.
- Update GAMES_TODO.md (physical-device checks: audio, haptics, real ads).
- Final report (max 15 lines): commits, test count, quality-gate score per game, remaining gaps, contact-sheet paths.

Start now with Phase A and continue through FINAL without stopping.

## Decision log

- Baseline `389552e`: the audit pack retains 412 captures and the findings in `index.html`. Its ephemeral `qa-data` harness was removed, so recreate `phone.py` with explicit test-device selection. Never target the owner's emulator.
- Keep all six board `BoardGame` → `StageSession.host` routes and their existing background alpha-beta search. Validate instead of repeating the migration. Do not change persisted game IDs.
- Use original Canvas art with system sans-serif-black / sans-serif-condensed. No new fonts, engines, permission changes, or production ad units. Treat 60 fps as a measurement target, not an inference from a successful build.
- A1: Start is an input boundary, not a decorative overlay. Gate attachment, simulation, touches and resumes. A rewarded continuation retains its round credit; Retry creates a new one. Flight and runner cards remained open for 7/8 seconds before input.
- A2: Profile and daily progress share the same preferences edit. Count a new play once, then only improvements in wins, stars and best on a continuation. A local win is eligible when Profile counts it as a win.
- A3: Build the first brick field after both tactical booster controls exist. Check construction with a real Android host, not just a JVM mock.
- A4: Library owns the search term. Tab transitions reset filters, Saved counts favorites and Profile counts the full collection. Dismiss the IME on submit to protect the play surface.
- A5: Keep the six hosted boards; migrate five word/card views without replacing their rules. Use actual moves for Word Guess and active seconds for Scramble. Trivia suspends its pending answer and Blackjack stores the exact remaining deck, hands and virtual wager. One hand/word is one result.
- A6: Retain markup in image coordinates, invert the fit transform at input, and project it for preview. Use sampled EXIF decode and a document destination. Both tax and tip apply to the discounted pre-tax amount, rounded independently to cents. Preserve internal computation precision. Files routes audio/video to app players with an explicit secondary chooser. Long-press opens actions; Select still enters multi-select.
- B1: “Orbit” is the original visual family: graphite field, restrained color halo, white etched borders, one strong category color, upper-left key light. Body text is neutral and the primary CTA uses dark ink over a light accent. All fonts are system fallbacks, not distributed assets.
- B2: First start-card capture had inadequate CTA contrast. Move the gloss gradient and focus rim into state drawables; keep icons as cached Canvas paths. Use stable reward totals and a spring star row rather than allocating strings on animation frames.
- B3: Fixed 56dp single-line HUD and one safe-area owner. The header pauses the active host, including after interruptions. Move preferences to shared cards. Use a separate, explicitly sized 22dp PathShape layer for glyphs after a blank-icon capture. Preload note attacks; switch genres at eight-step boundaries and ramp the ends of PCM buffers to zero.
- B4: One original silhouette per engine, authored as 320×200 Canvas geometry; seeded highlights, upper-left specular lobes, contact shadows and vignette. Off-thread software rasterization, 16 MiB size-keyed cache. The independent sweep layer only invalidates during the moving part of its cycle. No stock artwork.
- B5: Move the solid nav and reserved banner outside the scrolling body. Use the last launched game as the resume hero; use 16:10 category shelves, bookmark controls, a ring meter and goal progress bars. Iteration 1 exposed off-center nav text and completed-but-locked badges, so center labels and run achievement settlement after all recorded results.
- B6/Tic Tac Toe: Preserve wood/stone/felt indices and append glass. Use cached board shaders, additive strokes, two-tone contact edges, 300ms reveals and a 360ms winning-window sweep. Local three-in-a-row produced 3 stars.
- B6/Piano: 120 Hz substeps, interpolated tile coordinates, full-height reflective lanes, three tempo tiers, perfect-center bonus, ten-note shield and rendered rose/jade skins. The first capture clipped the outer-lane combo label, so constrain its anchor independently of the hit position.
- B6/Flappy Sky: Add interpolated fixed-step flight, bounded pipe/cloud pools, three speed tiers, five world themes, shield/boost/slow-time pickups, near-miss feedback, bird squash/blink/tilt, precomputed cloud parallax, horizon fog, sun/moon glow, and additive drifting light shafts. Render shader/path/matrix resources once; keep gameplay paints and digit output cached. Fix the continuation pool cleanup to remove passed pipes with an index loop.
- B6/Flappy quality gate: disposable `DCConsoleQA` captures at 1080×2280 showed the shared start card, live flight, and flap response; a first HUD capture exposed overlapping zone text, fixed by separating the labels. Scores: Tic Tac Toe 5/5/4/5/4/5/5/4, Piano Tiles 5/5/5/5/4/4/5/4, Flappy Sky 5/5/5/4/4/4/4/4. Before/after sheets are `docs/redesign/b6-before-after.png` and `docs/redesign/b6-after.png`; see `docs/redesign/STYLE_GUIDE.md` for reusable patterns. `bash docs/redesign/qa/verify.sh` passed: 106 tests, 0 failures/errors/skips. Emulator captures do not verify physical-device audio/haptics or sustained frame pacing.
- Phase C/G7 (2027-01-01): Pong gained impact feedback, cached ion-court lighting, lit skinned ball materials, rally-scaled SFX and a saved best-rally record; Bubble Shooter gained pooled hit sparks, a gradient reef/glass bubbles, action/combo SFX and resumable round serialization; Alien Wave gained a cached planet/starfield, emissive Canvas ship/enemy/projectile art, procedural action cues, bounded particles and resumable wave state. No shared files or AdsService contracts changed. Physical-device audio/haptics and 60 fps remain unverified.
- B6 is committed and pushed as `86fbe95`. Phase C G1–G9 is now active; agents own only their assigned game files, while the lead retains catalog/launcher/shared-code changes and final QA. Release build artifacts are intentionally excluded from staging.
- Phase C G1–G9 source passes are integrated in the worktree. The six hidden engines are now in the 33-game catalog, have StageSession save/restore hooks, and use an explicit GameSession-host requirement in `GamesLauncher`; the launcher no longer silently wraps missing sessions with `LegacyGameSessionAdapter`. Unit coverage asserts all 33 engine IDs and hidden-stage pack sizes.
- P8 disposable-emulator check opened all 33 catalog entries and tapped Start/play once; all returned valid 1080×2280 captures (`app/build/console-qa/all-games/`). This is not a full rules/regression playtest. `docs/redesign/all-games-after.png` is the 33-screen contact sheet; `all-games-before-after.png` contains available audit baselines and explicitly marked missing baseline slots for six engines.
- P8 visual-gate limitation: the contact sheet still shows screens that are sparse, contain unrefined/native-looking game controls, or have content occupying only part of the safe area. Do not mark the 33 per-screen quality gates complete from route smoke captures. Physical-device audio/haptics/ads and sustained performance also remain open in `docs/GAMES_TODO.md`.
