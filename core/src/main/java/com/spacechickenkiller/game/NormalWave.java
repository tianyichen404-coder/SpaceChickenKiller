package com.spacechickenkiller.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** An authored timeline. Every coordinate describes a TOP entry, never an arena spawn. */
public final class NormalWave {
    public final String name;
    public final List<Spawn> spawns;

    public NormalWave(String name, Spawn... entries) {
        this.name = name;
        List<Spawn> sorted = new ArrayList<>();
        Collections.addAll(sorted, entries);
        sorted.sort(Comparator.comparingDouble(s -> s.time));
        spawns = Collections.unmodifiableList(sorted);
        if (spawns.isEmpty()) throw new IllegalArgumentException("A wave needs at least one enemy");
    }

    public static final class Spawn {
        public final float time, x, topOffset, combatX, combatY;
        public final float assaultEntrySpeed, assaultHoldDuration, assaultAdvanceSpeed, horizontalAmplitude, horizontalFrequency;
        public final NormalEnemy.Kind kind;
        public final NormalEnemy.Path path;
        public final NormalEnemy.AssaultMotion assaultMotion;

        public Spawn(float time, float x, float topOffset, NormalEnemy.Kind kind, NormalEnemy.Path path) {
            this(time, x, topOffset, kind, path, Float.NaN, Float.NaN, Float.NaN, Float.NaN, Float.NaN, Float.NaN, Float.NaN,
                NormalEnemy.AssaultMotion.STRAFE);
        }

        /** combatY is authored only for paths which establish a combat position. */
        public Spawn(float time, float x, float topOffset, NormalEnemy.Kind kind, NormalEnemy.Path path, float combatY) {
            this(time, x, topOffset, kind, path, x, combatY, 150f, 6f, 80f, 38f, .85f, NormalEnemy.AssaultMotion.STRAFE);
        }

        /** Complete authored combat profile for an ASSAULT enemy. */
        public Spawn(float time, float x, float topOffset, NormalEnemy.Kind kind, NormalEnemy.Path path,
                     float combatX, float combatY, float entrySpeed, float holdDuration, float advanceSpeed,
                     float horizontalAmplitude, float horizontalFrequency, NormalEnemy.AssaultMotion assaultMotion) {
            if (time < 0 || topOffset < 0 || x < 100 || x > NormalLevelController.WIDTH - 100)
                throw new IllegalArgumentException("Invalid top-entry spawn");
            if (path == NormalEnemy.Path.ASSAULT &&
                (!Float.isFinite(combatX) || !Float.isFinite(combatY) || combatX < 100 || combatX > NormalLevelController.WIDTH - 100 ||
                 combatY <= 160 || combatY >= NormalLevelController.HEIGHT - 80 || entrySpeed <= 0 || holdDuration <= 0 ||
                 advanceSpeed <= 0 || horizontalAmplitude < 0 || horizontalFrequency <= 0 || assaultMotion == null))
                throw new IllegalArgumentException("ASSAULT needs a valid combat profile");
            this.time = time; this.x = x; this.topOffset = topOffset; this.combatX = combatX; this.combatY = combatY;
            this.kind = kind; this.path = path; this.assaultEntrySpeed = entrySpeed; this.assaultHoldDuration = holdDuration;
            this.assaultAdvanceSpeed = advanceSpeed; this.horizontalAmplitude = horizontalAmplitude;
            this.horizontalFrequency = horizontalFrequency; this.assaultMotion = assaultMotion;
        }
    }
}
