# Shared integration requests

Record group, game ID, required public contract and reason. Lead owns shared implementation.

## Phase C · G9 enablement

| Game ID | Engine | Required shared contract | Reason |
|---|---|---|---|
| `brickbreaker` | `BREAKER` | Add a `GameDef` entry with 30 levels; host the owned `BrickBreakerSpecView` through `StageSession`, forwarding start/pause/retry/next-level and a single result with stars through its `RoundCredit`. | The engine now has 30 authored pattern variants, metal multi-hit blocks and explosive chain clears, but remains absent from the catalog and the direct launcher path still produces a `LegacyGameSessionAdapter`. |
| `asteroids` | `SKYHOP` | Add a 30-stage `GameDef`/level registry entry and a `StageSession` host that owns session restore and settles one run result. | The owned view now includes staged splitting fields, UFO encounters and tactical controls; catalog exposure and resumable stage persistence are shared work. |
| `arrowduel` | `REFLEX` | Add a 10-opponent ladder definition and `StageSession` host; store ladder progress/round state and settle each attempt once with the existing progression service. | The view now advances an opponent ladder but currently exposes only the legacy `onScore` callback and cannot persist the current opponent/round. |
| `snake` | `snake` | Add a levelled `GameDef` and host the existing constructor behind `StageSession`; round serialization must preserve maze, body, direction buffer, food and score. | The owned view has 12 maze stages and special food, while the current launcher uses the legacy adapter with no round save/restore contract. |
| `swat` | `swat` | Add an arcade `GameDef` and `StageSession` host; persist best score/stars through the existing progression and result ports. | The owned screen now has multi-target/decoy rounds and streak scoring but only reports a terminal score via `onScore`. |
| `memory` | `memory` | Add 4×4, 5×5 and 6×6 level definitions and host `MemoryView` in `StageSession`; save selected deck, board size, revealed pairs and moves. | The owned screen now supports themed custom Canvas decks and purposeful-play stars but is not connected to the shared session/save service. |

All six engines already have launcher enum cases, but no catalog definitions. Keep these IDs and the existing progression/save services; do not add alternate preferences or settle results from per-action score updates. None of the six owned outer views implements `GameSession`/`StageSession` yet; they remain `PausableGame` screens behind the legacy adapter until the requested shared migration is implemented. The Phase C pass intentionally did not edit `GamesCatalog.kt`, `GamesLauncher.kt`, `GameDef`/level metadata, or shared session code.

G8 — Tower Stacker (`tower`), Ball Run (`ballrun`): no shared API changes requested. Both upgrades use the existing GameJuice, GameAudioPort, ProgressionService, and GameViewport contracts; owned-screen art contains no emoji glyphs.

## Phase C · G1

- G1 / `watersort` — resolved: `DefaultGameAudioPort.playMaterial` forwards clamped intensity to the SoundPool and PCM fallback gain in `GameAudioEngine`.
- G1 / `n2048`: replace the trophy emoji in `GamesShowcaseHost`'s 2048 How-to step with a drawn goal/star glyph via the shared icon system; shared host UI is outside this game-only scope.

- **G5 / checkers, connect4, reversi** — resolved: `BoardArt` now advances its move interpolation only by the time scale returned from `GameJuice.update()`. Session/UI timers and AI scheduling remain unchanged.

- G3 — Word Guess, Hangman, Word Scramble, Trivia — provide a lifecycle-bound
  `GameJuice` draw/update overlay for hosted View-hierarchy games. `GameJuicePort` currently
  has no consumer in these screens, so their local press/reveal animations are used until
  the shared host can render pooled bursts and screen shake without changing game rules.
