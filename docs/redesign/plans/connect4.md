# Connect Four — gravity arcade
Reference: gravity line games. Glossy disks, recessed surrounds, occlusion under the rim, accelerated fall, impact bounce, winning-run sweep. A tap locks to its column and every landing has a synchronized click.

## Phase C delivery
- **Juice:** animate gravity from the top slot with a short landing bounce, impact shake, a last-disc halo and a swept winning-four line.
- **Lighting / atmosphere:** layered blue field bevels, deep slot occlusion, and a quiet cyan ambient glow behind the board.
- **Materials / emissive:** cache four finish variants for the red/gold discs; add top-left gloss and additive last-move/win accents.
- **Action audio:** pair each landing with a procedural placement transient, tuned note and haptic; let the host own terminal result audio.
- **Progression / replay:** retain BoardGame/StageSession level cards, stars, saves and retry, with result decoration only—never settle rewards from art.
- **Allocation cleanup:** reuse shaders/Paints, scan the winning run with primitive coordinates, and allocate no draw-time collections.
