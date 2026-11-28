package com.spacechickenkiller.game;

/** Shared homing-target contract for enemies and temporary Boss minions in gameplay modes. */
interface NormalRocketTarget {
    float rocketTargetX();
    float rocketTargetY();
    float rocketTargetRadius();
    boolean rocketTargetAlive();
}
