# Gomoku — stone garden
Reference: traditional five-in-a-row, staged like a polished stone set on a lacquered board. Keep all 225 intersections, existing rules, and responsive background AI.

1. **Juice:** ease the newly placed stone through a short squash/bounce, ring the last move, and sweep the winning five with a restrained gold glow.
2. **Lighting:** layer a warm upper-left varnish sheen over the existing material surface; keep grid and stones high contrast.
3. **Materials:** draw black and ivory stones with cached radial light gradients, specular glints, and offset contact shadows; rely on the shared cached board grain.
4. **Action audio:** retain material impact/haptics, add the preloaded `place` strike, and a rising `combo` cue on five.
5. **Progression/replay:** retain StageSession start/retry/result cards, difficulty levels, stars, undo/hints, and serialized move/assist/material saves; the host owns scoring and replay settlement.
6. **Performance:** cache all paints, shaders, and one transform matrix; keep drawing loops allocation-free and leave alpha-beta search on its existing worker.

All board motifs are Canvas geometry; no emoji glyphs are used as game art.
