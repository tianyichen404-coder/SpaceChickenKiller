package com.spacechickenkiller.game;

/** Shared Normal-only presentation derived from the authoritative breach threshold. */
final class NormalDefenseLineVisual {
    static final String DEFAULT_ASSET_PATH = "art/normal/defense/defense_line.png";
    static final NormalDefenseLineVisual DEFAULT = new NormalDefenseLineVisual(DEFAULT_ASSET_PATH,
        NormalLevelController.WIDTH, 160f);

    final String assetPath;
    final float renderWidth;
    /** Distance from the sprite's bottom to its bright top-edge energy beam. */
    final float beamOffsetFromBottom;

    NormalDefenseLineVisual(String assetPath, float renderWidth, float beamOffsetFromBottom) {
        if (assetPath == null || assetPath.isEmpty() || renderWidth <= 0f
                || beamOffsetFromBottom < 0f)
            throw new IllegalArgumentException("Invalid Normal Defense Line visual");
        this.assetPath = assetPath;
        this.renderWidth = renderWidth;
        this.beamOffsetFromBottom = beamOffsetFromBottom;
    }

    float renderHeight(int sourceWidth, int sourceHeight) { return renderWidth * sourceHeight / sourceWidth; }
    float bottomForBeam() {
        return NormalLevelController.BOTTOM_DEFENSE_LINE_Y - beamOffsetFromBottom;
    }
}
