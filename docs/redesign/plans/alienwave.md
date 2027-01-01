# Alien Wave — orbital watch
Reference: formation shooters. Seeded star planes, atmospheric planet edge, emissive fire and segmented boss plating. Wind-up, hit and destruction states must differ. Heavy kills combine 55 ms hit-stop with sparks and low impact.

## Phase C — G7 implementation
- **Juice:** existing hit-stop, shake, flash, pooled burst, haptics and power-up timers now read against distinct hit/kill/wave events; shake uses a decaying deterministic wave.
- **Atmosphere:** cached deep-space gradient, parallax seeded star planes, planet rim and horizon fog band.
- **Materials:** original Canvas silhouettes with glow/core passes for ship, aliens, lasers and bombs; boss plating is segmented. Replaced the shield emoji with a custom-drawn shield.
- **Audio:** action cues use procedural laser, pop/combo, reward, level and explosion sounds.
- **Progression/replay:** StageSession stages, stars, end/retry flow, best score/wave, shields and AdsService stay intact; active wave state can now be restored.
- **Allocation cleanup:** lasers/bombs and particles use bounded pools; score HUD uses cached digit buffers rather than interpolated score strings.
