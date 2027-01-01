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

## Batch 9 (6 Hidden Engines)
- Enable & upgrade Brick Breaker, Asteroids Field, Arrow Duel, Snake, Swat, and Memory in `GamesCatalog.kt` (33 total games).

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

## Pending device checks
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

## Ads / Release Follow-ups
- Replace `REPLACE_WITH_REAL_INTERSTITIAL_ID` and `REPLACE_WITH_REAL_REWARDED_ID` in `app/src/main/res/values/strings.xml` before running `assembleRelease` / `bundleRelease` (enforced by Gradle task `verifyReleaseAdIds`).
- Wire Play Billing behind the `remove_ads` placeholder flag when ready.
