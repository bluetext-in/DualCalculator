# Games Upgrade — Deferred Items

Running list of items deferred to their target batches. Updated after every batch.

## Batch 5 (Arcade)
- Flappy Sky: parallax 3-layer sky worlds (Day, Sunset, Night, Storm, Space) and moving pipes.
- Ball Run: 25 distance-goal levels, speed lines, coyote time, buffered lane swipes, near-miss bonus; ball skin cosmetics slot.
- Remaining Arcade games (Tower Stacker, Pong, Bubble Shooter, Alien Wave, Piano Tiles, Whack-A-Mole, Chatty Cat).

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

## Ads / Release Follow-ups (from Batch 4)
- Replace Google test `admob_interstitial_unit_id` and `admob_rewarded_unit_id` in `app/src/main/res/values/strings.xml` with real AdMob unit IDs before Play Store production rollout.
- Wire double-coin rewarded button on End cards and Play Billing behind the `remove_ads` placeholder flag when ready.
