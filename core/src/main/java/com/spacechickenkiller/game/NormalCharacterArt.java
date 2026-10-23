package com.spacechickenkiller.game;

/** Asset contract shared by Normal Level rendering and Character Select previews. */
final class NormalCharacterArt {
    static final float IDLE_FRAME_DURATION = .085f;
    static final float BANK_FRAME_DURATION = .085f;
    static final float HIT_FRAME_DURATION = .070f;
    static final float DESTROY_FRAME_DURATION = .080f;
    static final float DEFAULT_SHOOT_FRAME_DURATION = .065f;
    static final float CRIMSON_MUZZLE_FLASH_DURATION = .10f;
    /** Cosmetic Character Select cadence; gameplay cadence remains controller-owned. */
    static final float CRIMSON_PREVIEW_FIRE_INTERVAL = 2f;
    /** Shared source component used by Normal Level and the CRIMSON menu preview. */
    static final String CRIMSON_ROCKET_PATH = "art/player/crimson/crimson-rocket.png";
    static final String CRIMSON_MUZZLE_FLASH_PATH = "art/player/crimson/crimson-master-piskel-muzzle-flash.png";
    /**
     * Derived runtime strips retain the approved bank hull pixels while replacing only their
     * lower thruster band with the author-provided two-frame flame animation. Originals stay
     * untouched for artist rollback.
     */
    static final String CRIMSON_THRUSTER_FLAME_PATH = "art/player/crimson/crimson-thruster-flame.png";
    static final String CRIMSON_BANK_LEFT_RUNTIME_PATH = "art/player/crimson/crimson-bank_left-runtime.png";
    static final String CRIMSON_BANK_RIGHT_RUNTIME_PATH = "art/player/crimson/crimson-bank_right-runtime.png";
    static final int CRIMSON_ROCKET_SOURCE_X = 468, CRIMSON_ROCKET_SOURCE_Y = 162;
    static final int CRIMSON_ROCKET_SOURCE_WIDTH = 316, CRIMSON_ROCKET_SOURCE_HEIGHT = 790;

    final String idlePath, leftPath, rightPath, hitPath, destroyPath, shootPath;
    final float shootFrameDuration;
    final int idleFrameCount;

    private NormalCharacterArt(String idlePath, String leftPath, String rightPath,
                               String hitPath, String destroyPath, String shootPath,
                               float shootFrameDuration, int idleFrameCount) {
        this.idlePath = idlePath;
        this.leftPath = leftPath;
        this.rightPath = rightPath;
        this.hitPath = hitPath;
        this.destroyPath = destroyPath;
        this.shootPath = shootPath;
        this.shootFrameDuration = shootFrameDuration;
        this.idleFrameCount = idleFrameCount;
    }

    static NormalCharacterArt forCharacter(NormalCharacter character) {
        switch (character) {
            case CRIMSON:
                return new NormalCharacterArt(
                    "art/player/crimson/crimson-master-piskel-idle (2).png",
                    CRIMSON_BANK_LEFT_RUNTIME_PATH,
                    CRIMSON_BANK_RIGHT_RUNTIME_PATH,
                    "art/player/crimson/crimson-hit.png",
                    "art/player/crimson/crimson-destroy.png",
                    null, 0f, 2);
            case DEFAULT:
            default:
                return new NormalCharacterArt(
                    "art/player/pixel/player-idle.png",
                    "art/player/pixel/player-bank_left.png",
                    "art/player/pixel/player-bank_right.png",
                    "art/player/pixel/player-hit.png",
                    "art/player/pixel/player-destroy.png",
                    "art/player/pixel/player-shoot.png",
                    DEFAULT_SHOOT_FRAME_DURATION, 4);
        }
    }
}
