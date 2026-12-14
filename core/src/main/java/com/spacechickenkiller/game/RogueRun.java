package com.spacechickenkiller.game;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Deterministic, rendering-independent rules for one expedition. Nothing is persisted. */
public final class RogueRun implements PickupEffectTarget {
    public static final float ARENA_W = 3000, ARENA_H = 2200, BOSS_TIME = 300;
    static final float PICKUP_LIFETIME = 15f;
    static final float PICKUP_BLINK_START = 12f;
    static final float PICKUP_BLINK_INTERVAL = .12f;
    static final float CRIMSON_SPAWN_RATE_MULTIPLIER = 2f;
    static final float CRIMSON_NON_BOSS_ATTACK_RATE_MULTIPLIER = 2f;
    static boolean hasExpiringPickupEffect(PickupType type) {
        return type != PickupType.XP && type != PickupType.RUN_COIN;
    }
    /** Bounded presentation-only smoke for CRIMSON's guided primary rockets. */
    public static final int MAX_CRIMSON_ROCKET_SMOKE = NormalLevelController.MAX_CRIMSON_ROCKET_SMOKE;
    static final float BOSS_EGG_HATCH_INTERVAL = NormalLevelController.BOSS_EGG_HATCH_INTERVAL;
    static final int BOSS_EGGS_PER_HATCH = NormalLevelController.BOSS_EGGS_PER_HATCH;
    static final float BOSS_EGG_SPREAD_DEGREES = NormalLevelController.BOSS_EGG_SPREAD_DEGREES;
    static final float BOSS_EGG_SPEED = NormalLevelController.BOSS_EGG_SPEED;
    static final int MAX_BOSS_HATCHLINGS = NormalLevelController.MAX_BOSS_HATCHLINGS;
    private static final float BOSS_HEART_DROP_CHANCE = .07f;
    public enum State { PLAYING, UPGRADE, PAUSED, WON, LOST }
    public enum Kind { CHASER, SHOOTER, TANK, BOSS }
    enum ProjectileType { DEFAULT_BOLT, CRIMSON_ROCKET, CRIMSON_ABILITY_ROCKET, ROGUE_HOMING_MISSILE, ABILITY_SHOT, HOSTILE }
    enum BossAttack { NONE, RADIAL, AIMED_BURST, WING_SALVO, SPIRAL }
    public enum Rarity {
        COMMON("COMMON", .263f, .820f, .478f), RARE("RARE", 1f, .624f, .263f), LEGENDARY("LEGENDARY", 1f, .271f, .271f);
        public final String label; public final float r, g, b;
        Rarity(String label, float r, float g, float b) { this.label = label; this.r = r; this.g = g; this.b = b; }
    }
    public enum Upgrade {
        DAMAGE("Hotshot", "+25% projectile damage", 6, Rarity.COMMON),
        RAPID("Rapid Fire", "Fire 15% faster", 5, Rarity.COMMON),
        SPREAD("Split Volley", "+2 projectiles per volley", 2, Rarity.COMMON),
        PIERCE("Armor Piercer", "Hit one additional enemy", 3, Rarity.COMMON),
        SPEED("Ion Engines", "+12% movement speed", 4, Rarity.COMMON),
        HULL("Reinforced Hull", "+1 maximum heart and restore 1", 3, Rarity.COMMON),
        MAGNET("Tractor Beam", "+70 pickup range", 4, Rarity.COMMON),
        ABILITY("Barrage Reactor", "Reduce Barrage cooldown by 15%", 4, Rarity.COMMON),
        REPAIR("Field Repair", "Restore 2 hearts", Integer.MAX_VALUE, Rarity.COMMON),
        HYPER_VELOCITY("Hyper Velocity", "+20% projectile speed", 4, Rarity.COMMON),
        EXTENDED_BARREL("Extended Barrel", "+25% projectile lifetime", 3, Rarity.COMMON),
        LUCKY_SALVAGE("Lucky Salvage", "+2% Heart drop chance", 4, Rarity.COMMON),
        SCHOLAR_CORE("Scholar Core", "+15% XP gained", 4, Rarity.COMMON),
        HEAVY_ROUNDS("Heavy Rounds", "+30% damage, but fire 8% slower", 3, Rarity.COMMON),
        BOSS_HUNTER("Boss Hunter", "+20% damage against Boss enemies", 4, Rarity.COMMON),
        ANTI_ARMOR("Anti-Armor", "+25% damage against Tank enemies", 4, Rarity.COMMON),
        HEART_MAGNET("Heart Magnet", "+100 attraction range for Heart pickups", 3, Rarity.COMMON),
        BARRAGE_VELOCITY("Barrage Velocity", "+20% Barrage projectile speed", 3, Rarity.COMMON),
        BARRAGE_PIERCE("Barrage Pierce", "+1 Barrage penetration", 3, Rarity.COMMON),
        LAST_STAND("Last Stand", "+20% damage while at 1 HP", 3, Rarity.COMMON),
        CRITICAL_CORE("Critical Core", "+7.5% critical chance. Critical hits deal 2x damage.", 4, Rarity.RARE),
        EXPLOSIVE_ROUNDS("Explosive Rounds", "Shots create a damaging explosion on impact.", 3, Rarity.RARE),
        RICOCHET("Ricochet", "Shots bounce to another nearby enemy.", 3, Rarity.RARE),
        PLASMA_BURN("Plasma Burn", "Shots ignite enemies for damage over time.", 3, Rarity.RARE),
        CRYO_ROUNDS("Cryo Rounds", "Shots slow enemies.", 3, Rarity.RARE),
        DEATH_BURST("Death Burst", "Destroyed enemies explode and damage nearby enemies.", 3, Rarity.RARE),
        KILL_MOMENTUM("Kill Momentum", "Kills temporarily increase firing speed.", 3, Rarity.RARE),
        REACTIVE_ARMOR("Reactive Armor", "Periodically blocks one incoming hit.", 3, Rarity.RARE),
        KILL_RECHARGE("Kill Recharge", "Kills recharge your Barrage.", 3, Rarity.RARE),
        REAR_CANNON("Rear Cannon", "Fire additional shots behind your ship.", 2, Rarity.RARE),
        TWIN_BARRAGE("Twin Barrage", "Fire a second Barrage shortly after the first.", 1, Rarity.LEGENDARY),
        GLASS_CANNON("Glass Cannon", "+60% damage, but lose 2 maximum hearts.", 1, Rarity.LEGENDARY),
        SECOND_CHANCE("Second Chance", "Survive lethal damage once per expedition.", 1, Rarity.LEGENDARY),
        HOMING_MISSILE("Homing Missile System", "Periodically launch a missile at a visible enemy.", 1, Rarity.LEGENDARY),
        WINGMAN_DRONE("Wingman Drone", "Deploy a drone that automatically attacks nearby enemies.", 1, Rarity.LEGENDARY);
        public final String title, description; public final int limit; public final Rarity rarity;
        Upgrade(String title, String description, int limit, Rarity rarity) { this.title = title; this.description = description; this.limit = limit; this.rarity = rarity; }
        String titleFor(NormalCharacter character) {
            if (!character.usesMissileStorm()) return title;
            switch (this) {
                case ABILITY: return "Ability Reactor";
                case BARRAGE_VELOCITY: return "Missile Velocity";
                case BARRAGE_PIERCE: return "Missile Piercer";
                case TWIN_BARRAGE: return "Storm Cadence";
                default: return title;
            }
        }
        String descriptionFor(NormalCharacter character) {
            if (!character.usesMissileStorm()) return description;
            switch (this) {
                case ABILITY: return "Reduce Ability cooldown by 15%";
                case BARRAGE_VELOCITY: return "+20% Missile Storm rocket speed";
                case BARRAGE_PIERCE: return "+1 Missile Storm penetration";
                case KILL_RECHARGE: return "Kills recharge your Ability.";
                case TWIN_BARRAGE: return "Missile Storm launches 20% faster.";
                default: return description;
            }
        }
    }
    static final class Enemy implements NormalRocketTarget {
        final TankShield tankShield;
        final int id; final Kind kind; float x, y, hp, maxHp, radius, speed, fire = 2, warning = 1.2f;
        float burnTime, burnDps, slowTime, slowAmount, bossAttackTimer, bossSecondaryAttackTimer, bossTransitionTimer, bossGateFloor;
        int bossPhase=1, bossAttackIndex, bossAttackStep, bossSecondaryAttackStep;
        BossAttack bossAttack=BossAttack.NONE, bossSecondaryAttack=BossAttack.NONE;
        boolean suppressDeathBurst, bossGateActive;
        Enemy(int id, Kind kind, float x, float y, float hp, float radius, float speed) { this.id=id; this.kind=kind; this.x=x; this.y=y; this.hp=this.maxHp=hp; this.tankShield=kind==Kind.TANK?new TankShield(hp):null; this.radius=radius; this.speed=speed; }
        @Override public float rocketTargetX(){return x;}
        @Override public float rocketTargetY(){return y;}
        @Override public float rocketTargetRadius(){return radius;}
        @Override public boolean rocketTargetAlive(){return hp>0f&&warning<=0f;}
    }
    static final class Shot {
        float x,y,vx,vy,life=1.8f,damage,headingRadians,speed,flightAge,smokeTimer; final float launchX,launchY; int hitsLeft, bounces; boolean hostile, abilityShot, homing;
        ProjectileType type;
        NormalRocketTarget target;
        final Set<Integer> hitIds = new HashSet<>();
        Shot(float x,float y,float angle,float speed,float damage,int hits,boolean hostile) { this.x=this.launchX=x;this.y=this.launchY=y;this.headingRadians=angle;this.speed=speed;vx=(float)Math.cos(angle)*speed;vy=(float)Math.sin(angle)*speed;this.damage=damage;hitsLeft=hits;this.hostile=hostile;type=hostile?ProjectileType.HOSTILE:ProjectileType.DEFAULT_BOLT;if(hostile)life=7; }
    }
    static final class Pickup extends CombatPickup { Pickup(float x,float y,PickupType type,int value){super(x,y,type,value);} }
    /** Collection summary shared with deterministic Training without advancing the expedition simulation. */
    static final class PickupCollection {
        int xp, runCoins, hearts;
    }
    static final class Effect { final float x,y; final int damage; final boolean hurt; float life=.45f; Effect(float x,float y,int damage,boolean hurt){this.x=x;this.y=y;this.damage=damage;this.hurt=hurt;} }
    static final class RocketSmoke { final float x,y; float age; static final float LIFETIME=.36f; RocketSmoke(float x,float y){this.x=x;this.y=y;} }
    static final class BossExplosion { static final float LIFETIME=.55f; final float x,y; float age; BossExplosion(float x,float y){this.x=x;this.y=y;} }
    static final class TemporaryHeartRestore { float remaining; TemporaryHeartRestore(float remaining){this.remaining=remaining;} }
    final List<TankDeath> tankDeaths = new ArrayList<>();
    final List<Enemy> enemies=new ArrayList<>(); final List<Shot> shots=new ArrayList<>(); final List<Pickup> pickups=new ArrayList<>(); final List<Effect> effects=new ArrayList<>(); final List<RocketSmoke> rocketSmoke=new ArrayList<>(); final List<Upgrade> choices=new ArrayList<>();
    int novaBurstEvents;
    int hatchlingExplosionEvents;
    final List<BossEggProjectile> bossEggs=new ArrayList<>(); final List<BossHatchling> bossHatchlings=new ArrayList<>(); final List<BossExplosion> bossExplosions=new ArrayList<>(); final List<TemporaryHeartRestore> temporaryHeartRestores=new ArrayList<>();
    final PickupBuffState pickupBuffs=new PickupBuffState();
    private final Random random; private final Set<Upgrade> allowedUpgrades; private final int[] ranks=new int[Upgrade.values().length]; private final PickupCollection pickupCollectionScratch=new PickupCollection(); private int nextId;
    final NormalCharacter character;
    State state=State.PLAYING; float x=ARENA_W/2,y=ARENA_H/2,angle=(float)Math.PI/2;
    float elapsed,invulnerable,fireCooldown,abilityCooldown,spawnCooldown=1.5f,killMomentumTime,reactiveArmorCooldown,twinBarrageTimer=-2f,homingMissileCooldown,droneCooldown,weaponVisualTimer,crimsonMuzzleFlashTimer,lateralMovement,missileStormLaunchTimer,bossEggAbilityTimer=BOSS_EGG_HATCH_INTERVAL;
    int hp=5,maxHp=5,kills,level=1,xp,runCoins,rerollsUsed,missileStormRocketsRemaining,missileStormRocketsLaunched,missileLaunchEvents,pixelShootEvents,xpPickupEvents,scoutDeathEvents,gunnerDeathEvents,tankDeathEvents; boolean bossSpawned, bossWarningPending, secondChanceConsumed; private boolean abilityHeld;
    private final Set<Integer> missileStormTargetHistory = new HashSet<>();
    final NormalBossTargetLockAttack bossTargetLockAttack=new NormalBossTargetLockAttack();
    private boolean resumeSignatureAfterTargetLock;
    public RogueRun(long seed){this(seed,NormalCharacter.DEFAULT);}
    public RogueRun(long seed,NormalCharacter character){this(seed,character,EnumSet.allOf(Upgrade.class));}
    /** Training can constrain only the choice pool while retaining the real progression/rank implementation. */
    RogueRun(long seed,NormalCharacter character,Set<Upgrade> allowedUpgrades){random=new Random(seed);this.character=character==null?NormalCharacter.DEFAULT:character;this.allowedUpgrades=allowedUpgrades==null?EnumSet.allOf(Upgrade.class):EnumSet.copyOf(allowedUpgrades);}
    public int rank(Upgrade u){return ranks[u.ordinal()];} public int xpNeeded(){return 10+(level-1)*6;} public int sector(){return Math.min(5,1+(int)(elapsed/60));}
    int bossPhase(Enemy enemy){return enemy.kind==Kind.BOSS?enemy.bossPhase:0;}
    float bossPatternInterval(Enemy enemy){return enemy.bossPhase>=3?1.05f:2.1f;}
    boolean isBossPhaseShifting(Enemy enemy){return enemy.kind==Kind.BOSS&&enemy.bossGateActive;}
    public float damage(){ return baseWeaponDamage()*(1+.25f*rank(Upgrade.DAMAGE))*(1+.30f*rank(Upgrade.HEAVY_ROUNDS))*(rank(Upgrade.GLASS_CANNON)>0?1.6f:1f)*(hp==1?1+.20f*rank(Upgrade.LAST_STAND):1f); }
    float normalWeaponDamage(){return pickupBuffs.normalWeaponDamage(damage());}
    float baseWeaponDamage(){return character==NormalCharacter.CRIMSON?NormalLevelController.CRIMSON_ROCKET_DAMAGE:NormalLevelController.DEFAULT_SINGLE_PROJECTILE_BASE_DAMAGE;}
    public float fireInterval(){ float base=character==NormalCharacter.CRIMSON?NormalLevelController.CRIMSON_ROCKET_FIRE_INTERVAL:NormalLevelController.DEFAULT_NORMAL_FIRE_INTERVAL; base*=(float)Math.pow(.85,rank(Upgrade.RAPID))*(float)Math.pow(1.08,rank(Upgrade.HEAVY_ROUNDS)); base=base/(killMomentumTime>0?1+.12f*rank(Upgrade.KILL_MOMENTUM):1f); return pickupBuffs.normalFireInterval(base); }
    boolean isCrimsonMuzzleFlashActive(){return crimsonMuzzleFlashTimer>0;}
    boolean isDefaultWeaponVisualActive(){return weaponVisualTimer>0;}
    public float abilityInterval(){return 18f*(float)Math.pow(.85,rank(Upgrade.ABILITY));}
    public String abilityName(){return character.abilityName();}
    float ordinarySpawnRateMultiplier(){return character==NormalCharacter.CRIMSON?CRIMSON_SPAWN_RATE_MULTIPLIER:1f;}
    float enemyAttackRateMultiplier(Kind kind){return character==NormalCharacter.CRIMSON&&kind!=Kind.BOSS?CRIMSON_NON_BOSS_ATTACK_RATE_MULTIPLIER:1f;}
    public void togglePause(){if(state==State.PLAYING)state=State.PAUSED;else if(state==State.PAUSED)state=State.PLAYING;} public void pause(){if(state==State.PLAYING)state=State.PAUSED;}
    public void update(float dt,float mx,float my,boolean shoot,boolean ability){update(dt,mx,my,shoot,ability,0,0,Float.MAX_VALUE,Float.MAX_VALUE,1);}
    public void update(float dt,float mx,float my,boolean shoot,boolean ability,float cx,float cy,float vw,float vh,float zoom){
        if(state!=State.PLAYING||dt<=0||!Float.isFinite(dt))return; dt=Math.min(dt,1f/30); elapsed+=dt; tankDeaths.removeIf(death -> elapsed - death.started >= .8f); invulnerable=Math.max(0,invulnerable-dt); updateTemporaryHeartRestores(dt); fireCooldown-=dt; abilityCooldown=Math.max(0,abilityCooldown-dt); pickupBuffs.update(dt); killMomentumTime=Math.max(0,killMomentumTime-dt); reactiveArmorCooldown=Math.max(0,reactiveArmorCooldown-dt); twinBarrageTimer-=dt; homingMissileCooldown-=dt; droneCooldown-=dt; weaponVisualTimer=Math.max(0,weaponVisualTimer-dt);crimsonMuzzleFlashTimer=Math.max(0,crimsonMuzzleFlashTimer-dt);
        float len=(float)Math.sqrt(mx*mx+my*my),speed=330*(1+.12f*rank(Upgrade.SPEED)); if(len>0){float unitX=mx/len,unitY=my/len;x+=unitX*speed*dt;y+=unitY*speed*dt;lateralMovement=unitX*(float)Math.sin(angle)-unitY*(float)Math.cos(angle);}else lateralMovement=0;x=clamp(x,28,ARENA_W-28);y=clamp(y,28,ARENA_H-28);
        if(shoot&&fireCooldown<=0&&fireNormalVolley()){fireCooldown=fireInterval();}
        if(ability&&!abilityHeld&&abilityCooldown<=0)activateCharacterAbility();
        abilityHeld=ability;
        if(twinBarrageTimer<=0&&twinBarrageTimer>-1){twinBarrageTimer=-2;castBarrage(true);}
        updateMissileStorm(dt);
        if(rank(Upgrade.HOMING_MISSILE)>0&&homingMissileCooldown<=0&&nearestVisibleEnemy(cx,cy,vw,vh,zoom)!=null){Shot s=addShot(angle,false,x,y,700,damage()*1.4f,2);s.type=ProjectileType.ROGUE_HOMING_MISSILE;s.homing=true;s.life=4;homingMissileCooldown=4;}
        if(rank(Upgrade.WINGMAN_DRONE)>0&&droneCooldown<=0&&nearestVisibleEnemy(cx,cy,vw,vh,zoom)!=null){float da=elapsed*1.7f;Shot s=addShot(da,false,x+(float)Math.cos(da)*58,y+(float)Math.sin(da)*58,900,damage()*.5f,1);s.homing=true;s.life=2.5f;droneCooldown=.65f;}
        if(!bossSpawned&&elapsed>=BOSS_TIME){bossSpawned=true;bossWarningPending=true;spawn(Kind.BOSS);} spawnCooldown-=dt*ordinarySpawnRateMultiplier();if(spawnCooldown<=0&&enemies.size()<65){int n=bossSpawned?1:1+sector()/2;for(int i=0;i<n;i++){int roll=random.nextInt(100);spawn(elapsed>100&&roll<18?Kind.TANK:elapsed>35&&roll<45?Kind.SHOOTER:Kind.CHASER);}spawnCooldown=bossSpawned?3:Math.max(.75f,1.8f-elapsed/300);}
        updateEnemies(dt,cx,cy,vw,vh,zoom); updateBossEggs(dt); updateBossHatchlings(dt); updateBossExplosions(dt); updateShots(dt); updateRocketSmoke(dt); removeBossHatchlings(); removeDeadEnemies(); if(state==State.WON)return; updatePickups(dt); updateEffects(dt); if(hp<=0)state=State.LOST; else checkLevelUp();
    }
    private boolean fireNormalVolley(){
        if(character==NormalCharacter.CRIMSON)return fireCrimsonRocketVolley();
        fireDefaultPair(angle);
        for(int rank=1;rank<=rank(Upgrade.SPREAD);rank++){float spread=.13f*rank;fireDefaultBolt(angle-spread,NormalLevelController.PLAYER_LEFT_WING_MUZZLE_X_OFFSET,NormalLevelController.PLAYER_WING_MUZZLE_Y_OFFSET,1f);fireDefaultBolt(angle+spread,NormalLevelController.PLAYER_RIGHT_WING_MUZZLE_X_OFFSET,NormalLevelController.PLAYER_WING_MUZZLE_Y_OFFSET,1f);}
        if(rank(Upgrade.REAR_CANNON)>0){int volleys=rank(Upgrade.REAR_CANNON)==2?2:1;for(int i=0;i<volleys;i++)fireDefaultPair(angle+(float)Math.PI+(i==0?0f:(i==1?.16f:-.16f)));}
        weaponVisualTimer=NormalLevelController.DEFAULT_NORMAL_FIRE_INTERVAL;
        pixelShootEvents++;
        return true;
    }
    private void fireDefaultPair(float heading){fireDefaultBolt(heading,NormalLevelController.PLAYER_LEFT_WING_MUZZLE_X_OFFSET,NormalLevelController.PLAYER_WING_MUZZLE_Y_OFFSET,1f);fireDefaultBolt(heading,NormalLevelController.PLAYER_RIGHT_WING_MUZZLE_X_OFFSET,NormalLevelController.PLAYER_WING_MUZZLE_Y_OFFSET,1f);}
    private void fireDefaultBolt(float heading,float localX,float localY,float damageScale){float[] muzzle=PlayerWeaponHardpoints.rotated(x,y,heading,localX,localY);Shot shot=addShot(heading,false,muzzle[0],muzzle[1],projectileSpeed(false),normalWeaponDamage()*damageScale,1+rank(Upgrade.PIERCE));configurePlayerShot(shot,false);}
    private boolean fireCrimsonRocketVolley(){
        NormalRocketTarget target=nearestRocketTarget(x,y,new HashSet<Integer>());if(target==null)return false;
        fireCrimsonRocket(angle,NormalLevelController.CRIMSON_LEFT_LAUNCHER_X_OFFSET,NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET,target);
        fireCrimsonRocket(angle,NormalLevelController.CRIMSON_RIGHT_LAUNCHER_X_OFFSET,NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET,target);
        for(int rank=1;rank<=rank(Upgrade.SPREAD);rank++){float spread=.13f*rank;fireCrimsonRocket(angle-spread,NormalLevelController.CRIMSON_LEFT_LAUNCHER_X_OFFSET,NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET,target);fireCrimsonRocket(angle+spread,NormalLevelController.CRIMSON_RIGHT_LAUNCHER_X_OFFSET,NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET,target);}
        if(rank(Upgrade.REAR_CANNON)>0){float rear=angle+(float)Math.PI;fireCrimsonRocket(rear,NormalLevelController.CRIMSON_LEFT_LAUNCHER_X_OFFSET,NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET,target);fireCrimsonRocket(rear,NormalLevelController.CRIMSON_RIGHT_LAUNCHER_X_OFFSET,NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET,target);}
        crimsonMuzzleFlashTimer=NormalCharacterArt.CRIMSON_MUZZLE_FLASH_DURATION;missileLaunchEvents++;return true;
    }
    private void fireCrimsonRocket(float heading,float localX,float localY,NormalRocketTarget target){fireCrimsonRocket(heading,localX,localY,target,ProjectileType.CRIMSON_ROCKET,1f,false);}
    private void fireCrimsonRocket(float heading,float localX,float localY,NormalRocketTarget target,ProjectileType type,float damageMultiplier,boolean abilityRocket){float[] muzzle=PlayerWeaponHardpoints.rotated(x,y,heading,localX,localY);float speed=NormalLevelController.CRIMSON_ROCKET_INITIAL_SPEED*crimsonRocketSpeedMultiplier(abilityRocket);float baseDamage=abilityRocket?damage():normalWeaponDamage();Shot rocket=addShot(heading,false,muzzle[0],muzzle[1],speed,baseDamage*damageMultiplier,1+rank(Upgrade.PIERCE)+(abilityRocket?rank(Upgrade.BARRAGE_PIERCE):0));rocket.type=type;rocket.target=target;rocket.life=NormalLevelController.CRIMSON_ROCKET_LIFETIME*(1+.25f*rank(Upgrade.EXTENDED_BARREL));rocket.smokeTimer=0;configurePlayerShot(rocket,abilityRocket);}
    private void activateCharacterAbility(){if(character.usesMissileStorm()){if(nearestRocketTarget(x,y,new HashSet<Integer>())==null)return;abilityCooldown=abilityInterval();missileStormRocketsRemaining=NormalLevelController.CRIMSON_MISSILE_STORM_ROCKET_COUNT;missileStormRocketsLaunched=0;missileStormLaunchTimer=0;missileStormTargetHistory.clear();return;}castBarrage(false);}
    private void updateMissileStorm(float dt){if(!character.usesMissileStorm()||missileStormRocketsRemaining==0)return;missileStormLaunchTimer-=dt;if(missileStormLaunchTimer>0)return;NormalRocketTarget target=stormTarget();if(target==null){missileStormLaunchTimer=missileStormLaunchInterval();return;}boolean left=missileStormRocketsLaunched%2==0;fireCrimsonRocket(angle,left?NormalLevelController.CRIMSON_LEFT_LAUNCHER_X_OFFSET:NormalLevelController.CRIMSON_RIGHT_LAUNCHER_X_OFFSET,NormalLevelController.CRIMSON_LAUNCHER_Y_OFFSET,target,ProjectileType.CRIMSON_ABILITY_ROCKET,NormalLevelController.CRIMSON_MISSILE_STORM_DAMAGE_MULTIPLIER,true);missileStormTargetHistory.add(targetId(target));missileStormRocketsLaunched++;missileLaunchEvents++;missileStormRocketsRemaining--;crimsonMuzzleFlashTimer=NormalCharacterArt.CRIMSON_MUZZLE_FLASH_DURATION;missileStormLaunchTimer+=missileStormLaunchInterval();}
    private NormalRocketTarget stormTarget(){NormalRocketTarget target=nearestRocketTarget(x,y,missileStormTargetHistory);if(target!=null)return target;missileStormTargetHistory.clear();return nearestRocketTarget(x,y,missileStormTargetHistory);}
    private float missileStormLaunchInterval(){return NormalLevelController.CRIMSON_MISSILE_STORM_LAUNCH_INTERVAL*(rank(Upgrade.TWIN_BARRAGE)>0?.8f:1f);}
    private float crimsonRocketSpeedMultiplier(boolean abilityRocket){return (1+.20f*rank(Upgrade.HYPER_VELOCITY))*(abilityRocket?1+.20f*rank(Upgrade.BARRAGE_VELOCITY):1f);}
    private void castBarrage(boolean twin){int count=36;for(int i=0;i<count;i++){Shot shot=addShot(i*(float)Math.PI/18,false,x,y,projectileSpeed(true),damage()*2,3+rank(Upgrade.PIERCE)+rank(Upgrade.BARRAGE_PIERCE));shot.type=ProjectileType.ABILITY_SHOT;configurePlayerShot(shot,true);}if(!twin){novaBurstEvents++;abilityCooldown=abilityInterval();if(rank(Upgrade.TWIN_BARRAGE)>0)twinBarrageTimer=.35f;}}
    private float projectileSpeed(boolean abilityShot){return (abilityShot?760*(1+.20f*rank(Upgrade.BARRAGE_VELOCITY)):940*(1+.20f*rank(Upgrade.HYPER_VELOCITY)));}
    float playerProjectileSpeed(){return projectileSpeed(false);}
    float playerProjectileLifetime(){return 1.8f*(1+.25f*rank(Upgrade.EXTENDED_BARREL));}
    private void configurePlayerShot(Shot s,boolean abilityShot){s.life*=1+.25f*rank(Upgrade.EXTENDED_BARREL);s.abilityShot=abilityShot;if(!abilityShot)s.bounces=rank(Upgrade.RICOCHET);}
    private void updateEnemies(float dt,float cx,float cy,float vw,float vh,float zoom){for(Enemy e:enemies){if(e.tankShield!=null&&e.hp>0)e.tankShield.update(dt);if(e.burnTime>0){e.burnTime-=dt;damageEnemy(e,e.burnDps*dt);}e.slowTime=Math.max(0,e.slowTime-dt);e.warning-=dt;if(e.warning>0||e.hp<=0)continue;float dx=x-e.x,dy=y-e.y,d=(float)Math.sqrt(dx*dx+dy*dy);float approach=(e.kind==Kind.SHOOTER||e.kind==Kind.BOSS)?(d>460?1:d<320?-1:0):1;float factor=e.slowTime>0?1-e.slowAmount:1;if(e.kind==Kind.BOSS&&(e.bossAttack!=BossAttack.NONE||e.bossSecondaryAttack!=BossAttack.NONE))factor*=.65f;if(d>0){e.x+=dx/d*e.speed*factor*approach*dt;e.y+=dy/d*e.speed*factor*approach*dt;}e.x=clamp(e.x,e.radius,ARENA_W-e.radius);e.y=clamp(e.y,e.radius,ARENA_H-e.radius);if(d<e.radius+20)hurt();if(e.kind==Kind.BOSS){updateBoss(e,dt,(float)Math.atan2(dy,dx));continue;}e.fire-=dt*enemyAttackRateMultiplier(e.kind);boolean visible=isInsideCameraView(e.x,e.y,e.radius,cx,cy,vw,vh,zoom);if(visible&&e.fire<=0){addShot((float)Math.atan2(dy,dx),true,e.x,e.y,280,1,1);e.fire=2.5f;}}}
    private void updateBoss(Enemy boss,float dt,float aim){
        if(boss.bossTransitionTimer>0){boss.bossTransitionTimer-=dt;if(boss.bossTransitionTimer<=0)startBossTargetLockAttack(boss);return;}
        if(bossTargetLockAttack.active){updateBossTargetLockAttack(boss,dt);return;}
        if(resumeSignatureAfterTargetLock){resumeSignatureAfterTargetLock=false;startBossAttack(boss,signatureAttack(boss.bossPhase));return;}
        updateBossEggAbility(boss,dt);
        boolean active=boss.bossAttack!=BossAttack.NONE||boss.bossSecondaryAttack!=BossAttack.NONE;
        if(active){if(boss.bossAttack!=BossAttack.NONE){boss.bossAttackTimer-=dt;if(boss.bossAttackTimer<=0)advanceBossAttack(boss,false,aim);}if(boss.bossSecondaryAttack!=BossAttack.NONE){boss.bossSecondaryAttackTimer-=dt;if(boss.bossSecondaryAttackTimer<=0)advanceBossAttack(boss,true,aim);}return;}
        boss.bossAttackTimer-=dt;if(boss.bossAttackTimer<=0){if(boss.bossPhase==4)startBossCombo(boss);else startBossAttack(boss,nextBossAttack(boss));}
    }
    private void startBossTargetLockAttack(Enemy boss){bossTargetLockAttack.start(boss.x,boss.y,x,y);resumeSignatureAfterTargetLock=false;}
    private void updateBossTargetLockAttack(Enemy boss,float dt){
        boss.x=bossTargetLockAttack.originX;boss.y=bossTargetLockAttack.originY;
        if(bossTargetLockAttack.tracking){bossTargetLockAttack.targetX=x;bossTargetLockAttack.targetY=y;bossTargetLockAttack.timer-=dt;if(bossTargetLockAttack.timer<=0){bossTargetLockAttack.tracking=false;bossTargetLockAttack.timer=0;bossTargetLockAttack.lockedElapsed=0;}return;}
        bossTargetLockAttack.lockedElapsed+=dt;bossTargetLockAttack.timer-=dt;
        while(bossTargetLockAttack.timer<=0&&bossTargetLockAttack.shotsRemaining>0){float shotAngle=(float)Math.atan2(bossTargetLockAttack.targetY-boss.y,bossTargetLockAttack.targetX-boss.x);addShot(shotAngle,true,boss.x,boss.y,NormalBossTargetLockAttack.PROJECTILE_SPEED,1,1);bossTargetLockAttack.shotsRemaining--;bossTargetLockAttack.shotsFired++;bossTargetLockAttack.timer+=NormalBossTargetLockAttack.SHOT_INTERVAL;}
        if(bossTargetLockAttack.shotsRemaining==0){bossTargetLockAttack.finish();resumeSignatureAfterTargetLock=true;}
    }
    private void updateBossEggAbility(Enemy boss,float dt){bossEggAbilityTimer-=dt;if(bossEggAbilityTimer>0)return;fireBossHatchEggs(boss);bossEggAbilityTimer+=BOSS_EGG_HATCH_INTERVAL;}
    private void fireBossHatchEggs(Enemy boss){float aim=(float)Math.atan2(y-boss.y,x-boss.x),spread=(float)Math.toRadians(BOSS_EGG_SPREAD_DEGREES);for(int i=0;i<BOSS_EGGS_PER_HATCH;i++){float shotAngle=aim+(i-1)*spread;bossEggs.add(new BossEggProjectile(boss.x,boss.y,(float)Math.cos(shotAngle)*BOSS_EGG_SPEED,(float)Math.sin(shotAngle)*BOSS_EGG_SPEED));}}
    private BossAttack nextBossAttack(Enemy boss){BossAttack[] cycle=boss.bossPhase==1?new BossAttack[]{BossAttack.RADIAL,BossAttack.AIMED_BURST}:boss.bossPhase==2?new BossAttack[]{BossAttack.RADIAL,BossAttack.WING_SALVO}:new BossAttack[]{BossAttack.RADIAL,BossAttack.WING_SALVO,BossAttack.SPIRAL};return cycle[boss.bossAttackIndex++%cycle.length];}
    private BossAttack signatureAttack(int phase){return phase==2?BossAttack.WING_SALVO:BossAttack.SPIRAL;}
    private void startBossAttack(Enemy boss,BossAttack attack){boss.bossAttack=attack;boss.bossSecondaryAttack=BossAttack.NONE;boss.bossAttackStep=0;boss.bossAttackTimer=0;advanceBossAttack(boss,false,(float)Math.atan2(y-boss.y,x-boss.x));}
    private void startBossCombo(Enemy boss){BossAttack[][] cycle={{BossAttack.SPIRAL,BossAttack.AIMED_BURST},{BossAttack.RADIAL,BossAttack.WING_SALVO},{BossAttack.SPIRAL,BossAttack.WING_SALVO},{BossAttack.RADIAL,BossAttack.AIMED_BURST}};BossAttack[] pair=cycle[boss.bossAttackIndex++%cycle.length];boss.bossAttack=pair[0];boss.bossSecondaryAttack=pair[1];boss.bossAttackStep=boss.bossSecondaryAttackStep=0;boss.bossAttackTimer=boss.bossSecondaryAttackTimer=0;float aim=(float)Math.atan2(y-boss.y,x-boss.x);advanceBossAttack(boss,false,aim);advanceBossAttack(boss,true,aim);}
    private void advanceBossAttack(Enemy boss,boolean secondary,float aim){BossAttack attack=secondary?boss.bossSecondaryAttack:boss.bossAttack;int step=secondary?boss.bossSecondaryAttackStep:boss.bossAttackStep;switch(attack){case RADIAL:fireBossRadial(boss,16+(boss.bossPhase==4?5:0),220+(boss.bossPhase==4?20:0),0);finishBossAttack(boss,secondary);break;case AIMED_BURST:for(int i=-1;i<=1;i++)addShot(aim+i*.13f,true,boss.x,boss.y,330,1,1);finishBossAttack(boss,secondary);break;case WING_SALVO:fireBossWing(boss,aim);if(++step<2)setBossAttackState(boss,secondary,attack,step,.25f);else finishBossAttack(boss,secondary);break;case SPIRAL:fireBossRadial(boss,11,235,step*.157f);if(++step<5)setBossAttackState(boss,secondary,attack,step,.24f);else finishBossAttack(boss,secondary);break;default:break;}}
    private void setBossAttackState(Enemy boss,boolean secondary,BossAttack attack,int step,float timer){if(secondary){boss.bossSecondaryAttack=attack;boss.bossSecondaryAttackStep=step;boss.bossSecondaryAttackTimer=timer;}else{boss.bossAttack=attack;boss.bossAttackStep=step;boss.bossAttackTimer=timer;}}
    private void fireBossRadial(Enemy boss,int count,float speed,float offset){for(int i=0;i<count;i++)addShot(offset+i*((float)Math.PI*2/count),true,boss.x,boss.y,speed,1,1);}
    private void fireBossWing(Enemy boss,float aim){for(int i=-3;i<=3;i++)addShot(aim+i*.16f,true,boss.x,boss.y,300,1,1);}
    private void finishBossAttack(Enemy boss,boolean secondary){if(secondary)boss.bossSecondaryAttack=BossAttack.NONE;else boss.bossAttack=BossAttack.NONE;if(boss.bossAttack==BossAttack.NONE&&boss.bossSecondaryAttack==BossAttack.NONE){boss.bossAttackTimer=bossPatternInterval(boss);if(boss.bossGateActive)boss.bossGateActive=false;}}
    private void updateShots(float dt){for(Iterator<Shot>it=shots.iterator();it.hasNext();){Shot s=it.next();float ox=s.x,oy=s.y;s.flightAge+=dt;if(s.type==ProjectileType.CRIMSON_ROCKET||s.type==ProjectileType.CRIMSON_ABILITY_ROCKET)updateCrimsonRocket(s,dt);else if(s.homing&&!s.hostile)updateUpgradeHoming(s);s.x+=s.vx*dt;s.y+=s.vy*dt;s.life-=dt;if(s.hostile){if(segmentHits(ox,oy,s.x,s.y,x,y,25)){hurt();s.life=0;}}else{for(Enemy e:enemies){if(e.warning>0||e.hp<=0||s.hitIds.contains(e.id))continue;if(segmentHits(ox,oy,s.x,s.y,e.x,e.y,e.radius+4)){hitEnemy(s,e);if(s.life<=0)break;}}if(s.life>0)for(BossHatchling hatchling:bossHatchlings){if(hatchling.hp<=0||s.hitIds.contains(hatchling.id))continue;if(segmentHits(ox,oy,s.x,s.y,hatchling.x,hatchling.y,BossHatchling.RADIUS+4)){hitBossHatchling(s,hatchling);if(s.life<=0)break;}}}if(s.life<=0||s.x<-100||s.y<-100||s.x>ARENA_W+100||s.y>ARENA_H+100)it.remove();}}
    private void updateUpgradeHoming(Shot shot){Enemy target=nearestEnemy(shot.x,shot.y,shot.hitIds);if(target==null)return;float speed=(float)Math.sqrt(shot.vx*shot.vx+shot.vy*shot.vy),wanted=(float)Math.atan2(target.y-shot.y,target.x-shot.x);shot.vx+=(float)Math.cos(wanted)*speed*.12f;shot.vy+=(float)Math.sin(wanted)*speed*.12f;float length=(float)Math.sqrt(shot.vx*shot.vx+shot.vy*shot.vy);shot.vx=shot.vx/length*speed;shot.vy=shot.vy/length*speed;shot.headingRadians=(float)Math.atan2(shot.vy,shot.vx);}
    private void updateCrimsonRocket(Shot rocket,float dt){
        if(!validRocketTarget(rocket.target))rocket.target=nearestRocketTarget(rocket.x,rocket.y,rocket.hitIds);
        if(rocket.target!=null&&rocket.flightAge>=NormalLevelController.CRIMSON_ROCKET_GUIDANCE_DELAY){float wanted=(float)Math.atan2(rocket.target.rocketTargetY()-rocket.y,rocket.target.rocketTargetX()-rocket.x);float difference=wrapAngle(wanted-rocket.headingRadians);float maxTurn=(float)Math.toRadians(NormalLevelController.CRIMSON_ROCKET_TURN_RATE_DEGREES)*dt;rocket.headingRadians=wrapAngle(rocket.headingRadians+clamp(difference,-maxTurn,maxTurn));}
        float speedMultiplier=crimsonRocketSpeedMultiplier(rocket.abilityShot);float maxSpeed=NormalLevelController.CRIMSON_ROCKET_MAX_SPEED*speedMultiplier;rocket.speed=Math.min(maxSpeed,rocket.speed+NormalLevelController.CRIMSON_ROCKET_ACCELERATION*speedMultiplier*dt);rocket.vx=(float)Math.cos(rocket.headingRadians)*rocket.speed;rocket.vy=(float)Math.sin(rocket.headingRadians)*rocket.speed;emitRocketSmoke(rocket,dt);
    }
    private boolean validRocketTarget(NormalRocketTarget target){if(target==null||!target.rocketTargetAlive())return false;if(target instanceof Enemy)return enemies.contains(target);if(target instanceof BossHatchling)return bossHatchlings.contains(target);return false;}
    private static float wrapAngle(float radians){while(radians>(float)Math.PI)radians-=(float)Math.PI*2;while(radians<-(float)Math.PI)radians+=(float)Math.PI*2;return radians;}
    private void emitRocketSmoke(Shot rocket,float dt){rocket.smokeTimer-=dt;while(rocket.smokeTimer<=0){if(rocketSmoke.size()>=MAX_CRIMSON_ROCKET_SMOKE)rocketSmoke.remove(0);rocketSmoke.add(new RocketSmoke(rocket.x,rocket.y));rocket.smokeTimer+=.06f;}}
    private void updateRocketSmoke(float dt){for(Iterator<RocketSmoke>it=rocketSmoke.iterator();it.hasNext();){RocketSmoke smoke=it.next();smoke.age+=dt;if(smoke.age>=RocketSmoke.LIFETIME)it.remove();}}
    private void hitEnemy(Shot s,Enemy e){float dmg=modifiedDamage(s.damage,e);damageEnemy(e,dmg);s.hitIds.add(e.id);effect(e.x,e.y,(int)dmg,false);if(rank(Upgrade.PLASMA_BURN)>0){e.burnTime=Math.max(e.burnTime,2.2f);e.burnDps=Math.max(e.burnDps,damage()*.10f*rank(Upgrade.PLASMA_BURN));}if(rank(Upgrade.CRYO_ROUNDS)>0){e.slowTime=Math.max(e.slowTime,1.6f);e.slowAmount=Math.max(e.slowAmount,.10f*rank(Upgrade.CRYO_ROUNDS));}if(!s.abilityShot&&rank(Upgrade.EXPLOSIVE_ROUNDS)>0)damageArea(e.x,e.y,32+18*rank(Upgrade.EXPLOSIVE_ROUNDS),damage()*(.35f+.15f*rank(Upgrade.EXPLOSIVE_ROUNDS)),true);if(bounceShot(s,e.x,e.y))return;if(--s.hitsLeft<=0)s.life=0;}
    private void hitBossHatchling(Shot s,BossHatchling hatchling){float dmg=Math.min(Math.max(0,s.damage),Math.max(0,hatchling.hp));hatchling.hp-=dmg;hatchling.hitFlash=.09f;s.hitIds.add(hatchling.id);effect(hatchling.x,hatchling.y,(int)dmg,false);if(!s.abilityShot&&rank(Upgrade.EXPLOSIVE_ROUNDS)>0)damageArea(hatchling.x,hatchling.y,32+18*rank(Upgrade.EXPLOSIVE_ROUNDS),damage()*(.35f+.15f*rank(Upgrade.EXPLOSIVE_ROUNDS)),true);if(bounceShot(s,hatchling.x,hatchling.y))return;if(--s.hitsLeft<=0)s.life=0;}
    private boolean bounceShot(Shot s,float fromX,float fromY){if(s.bounces<=0)return false;NormalRocketTarget next=nearestRocketTarget(fromX,fromY,s.hitIds);if(next==null)return false;s.bounces--;s.damage*=.7f;float a=(float)Math.atan2(next.rocketTargetY()-fromY,next.rocketTargetX()-fromX),sp=(float)Math.sqrt(s.vx*s.vx+s.vy*s.vy);s.vx=(float)Math.cos(a)*sp;s.vy=(float)Math.sin(a)*sp;return true;}
    private float modifiedDamage(float base,Enemy e){float d=base;if(e.kind==Kind.BOSS)d*=1+.20f*rank(Upgrade.BOSS_HUNTER);if(e.kind==Kind.TANK)d*=1+.25f*rank(Upgrade.ANTI_ARMOR);if(random.nextFloat()<.075f*rank(Upgrade.CRITICAL_CORE))d*=2;return d;}
    private void damageArea(float px,float py,float radius,float dmg,boolean suppressDeathBurst){for(Enemy e:enemies)if(e.hp>0&&dist2(px,py,e.x,e.y)<=(radius+e.radius)*(radius+e.radius)){damageEnemy(e,dmg);if(suppressDeathBurst)e.suppressDeathBurst=true;}for(BossHatchling hatchling:bossHatchlings)if(hatchling.hp>0&&dist2(px,py,hatchling.x,hatchling.y)<=(radius+BossHatchling.RADIUS)*(radius+BossHatchling.RADIUS)){hatchling.hp-=dmg;hatchling.hitFlash=.09f;}effect(px,py,(int)dmg,false);}
    private void damageEnemy(Enemy enemy,float damage){if(enemy.hp<=0)return;if(enemy.tankShield!=null)damage=enemy.tankShield.absorb(damage);if(enemy.kind!=Kind.BOSS){enemy.hp-=damage;return;}if(enemy.bossGateActive){enemy.hp=Math.max(enemy.bossGateFloor,enemy.hp-damage);return;}float next=enemy.hp-damage,gate=bossGateForPhase(enemy.bossPhase);if(gate>0&&next<=gate){enemy.hp=gate;enemy.bossGateFloor=gate;enemy.bossGateActive=true;enemy.bossTransitionTimer=1f;enemy.bossPhase++;enemy.bossAttack=enemy.bossSecondaryAttack=BossAttack.NONE;enemy.bossAttackTimer=enemy.bossSecondaryAttackTimer=0;return;}enemy.hp=next;}
    private float bossGateForPhase(int phase){return phase==1?9000f:phase==2?6000f:phase==3?3000f:0f;}
    private void updateBossEggs(float dt){for(Iterator<BossEggProjectile>it=bossEggs.iterator();it.hasNext();){BossEggProjectile egg=it.next();egg.update(dt);if(!egg.cracking&&segmentHits(egg.x-egg.vx*dt,egg.y-egg.vy*dt,egg.x,egg.y,x,y,BossEggProjectile.RADIUS+25f)){hurt();it.remove();}else if(egg.outsideWorld(ARENA_W,ARENA_H))it.remove();else if(egg.readyToHatch()){if(bossHatchlings.size()<MAX_BOSS_HATCHLINGS)bossHatchlings.add(new BossHatchling(++nextId,egg.x,egg.y));it.remove();}}}
    private void updateBossHatchlings(float dt){for(Iterator<BossHatchling>it=bossHatchlings.iterator();it.hasNext();){BossHatchling hatchling=it.next();hatchling.update(dt,x,y);hatchling.x=clamp(hatchling.x,BossHatchling.RADIUS,ARENA_W-BossHatchling.RADIUS);hatchling.y=clamp(hatchling.y,BossHatchling.RADIUS,ARENA_H-BossHatchling.RADIUS);if(hatchling.readyToExplode()){hatchlingExplosionEvents++; bossExplosions.add(new BossExplosion(hatchling.x,hatchling.y));if(dist2(x,y,hatchling.x,hatchling.y)<=(BossHatchling.EXPLOSION_RADIUS+25f)*(BossHatchling.EXPLOSION_RADIUS+25f))hurtTemporarily();it.remove();}}}
    private void updateBossExplosions(float dt){for(Iterator<BossExplosion>it=bossExplosions.iterator();it.hasNext();){BossExplosion explosion=it.next();explosion.age+=dt;if(explosion.age>=BossExplosion.LIFETIME)it.remove();}}
    private void removeBossHatchlings(){for(Iterator<BossHatchling>it=bossHatchlings.iterator();it.hasNext();){BossHatchling hatchling=it.next();if(hatchling.hp<=0){effect(hatchling.x,hatchling.y,0,false);it.remove();}}}
    private void removeDeadEnemies(){boolean boss=false;for(Iterator<Enemy>it=enemies.iterator();it.hasNext();){Enemy e=it.next();if(e.hp>0)continue;if(e.kind==Kind.CHASER)scoutDeathEvents++;else if(e.kind==Kind.SHOOTER)gunnerDeathEvents++;else if(e.kind==Kind.TANK){tankDeathEvents++;tankDeaths.add(new TankDeath(e.x,e.y,e.radius*2.6f,elapsed));}kills++;if(e.kind==Kind.BOSS)boss=true;if(rank(Upgrade.DEATH_BURST)>0&&!e.suppressDeathBurst)damageArea(e.x,e.y,50+22*rank(Upgrade.DEATH_BURST),damage()*(.35f+.15f*rank(Upgrade.DEATH_BURST)),true);if(rank(Upgrade.KILL_MOMENTUM)>0)killMomentumTime=3;abilityCooldown=Math.max(0,abilityCooldown-(rank(Upgrade.KILL_RECHARGE)==1?.4f:rank(Upgrade.KILL_RECHARGE)==2?.7f:rank(Upgrade.KILL_RECHARGE)>=3?1f:0));if(pickups.size()<250)pickups.add(new Pickup(e.x,e.y,PickupType.XP,e.kind==Kind.TANK?9:e.kind==Kind.SHOOTER?6:4));dropRunCoin(e);if(e.kind==Kind.BOSS){if(random.nextFloat()<BOSS_HEART_DROP_CHANCE+.02f*rank(Upgrade.LUCKY_SALVAGE)&&pickups.size()<250)pickups.add(new Pickup(e.x+15,e.y,PickupType.HEART,1));}else dropCombatPickup(e);it.remove();}if(boss){bossEggs.clear();bossHatchlings.clear();bossExplosions.clear();bossTargetLockAttack.stop();resumeSignatureAfterTargetLock=false;state=State.WON;}}
    private void dropCombatPickup(Enemy e){if(pickups.size()>=250)return;PickupType type=PickupDropTable.ROGUELIKE.roll(random.nextFloat(),.02f*rank(Upgrade.LUCKY_SALVAGE));if(type!=null)pickups.add(new Pickup(e.x+15,e.y,type,1));}
    private void dropRunCoin(Enemy e){float chance;int value;switch(e.kind){case SHOOTER:chance=.35f;value=10;break;case TANK:chance=.60f;value=20;break;case BOSS:chance=1f;value=100;break;default:chance=.20f;value=5;}if(pickups.size()<250&&(chance>=1f||random.nextFloat()<chance))pickups.add(new Pickup(e.x-15,e.y,PickupType.RUN_COIN,value));}
    private void updatePickups(float dt){updatePickupsOnly(dt,x,y,true);}
    /** Runs the real pickup attraction/collection rules without spawning or advancing an expedition. */
    PickupCollection updatePickupsOnly(float dt,float collectorX,float collectorY){return updatePickupsOnly(dt,collectorX,collectorY,false);}
    private PickupCollection updatePickupsOnly(float dt,float collectorX,float collectorY,boolean expeditionExpiry){
        PickupCollection collected=pickupCollectionScratch;collected.xp=collected.runCoins=collected.hearts=0;
        for(Iterator<Pickup>it=pickups.iterator();it.hasNext();){
            Pickup p=it.next();p.age+=dt;
            if(expeditionExpiry&&hasExpiringPickupEffect(p.type)&&p.age>=PICKUP_LIFETIME){it.remove();continue;}
            float dx=collectorX-p.x,dy=collectorY-p.y,d=(float)Math.sqrt(dx*dx+dy*dy),range=105+rank(Upgrade.MAGNET)*70+(p.type==PickupType.HEART?rank(Upgrade.HEART_MAGNET)*100:0);
            if(d<range&&d>0){float travel=Math.min(d,540*dt);p.x+=dx/d*travel;p.y+=dy/d*travel;}
            if(d<30){
                boolean consumed=true;
                if(p.type==PickupType.HEART){int before=hp;consumed=pickupBuffs.collect(p.type,this,p.x,p.y);collected.hearts+=hp-before;}
                else if(p.type==PickupType.RUN_COIN){runCoins+=p.value;collected.runCoins+=p.value;}
                else if(p.type==PickupType.XP){int gained=(int)Math.ceil(p.value*(1+.15f*rank(Upgrade.SCHOLAR_CORE)));xp+=gained;collected.xp+=gained;xpPickupEvents++;}
                else consumed=pickupBuffs.collect(p.type,this,p.x,p.y);
                if(consumed)it.remove();
            }else if(!expeditionExpiry&&p.age>90)it.remove();
        }
        return collected;
    }
    private void updateEffects(float dt){for(Iterator<Effect>it=effects.iterator();it.hasNext();){Effect e=it.next();e.life-=dt;if(e.life<=0)it.remove();}}
    void checkLevelUp(){if(xp<xpNeeded())return;xp-=xpNeeded();level++;rollUpgradeChoices();state=choices.isEmpty()?State.PLAYING:State.UPGRADE;}
    /** Reusable seeded generator for future paid rerolls; it has no currency dependency. */
    public void rollUpgradeChoices(){choices.clear();Set<Upgrade> used=new HashSet<>();for(int slot=0;slot<3;slot++){Upgrade u=rollOneUpgrade(rollRarity(),used);if(u==null)break;choices.add(u);used.add(u);}}
    public int nextRerollCost(){return rerollsUsed<3?0:(rerollsUsed-2)*50;}
    public int freeRerollsRemaining(){return Math.max(0,3-rerollsUsed);}
    public boolean canReroll(){return state==State.UPGRADE&&!choices.isEmpty()&&runCoins>=nextRerollCost();}
    /** Rerolls are expedition-scoped; this spends only Run Coins and retains the upgrade pause. */
    public boolean rerollUpgrades(){if(!canReroll())return false;List<Upgrade> old=new ArrayList<>(choices);rollUpgradeChoices();if(choices.isEmpty()){choices.addAll(old);return false;}if(new HashSet<>(choices).equals(new HashSet<>(old))){rollUpgradeChoices();if(choices.isEmpty()){choices.addAll(old);return false;}}int cost=nextRerollCost();runCoins-=cost;rerollsUsed++;return true;}
    private Rarity rollRarity(){return rarityForRoll(random.nextInt(100));}
    static Rarity rarityForRoll(int n){return n<80?Rarity.COMMON:n<97?Rarity.RARE:Rarity.LEGENDARY;}
    private Upgrade rollOneUpgrade(Rarity wanted,Set<Upgrade> used){List<Upgrade> pool=legalPool(wanted,used);if(pool.isEmpty()&&wanted==Rarity.LEGENDARY)pool=legalPool(Rarity.RARE,used);if(pool.isEmpty()&&(wanted==Rarity.LEGENDARY||wanted==Rarity.RARE))pool=legalPool(Rarity.COMMON,used);if(pool.isEmpty())for(Rarity r:Rarity.values()){pool=legalPool(r,used);if(!pool.isEmpty())break;}return pool.isEmpty()?null:pool.get(random.nextInt(pool.size()));}
    private List<Upgrade> legalPool(Rarity rarity,Set<Upgrade> used){List<Upgrade> pool=new ArrayList<>();for(Upgrade u:Upgrade.values())if(allowedUpgrades.contains(u)&&u.rarity==rarity&&!used.contains(u)&&rank(u)<u.limit&&(u!=Upgrade.REPAIR||hp<maxHp))pool.add(u);return pool;}
    public Upgrade choose(int index){if(state!=State.UPGRADE||index<0||index>=choices.size())return null;Upgrade u=choices.get(index);ranks[u.ordinal()]++;if(u==Upgrade.HULL){maxHp++;hp=Math.min(maxHp,hp+1);}if(u==Upgrade.REPAIR)hp=Math.min(maxHp,hp+2);if(u==Upgrade.ABILITY)abilityCooldown=Math.min(abilityCooldown,abilityInterval());if(u==Upgrade.GLASS_CANNON){maxHp=Math.max(1,maxHp-2);hp=Math.min(hp,maxHp);}choices.clear();state=State.PLAYING;checkLevelUp();return u;}
    void hurt(){hurtPlayer(true);}
    private boolean hurtPlayer(boolean allowSecondChance){if(invulnerable>0||hp<=0)return false;if(rank(Upgrade.REACTIVE_ARMOR)>0&&reactiveArmorCooldown<=0){reactiveArmorCooldown=rank(Upgrade.REACTIVE_ARMOR)==1?20:rank(Upgrade.REACTIVE_ARMOR)==2?15:10;effect(x,y,0,true);return false;}if(pickupBuffs.blockHit()){effect(x,y,0,true);return false;}if(allowSecondChance&&hp==1&&rank(Upgrade.SECOND_CHANCE)>0&&!secondChanceConsumed){secondChanceConsumed=true;invulnerable=2;effect(x,y,0,true);return false;}hp--;invulnerable=1.3f;effect(x,y,1,true);return true;}
    private void hurtTemporarily(){if(!hurtPlayer(false)||hp<=0)return;temporaryHeartRestores.add(new TemporaryHeartRestore(BossHatchling.TEMPORARY_HEART_DURATION));}
    private void updateTemporaryHeartRestores(float dt){for(Iterator<TemporaryHeartRestore>it=temporaryHeartRestores.iterator();it.hasNext();){TemporaryHeartRestore restore=it.next();restore.remaining-=dt;if(restore.remaining<=0){hp=Math.min(maxHp,hp+1);it.remove();}}}
    void debugSpawnPickup(PickupType type,float spawnX,float spawnY){pickups.add(new Pickup(spawnX,spawnY,type,1));}
    @Override public int pickupHp(){return hp;}
    @Override public int pickupMaxHp(){return maxHp;}
    @Override public void pickupSetHp(int value){hp=value;}
    @Override public float pickupAbilityCooldown(){return abilityCooldown;}
    @Override public void pickupSetAbilityCooldown(float value){abilityCooldown=value;}
    @Override public void pickupClearHostileProjectiles(){shots.removeIf(shot->shot.hostile);}
    private Shot addShot(float a,boolean hostile,float sx,float sy,float speed,float dmg,int hits){if(shots.size()>=700)return new Shot(sx,sy,a,speed,dmg,hits,hostile);Shot s=new Shot(sx,sy,a,speed,dmg,hits,hostile);shots.add(s);return s;}
    private Enemy nearestEnemy(float px,float py,Set<Integer> exclude){Enemy best=null;float bestD=Float.MAX_VALUE;for(Enemy e:enemies)if(e.warning<=0&&e.hp>0&&!exclude.contains(e.id)){float d=dist2(px,py,e.x,e.y);if(d<bestD){bestD=d;best=e;}}return best;}
    private NormalRocketTarget nearestRocketTarget(float px,float py,Set<Integer> exclude){NormalRocketTarget best=null;float bestD=Float.MAX_VALUE;for(Enemy e:enemies)if(e.warning<=0&&e.hp>0&&!exclude.contains(e.id)){float d=dist2(px,py,e.x,e.y);if(d<bestD){bestD=d;best=e;}}for(BossHatchling hatchling:bossHatchlings)if(hatchling.hp>0&&!hatchling.readyToExplode()&&!exclude.contains(hatchling.id)){float d=dist2(px,py,hatchling.x,hatchling.y);if(d<bestD){bestD=d;best=hatchling;}}return best;}
    private int targetId(NormalRocketTarget target){return target instanceof Enemy?((Enemy)target).id:((BossHatchling)target).id;}
    private Enemy nearestVisibleEnemy(float cx,float cy,float vw,float vh,float zoom){Enemy best=null;float d=Float.MAX_VALUE;for(Enemy e:enemies)if(e.warning<=0&&e.hp>0&&isInsideCameraView(e.x,e.y,e.radius,cx,cy,vw,vh,zoom)){float v=dist2(x,y,e.x,e.y);if(v<d){d=v;best=e;}}return best;}
    private void effect(float px,float py,int damage,boolean hurt){if(effects.size()<90)effects.add(new Effect(px,py,damage,hurt));}
    boolean isBossWarningPending(){return bossWarningPending;}
    boolean isBossEncounterActive(){return bossSpawned&&!bossWarningPending;}
    /** Releases the Boss only after the shared presentation warning has completed. */
    void beginBossEncounter(){if(!bossWarningPending)return;bossWarningPending=false;for(Enemy e:enemies)if(e.kind==Kind.BOSS&&e.hp>0)e.warning=0;}
    private void spawn(Kind kind){float a=random.nextFloat()*(float)Math.PI*2,sx=clamp(x+(float)Math.cos(a)*900,80,ARENA_W-80),sy=clamp(y+(float)Math.sin(a)*900,80,ARENA_H-80);if(Math.hypot(sx-x,sy-y)<500){sx=x<ARENA_W/2?ARENA_W-100:100;sy=y<ARENA_H/2?ARENA_H-100:100;}float s=1+elapsed/400;Enemy e;switch(kind){case SHOOTER:e=new Enemy(++nextId,kind,sx,sy,32*s,23,105);break;case TANK:e=new Enemy(++nextId,kind,sx,sy,110*s,38,72);break;case BOSS:e=new Enemy(++nextId,kind,sx,sy,12000,80,85);e.warning=Float.MAX_VALUE;break;default:e=new Enemy(++nextId,kind,sx,sy,22*s,20,120+elapsed/8);}enemies.add(e);}
    static boolean segmentHits(float ax,float ay,float bx,float by,float cx,float cy,float r){float dx=bx-ax,dy=by-ay,l=dx*dx+dy*dy,t=l==0?0:clamp(((cx-ax)*dx+(cy-ay)*dy)/l,0,1),ex=ax+t*dx-cx,ey=ay+t*dy-cy;return ex*ex+ey*ey<=r*r;}
    static boolean isInsideCameraView(float x,float y,float radius,float cx,float cy,float vw,float vh,float zoom){float hw=vw*zoom*.5f,hh=vh*zoom*.5f,m=radius;return x+radius>=cx-hw-m&&x-radius<=cx+hw+m&&y+radius>=cy-hh-m&&y-radius<=cy+hh+m;}
    static float clamp(float n,float low,float high){return Math.max(low,Math.min(high,n));} static float dist2(float ax,float ay,float bx,float by){float dx=ax-bx,dy=ay-by;return dx*dx+dy*dy;}
}
