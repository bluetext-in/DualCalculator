# Game Center upgrade

Fully migrated: GameSession save/restore, GameViewport + insets, shared Start/Pause/End cards, juice, material sounds + haptics, LevelDef stars via ProgressionService, 3–5 achievements, rewarded hint/undo/continue where it fits, cosmetics only if rendered, no per-frame allocation.

## 5B/5C cleanup
Bubble Shooter: preallocated BooleanArray visited grids and IntArray flood queue. Alien Wave: ArcadePool lasers/bombs, indexed updates without removeAll, iterators or frame lambdas.

## P5 board
Easy/Medium/Hard AI (Hard = alpha-beta minimax, depth + time limit, off UI thread), short thinking delay, last-move highlight, move hints, undo, win animation, 2-player same device, wood/stone/felt boards with matching sounds.

- Gomoku: stone bounce.
- Checkers: forced-capture option, animated multi-jumps, king crown.
- Dots & Boxes: 3x3–6x6 with box fill.
- Connect Four: gravity drop + bounce.
- Tic Tac Toe: unbeatable Hard + 4x4.
- Reversi: sequential flips + side counts.

## P6 word/card
- Word Guess: daily + practice, 4/5/6 letters, flip/shake, keyboard colours, share grid text.
- Hangman: categories + difficulty, stroke animation, coin hint.
- Word Scramble: length-scaling levels, timed mode, spring tiles, shuffle, bonus words.
- Trivia: category packs, 50/50 + skip, timer ring.
- Blackjack: table tiers, deal/flip animation, chip stacks, Split, Insurance, multi-deck shoe.

## P7 hidden games
Add GameDef entries and fully migrate:

- Brick Breaker: 30 levels, multi-hit/metal/explosive bricks.
- Asteroids Field: stages, splitting, thrust flame, UFO.
- Arrow Duel: 10-opponent ladder, wind, arrow trail, terrain.
- Snake: smooth movement, maze levels, special food.
- Swat: multiple targets + decoys, splat.
- Memory: 4x4–6x6, flip animation, themed decks, stars.

## P8 final
Confirm all 33 games launch from hub routing, list any still on LegacyGameSessionAdapter, update GAMES_TODO.md Pending device checks for every game. Phone checks are owner-run.
