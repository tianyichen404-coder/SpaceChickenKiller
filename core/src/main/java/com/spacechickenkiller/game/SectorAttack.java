package com.spacechickenkiller.game;

/** Telegraph and collision use the same geometry. No damage before the final pulse.
 * Sector 2: alternating rails; 3: two banks with a gate; 4: a marked blast;
 * 5: cycles all three then closes a cross around the pilot's old position. */
final class SectorAttack {
    enum Pattern { RAILS, GATE, BLAST, CROSS }
    static final float PULSE = .28f;
    final float[] left = new float[5], right = new float[5];
    float x, y, warning, remaining, radius;
    int count, sequence;
    Pattern pattern;

    boolean active() { return remaining > 0; }
    boolean firing() { return active() && remaining <= PULSE; }
    float charge() { return Math.min(1, 1 - (remaining - PULSE) / warning); }
    void start(int sector, int phase, float px, float py, float pace) {
        int index = sequence++;
        pattern = sector == 5 ? Pattern.values()[index % 4] : Pattern.values()[sector - 2];
        count = 0;
        x = px; y = py;
        warning = (1.85f - .1f * phase) / pace;
        remaining = warning + PULSE;
        switch (pattern) {
            case RAILS:
                for (int i = 0; i < 5; i++) {
                    float middle = 80 + (index % 2) * 160 + 320 * i;
                    lane(middle - 65, middle + 65);
                }
                break;
            case GATE:
                // The nearest safe point is always reachable, including from a corner on Ace.
                x = NormalLevelController.clamp(px + (index % 2 == 0 ? 270 : -270), 190, 1410);
                float halfGap = 170 - 12 * phase;
                lane(0, x - halfGap);
                lane(x + halfGap, NormalLevelController.WIDTH);
                break;
            case BLAST: radius = 150 + 18 * phase; break;
            case CROSS: lane(px - 85, px + 85); radius = 85; break;
            default: throw new AssertionError(pattern);
        }
    }
    private void lane(float l, float r) { left[count] = l; right[count++] = r; }
    boolean hits(float px, float py) {
        if (!firing()) return false;
        float pad = NormalLevelController.PLAYER_RADIUS;
        for (int i = 0; i < count; i++) if (px > left[i] - pad && px < right[i] + pad) return true;
        if (pattern == Pattern.BLAST) return (px-x)*(px-x) + (py-y)*(py-y) < (radius+pad)*(radius+pad);
        return pattern == Pattern.CROSS && Math.abs(py - y) < radius + pad;
    }
    String hint() {
        switch (pattern) {
            case RAILS: return "SOLAR RAILS   /   LEAVE THE STRIPES";
            case GATE: return "PRISM GATE   /   ENTER THE GAP";
            case BLAST: return "VOID BLOOM   /   ESCAPE THE CIRCLE";
            default: return "CROWN CROSS   /   MOVE DIAGONALLY";
        }
    }
}
