# Games Upgrade — Deferred Items

Running list of items deferred to their target batches. Updated after every batch.

## Batch 5 (Arcade)
- 5B: Bubble Shooter, Alien Wave.
- 5C: Piano Tiles (public-domain melodies only), Whack-A-Mole, Chatty Cat.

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
- Pong: AI wins unlock the next rival. Margins 1/3/5 earn 1/2/3 stars; local matches do not advance the ladder.
- BallRunView.kt is 200 lines after extracting swipe handling. Owner will test on a phone after the batches.
- 5A: reserve short gestures for lane swipes; longer drags steer continuously. Use the metal sample for steel. Keep the existing non-test main banner ID.

## Pending device checks
- Pong: check cards, saved unlocks, Hard/Zenith/rally achievements, margin stars, audio, haptics, spin, flashes, two touches and landscape insets.
- Ball Run: consecutive swipes, drag, spin, shadow, zone sweep, speed pitch and silence on pause.
- Tower Stacker: material sounds, rotating slices, wind, skyline and widening after three perfect drops.

## Ads / Release Follow-ups
- Replace `REPLACE_WITH_REAL_INTERSTITIAL_ID` and `REPLACE_WITH_REAL_REWARDED_ID` in `app/src/main/res/values/strings.xml` before running `assembleRelease` / `bundleRelease` (enforced by Gradle task `verifyReleaseAdIds`).
- Wire Play Billing behind the `remove_ads` placeholder flag when ready.
