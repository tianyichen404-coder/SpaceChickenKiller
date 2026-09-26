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
        public final float time, x, topOffset;
        public final NormalEnemy.Kind kind;
        public final NormalEnemy.Path path;

        public Spawn(float time, float x, float topOffset, NormalEnemy.Kind kind, NormalEnemy.Path path) {
            if (time < 0 || topOffset < 0 || x < 100 || x > NormalLevelController.WIDTH - 100)
                throw new IllegalArgumentException("Invalid top-entry spawn");
            this.time = time; this.x = x; this.topOffset = topOffset;
            this.kind = kind; this.path = path;
        }
    }
}
