# Games Upgrade — Deferred Items

Running list of items deferred to their target batches. Updated after every batch.

## Batch 5 (Arcade)
- Follow-up: rewarded Bubble hint and remaining frame allocation cleanup in the arcade games.

## Batch 6 (Puzzle & Sort)
- Follow-ups: 2048 slide animation and shared pause card, remaining board viewport integration, puzzle reward options and frame allocation cleanup.

## Batch 7 (Board)
- Six board games now use `BoardGame` and `StageSession`. Test on a phone as listed below.

## Batch 8 (Word & Card)
- Word Guess, Hangman, Word Scramble, Trivia Quiz, Blackjack (card back cosmetics appear when migrated).

## Batch 9 (6 Hidden Engines) — integrated
- Added Brick Breaker, Asteroids Field, Arrow Duel, Snake, Swat, and Memory to `GamesCatalog.kt`, routed all six through StageSession hosts, and registered level packs (30/30/10/12/30/3). Emulator route smoke launched all 33; process-recreation and full round-result flows remain unverified.

## Phase C — G8 (Tower Stacker & Ball Run)
- Implemented the six game-owned tickets for both games. Existing rules, GameSession save/restore, result settlement, stars/rewards, continuation, and AdsService integration remain unchanged.
- Shared UI/audio contracts were sufficient; no shared code was changed. Emulator visuals, physical-device audio/haptics, and sustained frame pacing remain owner/device checks.

## Decisions
- Board modes: Easy plays randomly; Medium and Hard use background alpha-beta with 100/450 ms budgets. Hard solves standard Tic Tac Toe and reserves defensive pairs on 4×4. Drawing Hard clears the stage without adding a win. Two players share one device.
- Boards: one free solo hint per round, then an optional rewarded ad unlocks further hints when available. Local hints and undo are free. A clear earns 3/2/1 stars for zero/one/two or more assists. Undo rewinds the computer's entire reply, including extra moves.
- Puzzle stages: time and moves use lower winning scores. Water Sort uses reversible generation with a solution trace. Sudoku difficulty uses clue removal, not human solving techniques.
- Piano uses public-domain melody excerpts with two miss retries. Mole targets increase every level. Cat styles are free and saved locally.
- Bubble Shooter: 30 column layouts then 30 generated boards. Win by clearing or hitting the score goal; stars use shots remaining.
- Alien Wave: five waves per stage, stars for surviving lives. Every eighth kill rotates the power-up.
- Pong: AI wins unlock the next rival. Margins 1/3/5 earn 1/2/3 stars; local matches do not advance the ladder.
- BallRunView.kt is 200 lines after extracting swipe handling. Owner will test on a phone after the batches.
- 5A: reserve short gestures for lane swipes; longer drags steer continuously. Use the metal sample for steel. Keep the existing non-test main banner ID.

## Phase C G7 status — 2027-01-01
- Pong, Bubble Shooter and Alien Wave received their six game-scoped upgrades. Existing rules, StageSession/GameSession, progression, saves and AdsService paths remain in place.
- Verification is the repository QA script; emulator visuals, physical-device audio/haptics and sustained frame pacing remain owner-run checks below.

## Pending device checks
- Visual-gate follow-up: the 33-play contact sheet is route smoke evidence, not proof every game scores 4/5+. Rework and recapture any screen with native-looking controls, sparse play-area occupancy, or portrait letterboxing before calling the gate passed. In particular inspect Water Sort, Chatty Cat, Falling Blocks, Hangman, Whack-A-Mole, Asteroids Field, and Arrow Duel against all eight rubric items.
- P8 disposable-emulator routing: all 33 catalog entries opened; each rendered a start or ready screen and accepted its first start/play input. Captures: `app/build/console-qa/all-games/`. This confirms routing/input only, not complete rule coverage.
- Brick Breaker and Asteroids Field after controls redesign: Canvas controls and expanded play areas captured at `app/build/console-qa/all-games/28-brick-breaker-play.png` and `29-asteroids-field-play.png`. Still need result/retry, pause/restore, level transitions, audio/haptics, and sustained frame-pacing checks.
- Hidden-game sessions: all six StageSession hosts (Brick Breaker, Asteroids Field, Arrow Duel, Snake, Swat, Memory) passed a disposable-emulator pause/resume smoke check after clearing only that QA app's data. Still verify process-recreation round restore, exactly-once stage results, rewards/next-level behavior, and physical-device input/audio/haptics.
- Baselines are absent in the supplied audit pack for Brick Breaker, Asteroids Field, Arrow Duel, Snake, Swat, and Memory. `all-games-before-after.png` marks these slots as missing rather than fabricating a baseline.
- Flappy Sky: verify flight audio and haptic strength, rewarded continuation with/without a ready ad, stage-clear rewards exactly once, zone changes, shield/boost/slow-time pickups, and sustained 60 fps on a physical device.
- All boards: switch Easy/Medium/Hard and local play, check wood/stone/felt rendering and sounds, haptics, free/rewarded hints with and without ads, stars, achievements, portrait/landscape insets, pause during AI, save/reopen, undo and retry.
- Tic Tac Toe: 3×3 and 4×4 wins and draws, Hard draw stars, last mark and win pulse.
- Connect Four: tap high and low in a column, full columns, gravity and bounce, diagonal wins.
- Reversi: legal moves, sequential flips, counts, forced passes and final score.
- Checkers: forced/free capture, select and jump, multi-jump restore, promotion crown and king movement.
- Dots & Boxes: sizes 3×3 through 6×6, edge hit areas, two-box fill, scoring chains and undo.
- Gomoku: edge intersections, hint and stone bounce, five in each direction, overlines and last-stone marker.
- Falling Blocks: marathon, sprint, ultra timer, hold, next three, lock delay, kicks and rewarded continue.
- 2048: goals and sizes, rapid swipes, restore, stars and undo.
- Wood Block: placement glow, no-moves warning, rotation, streak and endless.
- Sudoku: four difficulties, notes, hints, three mistakes and timer pause.
- Minesweeper: first reveal, chord, hold to flag and Expert pinch/pan.
- Lights Out: levels 1, 21 and 36, hint rings, ripple and move stars.
- Water Sort: arc, wobble, three undos, extra tube purchase/reward and next level.
- Piano Tiles: listen to all three melodies, check holds, two miss replays, endless and pause.
- Whack-A-Mole: compare levels 1 and 15, combo, gold, bombs, hammer impact and timer.
- Chatty Cat: pet reactions, needs, hat/collar persistence, all three fishing speeds, streak and pause.
- Bubble Shooter: levels 1/30/31/60, wall guide, swap, bomb, rainbow, cascade sounds, falling groups and shot limits.
- Alien Wave: wave banners, boss health and hit-stop, spread, rapid fire, shield, stars, pause and stage transitions.
- Pong: check cards, saved unlocks, Hard/Zenith/rally achievements, margin stars, audio, haptics, spin, flashes, two touches and landscape insets.
- Ball Run: consecutive swipes, drag, spin, shadow, zone sweep, speed pitch and silence on pause.
- Tower Stacker: material sounds, rotating slices, wind, skyline and widening after three perfect drops.
- Word Guess: daily seed and practice, 4/5/6-letter rounds, keyboard colour states, flip/shake timing, share-grid text, and audio/haptics.
- Hangman: category/difficulty packs, staged stroke animation, coin hint, state restore, and audio/haptics.
- Word Scramble: short/long word scaling, timed mode, spring tiles, shuffle and bonus words, and audio/haptics.
- Trivia Quiz: category packs, 50/50 and skip, timer ring, result settlement, and audio/haptics.
- Blackjack: table tiers, deal/flip, chip stacks, Split, Insurance, multi-deck shoe, and audio/haptics.
- Brick Breaker: levels 1/30, multi-hit/metal/explosive bricks, power-ups, rewarded continue, orientation, and audio/haptics.
- Asteroids Field: stage changes, split rocks, thrust flame, UFO, collision feedback, and audio/haptics.
- Arrow Duel: ladder opponents, wind, trajectory/trail, terrain, hit feedback, and audio/haptics.
- Snake: smooth turns, maze stages, special food, collision, restore, and audio/haptics.
- Swat: target/decoy distinction, splat feedback, score/timer, hit bounds, and audio/haptics.
- Memory: 4×4–6×6 grids, flip timing, themed decks, star thresholds, restore, and audio/haptics.
- Gomoku: full Easy/Medium/Hard and local-game routes, 5-in-a-row directions, move hint/undo, win sweep, save/restore, AI pause and audio/haptics.

## Ads / Release Follow-ups
- Replace `REPLACE_WITH_REAL_INTERSTITIAL_ID` and `REPLACE_WITH_REAL_REWARDED_ID` in `app/src/main/res/values/strings.xml` before running `assembleRelease` / `bundleRelease` (enforced by Gradle task `verifyReleaseAdIds`).
- Wire Play Billing behind the `remove_ads` placeholder flag when ready.
