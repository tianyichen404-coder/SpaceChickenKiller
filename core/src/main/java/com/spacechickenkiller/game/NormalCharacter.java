package com.spacechickenkiller.game;

/** Normal-mode pilot selection. More ships can be added here without touching Training or Roguelike. */
public enum NormalCharacter {
    DEFAULT("NOVA BURST"),
    CRIMSON("MISSILE STORM");

    private final String abilityName;

    NormalCharacter(String abilityName) { this.abilityName = abilityName; }

    /** The HUD and character-select callers share the one authoritative ability label. */
    public String abilityName() { return abilityName; }
    public boolean usesMissileStorm() { return this == CRIMSON; }
}
