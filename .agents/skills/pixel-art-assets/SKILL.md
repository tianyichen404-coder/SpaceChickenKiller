---
name: pixel-art-assets
description: Create or replace game pixel-art PNG assets when they must remain genuinely low-resolution, editable, and integer-nearest scalable.
---

# Pixel-art assets

Use this workflow for source art that must remain editable in Piskel or Aseprite.

- Inspect the game viewport, gameplay anchor, renderer, and available composition space before choosing dimensions.
- Draw the native source at its real low resolution using only integer-coordinate, hard-edged opaque or transparent pixels. Do not generate high-resolution artwork and pixelate it later.
- Keep the source PNG and create runtime PNGs only through integer nearest-neighbor scaling. Configure runtime texture filtering as Nearest.
- Use a small named palette; do not introduce antialiased or partially transparent edge pixels.
- Derive render placement from the authoritative gameplay coordinate and verify the intended beam/anchor offset.
- Validate source/runtime dimensions, integer scale, palette, alpha, transparent background, and per-pixel nearest-neighbor expansion before integration.
