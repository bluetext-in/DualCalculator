# Dots & Boxes — circuit competition
Reference: pencil-and-paper enclosure games reimagined as a compact illuminated circuit. Preserve 3×3–6×6 sizes, edge hit mapping, scoring chains, extra turns, and the existing save model.

1. **Juice:** grow each new link from its center, spring newly claimed glass boxes, and send staggered claim rings across double captures.
2. **Lighting:** add an upper-left field sheen, metal terminal highlights, and a restrained emissive edge pass.
3. **Materials:** use cached metal radial gradients for terminals, dark contact edges, and inset translucent box fills with rim highlights.
4. **Action audio:** layer the preloaded pencil edge sound over material audio; play one pitched coin cue per captured box, including pairs.
5. **Progression/replay:** retain StageSession start/retry/results, level stars, undo/hints, and serialized move/assist/material state; show a brief Canvas “EXTRA TURN” callout after captures without changing turn rules or saves.
6. **Performance:** cache paints, gradients, matrices, and blend mode; draw by indexed loops without per-frame object creation.

All board motifs are Canvas geometry; no emoji glyphs are used as game art.
