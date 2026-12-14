package com.spacechickenkiller.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.function.BooleanSupplier;

/** PvZ-style field archive: one real data-backed catalog for both playable combat modes. */
final class EncyclopediaPage extends SimpleMenuPage {
    private static final int PAGE_SIZE = 9;
    private static final Color CYAN = new Color(.22f, .84f, 1f, 1f);
    private static final Color MUTED = new Color(.43f, .61f, .72f, 1f);
    private static final Color GREEN = new Color(.263f, .82f, .478f, 1f);
    private static final Color ORANGE = new Color(1f, .624f, .263f, 1f);
    private static final Color RED = new Color(1f, .271f, .271f, 1f);

    private enum Mode { NORMAL, ROGUELIKE }
    private enum Category { ENEMIES, PICKUPS, UPGRADES }

    private final MenuHubScreen hub;
    private final Group entryGrid = new Group();
    private final Label detailTitle, detailMeta, detailBody, detailStats, pageLabel;
    private final Table detailContent = new Table();
    private final ScrollPane detailScroll;
    private final List<Texture> ownedTextures = new ArrayList<>();
    private final Animation<TextureRegion> scoutAnimation, gunnerAnimation, commanderAnimation;
    private final TankArt tankPreview;
    private final PickupArt pickupArt = new PickupArt();
    private final ShapeRenderer pickupShapes = new ShapeRenderer();
    private final EnumMap<PickupType, CombatPickup> pickupPreviews = new EnumMap<>(PickupType.class);
    private Mode mode = Mode.NORMAL;
    private Category category = Category.ENEMIES;
    private int page;
    private float previewTime;
    private Entry selectedEntry;

    EncyclopediaPage(MenuHubScreen hub) {
        super(hub, "ENCYCLOPEDIA");
        this.hub = hub;

        Texture scout = texture("art/v0.3.0/enemies/chicken-scout.png");
        Texture gunner = texture("art/v0.3.0/enemies/chicken-gunner.png");
        
        Texture commander = texture("art/v0.3.0/enemies/chicken-commander.png");
        scoutAnimation = animation(scout, 40, 40, 6);
        gunnerAnimation = animation(gunner, 40, 40, 6);
        commanderAnimation = animation(commander, 112, 96, 8);
        tankPreview = new TankArt();
        for (PickupType type : PickupType.values()) pickupPreviews.put(type, new CombatPickup(0f, 0f, type, 0));

        addActor(new PanelSurface(120f, 145f, 770f, 245f));
        DetailSurface detailSurface = new DetailSurface();
        detailSurface.setBounds(920f, 145f, 560f, 245f);
        addActor(detailSurface);

        addActor(nav("NORMAL", 500f, 458f, 280f, 42f,
            () -> mode == Mode.NORMAL, () -> true, () -> setMode(Mode.NORMAL)));
        addActor(nav("ROGUELIKE", 820f, 458f, 280f, 42f,
            () -> mode == Mode.ROGUELIKE, () -> true, () -> setMode(Mode.ROGUELIKE)));
        addActor(nav("ENEMIES", 430f, 405f, 220f, 40f,
            () -> category == Category.ENEMIES, () -> true, () -> setCategory(Category.ENEMIES)));
        addActor(nav("PICKUPS", 690f, 405f, 220f, 40f,
            () -> category == Category.PICKUPS, () -> true, () -> setCategory(Category.PICKUPS)));
        addActor(nav("UPGRADES", 950f, 405f, 220f, 40f,
            () -> category == Category.UPGRADES, () -> mode == Mode.ROGUELIKE, () -> setCategory(Category.UPGRADES)));

        entryGrid.setBounds(0f, 0f, MenuHubScreen.WIDTH, MenuHubScreen.HEIGHT);
        entryGrid.setTouchable(Touchable.childrenOnly);
        addActor(entryGrid);

        detailTitle = contentLabel("", Color.WHITE);
        detailMeta = contentLabel("", CYAN);
        detailBody = contentLabel("", new Color(.76f, .88f, .96f, 1f));
        detailStats = contentLabel("", new Color(.58f, .82f, .94f, 1f));
        detailContent.top().left();
        detailContent.add(detailTitle).width(350f).left().padBottom(8f).row();
        detailContent.add(detailMeta).width(350f).left().padBottom(16f).row();
        detailContent.add(sectionLabel("FIELD NOTES")).width(350f).left().padBottom(7f).row();
        detailContent.add(detailBody).width(350f).left().padBottom(18f).row();
        detailContent.add(sectionLabel("COMBAT DATA")).width(350f).left().padBottom(7f).row();
        detailContent.add(detailStats).width(350f).left().padBottom(24f).row();
        detailScroll = new ScrollPane(detailContent, detailScrollStyle());
        detailScroll.setBounds(1065f, 158f, 390f, 216f);
        detailScroll.setScrollingDisabled(true, false);
        detailScroll.setFadeScrollBars(false);
        detailScroll.setScrollbarsVisible(true);
        detailScroll.setOverscroll(false, false);
        detailScroll.setCancelTouchFocus(false);
        addActor(detailScroll);

        addActor(nav("< PREV", 545f, 92f, 145f, 38f,
            () -> false, () -> page > 0, () -> { page--; refreshEntries(); }));
        pageLabel = label("", hub.hudSmallFont(), CYAN, 700f, 92f, 200f, 38f, Align.center, false);
        addActor(pageLabel);
        addActor(nav("NEXT >", 910f, 92f, 145f, 38f,
            () -> false, () -> page + 1 < pageCount(entries()), () -> { page++; refreshEntries(); }));

        refreshEntries();
    }

    @Override public void act(float delta) {
        super.act(delta);
        previewTime += Math.min(Math.max(0f, delta), .1f);
    }

    private void setMode(Mode next) {
        if (mode == next) return;
        mode = next;
        if (mode == Mode.NORMAL && category == Category.UPGRADES) category = Category.ENEMIES;
        page = 0;
        refreshEntries();
    }

    /** Character-specific Ability upgrades stay synchronized after returning from Character Select. */
    void refreshForCurrentCharacter() { refreshEntries(); }

    private void setCategory(Category next) {
        if (next == Category.UPGRADES && mode != Mode.ROGUELIKE) return;
        if (category == next) return;
        category = next;
        page = 0;
        refreshEntries();
    }

    private void refreshEntries() {
        List<Entry> entries = entries();
        int pages = pageCount(entries);
        page = Math.max(0, Math.min(page, pages - 1));
        entryGrid.clearChildren();
        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, entries.size());
        selectedEntry = start < end ? entries.get(start) : null;
        for (int index = start; index < end; index++) {
            int slot = index - start;
            int column = slot % 3;
            int row = slot / 3;
            EntryButton button = new EntryButton(entries.get(index));
            button.setBounds(140f + column * 247f, 315f - row * 75f, 230f, 60f);
            entryGrid.addActor(button);
        }
        pageLabel.setText("PAGE " + (page + 1) + " / " + pages);
        updateDetail();
    }

    private void select(Entry entry) { selectedEntry = entry; updateDetail(); }

    private void updateDetail() {
        if (selectedEntry == null) {
            detailTitle.setText("NO DATA"); detailMeta.setText(""); detailBody.setText(""); detailStats.setText("");
            return;
        }
        detailTitle.setText(selectedEntry.name);
        detailMeta.setText(selectedEntry.tag);
        detailMeta.getStyle().fontColor = selectedEntry.accent;
        detailBody.setText(selectedEntry.description);
        detailStats.setText(selectedEntry.details);
        detailContent.invalidateHierarchy();
        detailContent.pack();
        detailScroll.layout();
        detailScroll.setScrollY(0f);
    }

    private List<Entry> entries() {
        if (category == Category.UPGRADES) return upgradeEntries();
        if (category == Category.PICKUPS) return pickupEntries(mode == Mode.ROGUELIKE);
        return enemyEntries(mode);
    }

    private List<Entry> enemyEntries(Mode selectedMode) {
        if (selectedMode == Mode.NORMAL) return Arrays.asList(
            entry("SCOUT", "LIGHT ASSAULT",
                "The standard invasion fighter. Scouts enter in formations, hold or strafe inside their assigned combat lane, and eventually advance toward the defense line. Their low durability makes them easy to remove individually, but groups can divide the player's attention.",
                "24 HP  //  RADIUS 26  //  RENDER SIZE 84\n\nWEAPON\nFires one straight egg projectile downward at speed 260 every 1.8 seconds.\n\nTHREAT\nA breach ends the mission. Story saves the first two breaches. Scouts can drop shared combat pickups when destroyed.",
                CYAN, "SCOUT"),
            entry("GUNNER", "RANGED ATTACKER",
                "A reinforced ranged fighter introduced in the Crossfire wave. Gunners strafe inside combat lanes and cover a wider section of the screen than Scouts, forcing the player to read gaps instead of dodging a single lane.",
                "80 HP  //  RADIUS 34  //  RENDER SIZE 106\n\nWEAPON\nFires a three-projectile aimed fan. Projectiles travel at speed 265 with 0.16-radian spacing. Fire interval: 1.7 seconds.\n\nTHREAT\nIts spread becomes dangerous when two Gunners overlap. It can drop shared combat pickups when destroyed.",
                ORANGE, "GUNNER"),
            entry("TANK", "HEAVY ARMOR",
                "The most durable standard Normal enemy. Tanks enter and advance more slowly, but their large health pool keeps them on screen long enough to create sustained projectile pressure and a serious defense-line threat.",
                "SHIELD: 115 HP (50% of maximum hull HP). Regenerates fully 5 seconds after breaking. Excess damage hits the hull.\n\n230 HP  //  RADIUS 46  //  RENDER SIZE 140\n\nWEAPON\nFires a fixed five-projectile downward fan at speed 225 with 0.22-radian spacing. Fire interval: 1.65 seconds.\n\nTHREAT\nPrioritize it before its escort is cleared; otherwise its armor can carry it through the defense line. It can drop shared combat pickups.",
                RED, "TANK"),
            entry("BOSS HATCHLING", "SELF-DESTRUCT MINION",
                "IRON BEAK launches eggs that fly for 1.5 seconds, crack for 0.25 seconds, and hatch into these smaller Scout-class attackers. A hatchling immediately pursues the player and begins flashing during the final 0.6 seconds of its fuse.",
                "12 HP  //  SPEED 242  //  CHASE TIME 3s\n\n"
                    + "EXPLOSION\nAfter three seconds it detonates with a 110-unit blast radius. Invulnerability can block the hit. Otherwise one heart is removed temporarily and returns after 3 seconds. A pilot at 1 heart is defeated immediately.\n\n"
                    + "TACTICS\nDestroy it before the fuse completes or leave the blast area. Crimson rockets may prioritize a nearby hatchling. Destroyed hatchlings grant no kills, XP, Run Coins, or item drops. A maximum of six may be active.",
                ORANGE, "HATCHLING"),
            entry("COMMANDER", "IRON BEAK  //  LEVEL BOSS",
                "IRON BEAK enters after the five authored waves with 1,100 HP. Its health bar changes from green (#13FF00) to lime (#DDFF00), orange (#FF8000), and red (#FF1900) as each phase begins. Damage cannot skip a phase threshold.",
                "PHASE 1  //  100%-75%\nCycles 16-shot radial rings and aimed three-shot bursts with 2.1 seconds between patterns.\n\n"
                    + "PHASE 2  //  75%-50%\nHealth stops at 75%. IRON BEAK becomes invulnerable, tracks the player for 2 seconds, locks that position, then fires 15 high-speed shots at 1,200 speed. A Wing Salvo follows before normal Radial and Wing Salvo attacks resume.\n\n"
                    + "PHASE 3  //  50%-25%\nThe invulnerable lock-on sequence repeats, followed by a Spiral signature attack. Pattern downtime is cut from 2.1 seconds to 1.05 seconds. Radial, Wing Salvo, and Spiral attacks enter the cycle.\n\n"
                    + "PHASE 4  //  BELOW 25%\nThe lock-on sequence repeats again. IRON BEAK then combines two legacy patterns at the same time. Its radial ring grows from 16 to 21 projectiles and fires faster.\n\n"
                    + "EGG HATCH\nOutside threshold sequences, every 6 seconds the Boss launches 3 eggs in an 18-degree spread at speed 235. Eggs hatch into self-destructing Boss Hatchlings; no more than 6 hatchlings can be active.\n\n"
                    + "THRESHOLD ARMOR\nWhile the lock-on and required signature attack are running, damage is clamped at the current 75%, 50%, or 25% health gate. Normal attacks resume only after the phase sequence finishes.",
                RED, "COMMANDER"),
            sectorBoss(2, "SOLAR RAILS",
                "Cinder Wing dives as it reaches the edge of each pass. Five striped lanes light up across the field.",
                "Stand between the stripes. Each set shifts by half a lane, so your last refuge is rarely safe twice."),
            sectorBoss(3, "PRISM GATE",
                "Prism Talon traces a figure eight over the ice. Two curtains close on the field, leaving one narrow opening.",
                "Move to the center of the opening as soon as you see the stripes. The gate narrows after each threshold."),
            sectorBoss(4, "VOID BLOOM",
                "Void Caller marks where you were when the warning appeared, then collapses the circle.",
                "Leave the circle before the meter fills. The blast grows with each phase. Keep open space to one side."),
            sectorBoss(5, "CROWN CROSS",
                "The Matriarch combines the three previous sectors' warnings, then traps your last position in a cross.",
                "Expect rails, a gate, a circle, then a cross. During the cross move diagonally until you have cleared both bars."));
        return Arrays.asList(
            entry("CHASER", "CLOSE ASSAULT",
                "The basic Expedition pursuer. Chasers continuously close distance and deal contact damage. Their health and movement speed increase as the five-minute expedition continues, so late-run swarms are more dangerous than early ones.",
                "22 BASE HP  //  RADIUS 20  //  BASE SPEED 120\n\nWEAPON\nWhen visible, fires one aimed hostile projectile at speed 280 every 2.5 seconds.\n\nREWARDS\nDrops 4 base XP. Has a 20% chance to drop a 5-value Run Coin, plus the shared Roguelike combat-pickup roll.",
                CYAN, "SCOUT"),
            entry("SHOOTER", "RANGED ATTACKER",
                "A ranged Expedition enemy that tries to maintain a 320-460 unit engagement distance. It approaches when too far away, retreats when too close, and fires only while visible inside the camera view.",
                "32 BASE HP  //  RADIUS 23  //  SPEED 105\n\nWEAPON\nFires one aimed hostile projectile at speed 280 every 2.5 seconds. Contact still damages the player.\n\nREWARDS\nDrops 6 base XP. Has a 35% chance to drop a 10-value Run Coin, plus the shared combat-pickup roll.",
                ORANGE, "GUNNER"),
            entry("TANK", "HEAVY ASSAULT",
                "A slow armored pursuer with a large health pool. Tanks move directly toward the player and remain dangerous through contact damage and ranged fire. Anti-Armor specifically increases damage against this class.",
                "SHIELD: 50% of maximum hull HP (scales with hull). Regenerates fully 5 seconds after breaking. Excess damage hits the hull.\n\n110 BASE HP  //  RADIUS 38  //  SPEED 72\n\nWEAPON\nFires one aimed hostile projectile at speed 280 every 2.5 seconds while visible.\n\nREWARDS\nDrops 9 base XP. Has a 60% chance to drop a 20-value Run Coin, plus the shared combat-pickup roll.",
                RED, "TANK"),
            entry("BOSS HATCHLING", "SELF-DESTRUCT MINION",
                "The Commander launches eggs that fly for 1.5 seconds, crack for 0.25 seconds, and hatch into these smaller Scout-class attackers. A hatchling immediately pursues the player and begins flashing during the final 0.6 seconds of its fuse.",
                "12 HP  //  SPEED 242  //  CHASE TIME 3s\n\n"
                    + "EXPLOSION\nAfter three seconds it detonates with a 110-unit blast radius. Invulnerability can block the hit. Otherwise one heart is removed temporarily and returns after 3 seconds. A pilot at 1 heart is defeated immediately.\n\n"
                    + "TACTICS\nDestroy it before the fuse completes or leave the blast area. Crimson rockets may prioritize a nearby hatchling. Destroyed hatchlings grant no kills, XP, Run Coins, or item drops. A maximum of six may be active.",
                ORANGE, "HATCHLING"),
            entry("COMMANDER", "IRON BEAK  //  EXPEDITION BOSS",
                "IRON BEAK arrives when the expedition timer reaches five minutes. It enters with 12,000 HP and begins combat after the Boss warning. Its health bar changes from green (#13FF00) to lime (#DDFF00), orange (#FF8000), and red (#FF1900).",
                "PHASE 1  //  12,000-9,000 HP\nCycles 16-shot radial rings and aimed three-shot bursts with 2.1 seconds between patterns.\n\n"
                    + "PHASE 2  //  9,000-6,000 HP\nHealth stops at 9,000. IRON BEAK becomes invulnerable, tracks the player for 2 seconds, locks that position, then fires 15 high-speed shots at 1,200 speed. A Wing Salvo follows before its phase-two cycle resumes.\n\n"
                    + "PHASE 3  //  6,000-3,000 HP\nThe invulnerable lock-on sequence repeats, followed by a Spiral signature attack. Pattern downtime is halved to 1.05 seconds; Radial, Wing Salvo, and Spiral enter the cycle.\n\n"
                    + "PHASE 4  //  BELOW 3,000 HP\nThe lock-on sequence repeats again. IRON BEAK combines two legacy patterns simultaneously, expands Radial attacks from 16 to 21 projectiles, and increases their speed.\n\n"
                    + "EGG HATCH\nOutside threshold sequences, every 6 seconds the Boss launches 3 eggs in an 18-degree spread at speed 235. Eggs hatch into self-destructing Boss Hatchlings; no more than 6 hatchlings can be active.\n\n"
                    + "EXPEDITION REWARDS\nDefeating the Commander wins the run, always drops a 100-value Run Coin, and has a base 7% chance to drop a Heart. Lucky Salvage can increase the Heart chance.\n\n"
                    + "THRESHOLD ARMOR\nDamage cannot push the Boss below 9,000, 6,000, or 3,000 HP while its phase transition sequence is active.",
                RED, "COMMANDER")
        );
    }

    private List<Entry> pickupEntries(boolean roguelike) {
        List<Entry> result = new ArrayList<>();
        if (roguelike) {
            result.add(entry("EXPERIENCE", "PROGRESSION",
                "Physical XP dropped by every standard Expedition enemy. XP is attracted toward the ship inside the collection radius. Reaching the current level requirement pauses combat and opens the real three-choice Upgrade overlay.",
                "CHASER 4 XP  //  SHOOTER 6 XP  //  TANK 9 XP\n\nScholar Core adds 15% XP gained per rank. Tractor Beam increases attraction range. XP and level progress reset when a new expedition begins.",
                GREEN, "PICKUP_XP"));
            result.add(entry("RUN COIN", "EXPEDITION CURRENCY",
                "Temporary currency used to reroll the current three Upgrade choices. Run Coins are physical pickups and must be collected; they are not permanent account currency.",
                "CHASER: 20% for 5\nSHOOTER: 35% for 10\nTANK: 60% for 20\nCOMMANDER: guaranteed 100\n\nAll Run Coins reset when a new expedition begins.",
                ORANGE, "PICKUP_RUN_COIN"));
        }
        result.add(entry("HEART", "RECOVERY",
            "Restores one missing heart on contact. A Heart cannot be consumed at maximum health, so it remains available on the battlefield until damage creates room for healing.",
            "BASE DROP CHANCE: 5%\n\nIn Roguelike, Lucky Salvage can improve Heart drops and Heart Magnet expands only the Heart attraction range. The Commander also has a separate base 7% Heart-drop roll.",
            CYAN, "PICKUP_HEART"));
        result.add(entry("SHIELD", "DEFENSE",
            "Creates a cyan barrier that completely blocks the next valid incoming hit. The Shield is consumed instead of removing a heart and produces a short break effect.",
            "DROP CHANCE: " + (roguelike ? "5%" : "4%") + "\n\nOnly one Shield can be active. Collecting another while protected keeps the same one-hit barrier rather than stacking multiple blocks.",
            CYAN, "PICKUP_SHIELD"));
        result.add(entry("RAPID FIRE", "8-SECOND BUFF",
            "Reduces the primary-weapon firing interval to 60% of its normal value for eight seconds. It affects Pixel bolts and Crimson's normal rocket-volley cadence through the shared weapon rules.",
            "DROP CHANCE: " + (roguelike ? "4%" : "3%") + "\n\nCollecting another Rapid Fire pickup resets the timer to eight seconds. Durations do not stack.",
            ORANGE, "PICKUP_RAPID_FIRE"));
        result.add(entry("DAMAGE BOOST", "8-SECOND BUFF",
            "Increases primary-weapon damage to 150% of its normal value for eight seconds. It modifies the normal weapon without replacing character-specific projectile behavior.",
            "DROP CHANCE: " + (roguelike ? "4%" : "3%") + "\n\nCollecting another Damage Boost resets the timer to eight seconds. Durations do not stack.",
            RED, "PICKUP_DAMAGE_BOOST"));
        result.add(entry("ABILITY CHARGE", "COOLDOWN SUPPORT",
            "Immediately removes six seconds from the current Ability cooldown. It works with Pixel's Barrage and Crimson's Missile Storm while preserving each Ability's real cooldown state.",
            "DROP CHANCE: " + (roguelike ? "3%" : "2%") + "\n\nCannot be collected when the Ability is already ready, so the pickup remains on the field instead of being wasted.",
            new Color(.76f, .4f, 1f, 1f), "PICKUP_ABILITY_CHARGE"));
        result.add(entry("EMP", "PROJECTILE CLEAR",
            "Instantly destroys every standard hostile projectile currently active in the encounter. It does not damage enemies, alter Boss phases, remove friendly projectiles, or destroy the Boss's separate hatchable eggs and hatchlings.",
            "DROP CHANCE: " + (roguelike ? "2%" : "1%") + "\n\nCollection produces a brief cyan pulse around the player to confirm that the projectile field was cleared.",
            new Color(.45f, 1f, 1f, 1f), "PICKUP_EMP"));
        return result;
    }

    private List<Entry> upgradeEntries() {
        List<Entry> result = new ArrayList<>();
        NormalCharacter character = hub.selectedCharacter();
        for (RogueRun.Upgrade upgrade : RogueRun.Upgrade.values()) {
            Color accent = upgrade.rarity == RogueRun.Rarity.COMMON ? GREEN
                : upgrade.rarity == RogueRun.Rarity.RARE ? ORANGE : RED;
            String limit = upgrade.limit == Integer.MAX_VALUE ? "REPEATABLE" : "MAX " + upgrade.limit;
            result.add(entry(upgrade.titleFor(character).toUpperCase(), upgrade.rarity.label + "  //  " + limit,
                upgrade.descriptionFor(character),
                "Applies only to the current expedition.\nCurrent character: "
                    + (character == NormalCharacter.DEFAULT ? "PIXEL" : character.name()),
                accent, "UPGRADE"));
        }
        return result;
    }

    private Entry sectorBoss(int id, String pattern, String description, String tactic) {
        NormalLevelDefinition level = Campaign.level(id);
        return new Entry(level.bossName, "SECTOR 0" + id, description, level.bossHealth + " HP  //  " + pattern
            + "\n\n" + tactic + "\n\nARMOR\nAt 75%, 50% and 25% the boss must finish a marked attack before it takes more damage. Watch the bar for OPEN."
            + "\n\nPRACTICE\nClear " + Campaign.name(id) + ", then select its planet and press B to replay the duel.",
            SectorWorld.accent(id), "COMMANDER", id);
    }

    private Entry entry(String name, String tag, String description, String details, Color accent, String icon) {
        return new Entry(name, tag, description, details, new Color(accent), icon, 0);
    }

    private int pageCount(List<Entry> entries) { return Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE); }

    private NavButton nav(String text, float x, float y, float width, float height,
                          BooleanSupplier selected, BooleanSupplier enabled, Runnable action) {
        NavButton button = new NavButton(text, selected, enabled, action);
        button.setBounds(x, y, width, height);
        return button;
    }

    private Label label(String text, com.badlogic.gdx.graphics.g2d.BitmapFont font, Color color,
                        float x, float y, float width, float height, int align, boolean wrap) {
        Label label = new Label(text, new Label.LabelStyle(font, new Color(color)));
        label.setBounds(x, y, width, height); label.setAlignment(align); label.setWrap(wrap);
        label.setTouchable(Touchable.disabled);
        return label;
    }

    private Label contentLabel(String text, Color color) {
        Label label = new Label(text, new Label.LabelStyle(hub.pageButtonFont(), new Color(color)));
        label.setAlignment(Align.topLeft);
        label.setWrap(true);
        label.setTouchable(Touchable.disabled);
        return label;
    }

    private Label sectionLabel(String text) {
        Label label = new Label(text, new Label.LabelStyle(hub.hudSmallFont(), new Color(.26f, .9f, 1f, 1f)));
        label.setAlignment(Align.left);
        label.setTouchable(Touchable.disabled);
        return label;
    }

    private ScrollPane.ScrollPaneStyle detailScrollStyle() {
        ScrollPane.ScrollPaneStyle style = new ScrollPane.ScrollPaneStyle();
        style.vScroll = tint(new Color(.01f, .06f, .13f, .82f));
        style.vScrollKnob = tint(new Color(.16f, .82f, 1f, .9f));
        return style;
    }

    private Drawable tint(Color color) {
        Drawable drawable = new TextureRegionDrawable(new TextureRegion(hub.pixelTexture())).tint(color);
        if (drawable instanceof BaseDrawable) ((BaseDrawable)drawable).setMinWidth(9f);
        return drawable;
    }

    private Texture texture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path), false);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        ownedTextures.add(texture);
        return texture;
    }

    private Animation<TextureRegion> animation(Texture texture, int frameWidth, int frameHeight, int expectedFrames) {
        TextureRegion[][] split = TextureRegion.split(texture, frameWidth, frameHeight);
        if (split.length != 1 || split[0].length != expectedFrames)
            throw new IllegalArgumentException("Unexpected encyclopedia animation sheet: "
                + texture.getWidth() + "x" + texture.getHeight());
        Animation<TextureRegion> animation = new Animation<>(EnemyExhaustArt.ANIMATED_FRAME_DURATION, split[0]);
        animation.setPlayMode(Animation.PlayMode.LOOP);
        return animation;
    }

    void disposePage() { tankPreview.dispose(); pickupArt.dispose(); pickupShapes.dispose(); for (Texture texture : ownedTextures) texture.dispose(); }

    private final class NavButton extends Actor {
        private final String text;
        private final BooleanSupplier selected, enabled;
        private boolean hover, pressed;

        NavButton(String text, BooleanSupplier selected, BooleanSupplier enabled, Runnable action) {
            this.text = text; this.selected = selected; this.enabled = enabled;
            setTouchable(Touchable.enabled);
            addListener(new ClickListener() {
                @Override public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) { hover = true; }
                @Override public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) { hover = pressed = false; }
                @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    if (!NavButton.this.enabled.getAsBoolean()) return false;
                    pressed = super.touchDown(event, x, y, pointer, button); return pressed;
                }
                @Override public void touchUp(InputEvent event, float x, float y, int pointer, int button) { pressed = false; super.touchUp(event, x, y, pointer, button); }
                @Override public void clicked(InputEvent event, float x, float y) { if (NavButton.this.enabled.getAsBoolean()) action.run(); }
            });
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            boolean active = selected.getAsBoolean(), available = enabled.getAsBoolean();
            float alpha = available ? parentAlpha : parentAlpha * .36f;
            batch.setColor(.012f, pressed ? .08f : .055f, pressed ? .14f : .19f, .94f * alpha);
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), getHeight());
            batch.setColor(.16f, .8f, 1f, (active ? 1f : hover && available ? .78f : .34f) * alpha);
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), active ? 3f : 2f);
            if (active) batch.draw(hub.pixelTexture(), getX(), getY() + getHeight() - 2f, getWidth(), 2f);
            hub.hudSmallFont().setColor(available ? Color.WHITE : MUTED);
            hub.hudSmallFont().draw(batch, text, getX(), getY() + 27f, getWidth(), Align.center, false);
            batch.setColor(Color.WHITE);
        }
    }

    private final class EntryButton extends Actor {
        private final Entry entry;
        private boolean hover, pressed;

        EntryButton(Entry entry) {
            this.entry = entry; setTouchable(Touchable.enabled);
            addListener(new ClickListener() {
                @Override public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) { hover = true; }
                @Override public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) { hover = pressed = false; }
                @Override public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) { pressed = super.touchDown(event, x, y, pointer, button); return pressed; }
                @Override public void touchUp(InputEvent event, float x, float y, int pointer, int button) { pressed = false; super.touchUp(event, x, y, pointer, button); }
                @Override public void clicked(InputEvent event, float x, float y) { select(entry); }
            });
        }

        @Override public void draw(Batch batch, float parentAlpha) {
            boolean active = selectedEntry == entry;
            batch.setColor(.012f, pressed ? .09f : .055f, pressed ? .15f : .18f, .94f * parentAlpha);
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), getHeight());
            batch.setColor(entry.accent.r, entry.accent.g, entry.accent.b, (active ? 1f : hover ? .74f : .34f) * parentAlpha);
            batch.draw(hub.pixelTexture(), getX(), getY(), active ? 4f : 2f, getHeight());
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), active ? 3f : 1f);
            hub.hudSmallFont().setColor(Color.WHITE);
            hub.hudSmallFont().draw(batch, entry.name, getX() + 10f, getY() + 42f, getWidth() - 20f, Align.center, false);
            hub.hudSmallFont().setColor(entry.accent);
            hub.hudSmallFont().draw(batch, entry.tag, getX() + 10f, getY() + 19f, getWidth() - 20f, Align.center, false);
            batch.setColor(Color.WHITE);
        }
    }

    private class PanelSurface extends Actor {
        PanelSurface(float x, float y, float width, float height) { setBounds(x, y, width, height); setTouchable(Touchable.disabled); }
        @Override public void draw(Batch batch, float parentAlpha) {
            batch.setColor(.008f, .035f, .08f, .91f * parentAlpha);
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), getHeight());
            batch.setColor(.1f, .68f, 1f, .48f * parentAlpha);
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), 2f);
            batch.draw(hub.pixelTexture(), getX(), getY() + getHeight() - 2f, getWidth(), 2f);
            batch.setColor(Color.WHITE);
        }
    }

    private final class DetailSurface extends Actor {
        DetailSurface() { setTouchable(Touchable.disabled); }
        @Override public void draw(Batch batch, float parentAlpha) {
            batch.setColor(.008f, .035f, .08f, .95f * parentAlpha);
            batch.draw(hub.pixelTexture(), getX(), getY(), getWidth(), getHeight());
            if (selectedEntry == null) return;
            batch.setColor(selectedEntry.accent.r, selectedEntry.accent.g, selectedEntry.accent.b, .75f * parentAlpha);
            batch.draw(hub.pixelTexture(), getX(), getY() + getHeight() - 3f, getWidth(), 3f);
            batch.draw(hub.pixelTexture(), getX(), getY(), 3f, getHeight());
            drawIcon(batch, selectedEntry, parentAlpha);
            batch.setColor(Color.WHITE);
        }

        private void drawIcon(Batch batch, Entry entry, float alpha) {
            float pulse = 1f + .045f * (float)Math.sin(previewTime * 4f);
            float centerX = getX() + 80f, centerY = getY() + 126f;
            PickupType pickupType = pickupType(entry.icon);
            if (pickupType != null) {
                drawPickupPreview(batch, pickupPreviews.get(pickupType), centerX, centerY);
                return;
            }
            if ("TANK".equals(entry.icon) && batch instanceof SpriteBatch) {
                batch.setColor(1f, 1f, 1f, alpha);
                tankPreview.draw(batch, centerX, centerY, 132f, (TankShield)null, previewTime);
                return;
            }
            TextureRegion region = iconRegion(entry.icon);
            if (region != null) {
                float width = "COMMANDER".equals(entry.icon) ? 140f
                    : "HATCHLING".equals(entry.icon) ? 72f : 104f;
                float height = "COMMANDER".equals(entry.icon) ? 120f : width;
                if (entry.sector > 1) {
                    BossCrest.draw(batch, hub.pixelTexture(), entry.sector, entry.accent, centerX, centerY, width, previewTime);
                    batch.setColor(entry.accent.r, entry.accent.g, entry.accent.b, alpha);
                }
                else batch.setColor(1f, 1f, 1f, alpha);
                batch.draw(region, centerX - width / 2f, centerY - height / 2f,
                    width / 2f, height / 2f, width, height, 1f, 1f, 0f);
                return;
            }
            float emblemSize = 68f * pulse;
            batch.setColor(entry.accent.r, entry.accent.g, entry.accent.b, .85f * alpha);
            batch.draw(hub.pixelTexture(), centerX - emblemSize / 2f, centerY - emblemSize / 2f, emblemSize, emblemSize);
            batch.setColor(.008f, .035f, .08f, alpha);
            batch.draw(hub.pixelTexture(), centerX - 20f * pulse, centerY - 20f * pulse, 40f * pulse, 40f * pulse);
            batch.setColor(entry.accent.r, entry.accent.g, entry.accent.b, alpha);
            batch.draw(hub.pixelTexture(), centerX - 7f * pulse, centerY - 7f * pulse, 14f * pulse, 14f * pulse);
        }

        private void drawPickupPreview(Batch batch, CombatPickup pickup, float x, float y) {
            pickup.x = x; pickup.y = y; pickup.age = previewTime;
            if (pickupArt.drawSprite(batch, pickup.type, x, y, previewTime)) return;
            batch.end();
            pickupShapes.setProjectionMatrix(batch.getProjectionMatrix());
            pickupShapes.setTransformMatrix(batch.getTransformMatrix());
            pickupArt.drawProceduralPass(pickupShapes, java.util.Collections.singletonList(pickup));
            batch.begin();
            batch.setColor(Color.WHITE);
        }

        private PickupType pickupType(String icon) {
            if ("PICKUP_XP".equals(icon)) return PickupType.XP;
            if ("PICKUP_RUN_COIN".equals(icon)) return PickupType.RUN_COIN;
            if ("PICKUP_HEART".equals(icon)) return PickupType.HEART;
            if ("PICKUP_SHIELD".equals(icon)) return PickupType.SHIELD;
            if ("PICKUP_RAPID_FIRE".equals(icon)) return PickupType.RAPID_FIRE;
            if ("PICKUP_DAMAGE_BOOST".equals(icon)) return PickupType.DAMAGE_BOOST;
            if ("PICKUP_ABILITY_CHARGE".equals(icon)) return PickupType.ABILITY_CHARGE;
            if ("PICKUP_EMP".equals(icon)) return PickupType.EMP;
            return null;
        }

        private TextureRegion iconRegion(String icon) {
            if ("SCOUT".equals(icon) || "HATCHLING".equals(icon)) return scoutAnimation.getKeyFrame(previewTime);
            if ("GUNNER".equals(icon)) return gunnerAnimation.getKeyFrame(previewTime);
            if ("COMMANDER".equals(icon)) return commanderAnimation.getKeyFrame(previewTime);
            return null;
        }
    }

    private static final class Entry {
        final String name, tag, description, details, icon;
        final Color accent;
        final int sector;
        Entry(String name, String tag, String description, String details, Color accent, String icon, int sector) {
            this.sector = sector;
            this.name = name; this.tag = tag; this.description = description; this.details = details; this.accent = accent; this.icon = icon;
        }
    }
}
