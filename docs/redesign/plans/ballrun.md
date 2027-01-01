# Ball Run — night express
Reference: lane runners and arcade racers. Wet-road mirrored obstacles, desaturated skyline, emissive rails, banking sphere, smoke and subpixel lane changes. Landmarks indicate three speed bands; clear lanes and hazards remain distinct. Freeze the track behind menus.

## Phase C tickets
1. **Juice:** apply visual-only lane squash, smooth deterministic impact shake, short shield hit-stop, and near-miss slow motion.
2. **Atmosphere:** layer a window-lit skyline, horizon haze, restrained drifting shafts, and wet-road highlights.
3. **Materials:** cache the skin-specific ball gradients; give hazards contact edges and rails a soft glow/core pass.
4. **Audio:** cue movement, pickups, speed tiers, near-misses, impacts, and clears through the existing audio port; retain speed-driven rolling.
5. **Progression/replay:** restore the persisted best score in the live view and ready card; preserve stars, rewards, shield continuation, and retry behavior.
6. **Allocation cleanup:** recycle track rows and particles, cache all shaders, draw changing numbers from buffers, and keep lane rules unchanged.
