# Games Upgrade — Deferred Items

Running list of items deferred to their target batches. Updated after every batch.

## Batch 5 (Arcade)
- Follow-up: rewarded Bubble hint and remaining frame allocation cleanup in the arcade games.

## Batch 6 (Puzzle & Sort)
- Falling Blocks: real `LevelDef` packs & stars (marathon, sprint 40 lines, ultra 2 min), Hold, next-3 preview, 7-bag randomiser.
- 2048: real `LevelDef` packs & stars (512 / 1024 / 2048 / 4096, 5×5 and 6×6 boards), slide animation, swipe buffering.
- Wood Block, Sudoku, Minesweeper, Lights Out, Water Sort (board skin cosmetics appear when migrated).

## Batch 7 (Board)
- Easy/Medium/Hard AI (alpha-beta minimax off UI thread), 2-player mode, undo, material textures & sounds for all 6 board games.

## Batch 8 (Word & Card)
- Word Guess, Hangman, Word Scramble, Trivia Quiz, Blackjack (card back cosmetics appear when migrated).

## Batch 9 (6 Hidden Engines)
- Enable & upgrade Brick Breaker, Asteroids Field, Arrow Duel, Snake, Swat, and Memory in `GamesCatalog.kt` (33 total games).

## Decisions
- Piano uses public-domain melody excerpts with two miss retries. Mole targets increase every level. Cat styles are free and saved locally.
- Bubble Shooter: 30 column layouts then 30 generated boards. Win by clearing or hitting the score goal; stars use shots remaining.
- Alien Wave: five waves per stage, stars for surviving lives. Every eighth kill rotates the power-up.
- Pong: AI wins unlock the next rival. Margins 1/3/5 earn 1/2/3 stars; local matches do not advance the ladder.
- BallRunView.kt is 200 lines after extracting swipe handling. Owner will test on a phone after the batches.
- 5A: reserve short gestures for lane swipes; longer drags steer continuously. Use the metal sample for steel. Keep the existing non-test main banner ID.

## Pending device checks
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
