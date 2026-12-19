/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.lionheart.scene;

import java.util.List;
import java.util.Objects;

import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.level.LevelCheckpoint;
import com.b3dgs.lionengine.level.LevelLayer;
import com.b3dgs.lionengine.level.ObjectLayer;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Movable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.actor.device.Checkpoint;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.actor.shooter.ShotField;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.sound.Tracks;
import com.b3dgs.lionheart.stage.BossLinks;
import com.b3dgs.lionheart.stage.StageFile;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The switch of a stage to its boss part in the same play (docs/reference/specs/bosses.md, "Start of the fight of boss
 * 1"; docs/game.md, "Display of the boss parts"): once a hero reached the boss point (a revive point of parameter
 * {@value Checkpoint#BOSS}) and is not in the air, the actors of the boss part are loaded, its music plays, the shots
 * stop following the scrolling, and its boss is created. The display of the stage stays whole. From then on:
 * <ul>
 * <li>the heroes are kept in the cage, put on its limit with no speed when out of it;</li>
 * <li>the wanted {@code heroY - screenY} of the cameras goes from 152 to 176, 1 pixel per step;</li>
 * <li>the earthquakes the boss asks for shake the cameras;</li>
 * <li>a restart after a death creates a new boss at its start, unless it is beaten;</li>
 * <li>its victory plays the jingle of the defeat, the objects no longer hurt (requirement P11), and once a hero is on
 * the ground the pose of the end lasts its steps, then the stage ends.</li>
 * </ul>
 * The values of the switch are in the type file of the boss of the set of the boss part, the kind that has
 * {@value #START}: its start (x, y in pixels from the top of the map), {@value #CAGE} (left x, right in tiles from the
 * right of the map), {@value #HERO_CENTER} (from, to) and {@value #HERO_LINE}, the line of the hero in the picture.
 *
 * <p>
 * A stage whose placement has revive points of parameter {@value Checkpoint#VOLCANO} switches in place, without a set
 * of its own (bosses.md, "Boss 4"): at the first of them a hero touches, or when its boss is created, once; the music
 * of the boss plays, the burning stones go silent ({@link BossPart#isStarted()}), and there is no cage. Its boss is an
 * object of the stage, created again by the spawn after a death. The hero line is the {@value #HERO_LINE} of the kind
 * of the stage that has one.
 *
 * <p>
 * A boss part whose set has no kind with {@value #START} has a map of its own, played in place of the map of the stage
 * in the same play, without a load picture (the airship of 5_e, the metal dragon of 6_e; game-loop.md, "Boss sets";
 * bosses.md, "Metal dragon and airship"): its level and its placement replace those of the stage
 * ({@link StageLevel#switchMap(ResourceKey)}), every actor is removed, the screen goes to {@code screenX mod 16} plus
 * {@value #SCREEN}, the hero is moved by the same columns and keeps his height over the bottom of the map, the forced
 * scrolling takes the speed {@value #FORCE}. Its values are in the type file of a kind of its set that has
 * {@value #CAGE}; without one, those of the switch without a load ({@link #OWN_CAGE_RIGHT}, {@link #OWN_FORCE},
 * {@link #OWN_SCREEN}, {@link #OWN_CENTER}). A restart goes to the start of the level of the boss part, at the height
 * of the feet of the hero at the switch (requirement B3).
 *
 * <p>
 * A secret stage (a link {@link com.b3dgs.lionheart.stage.LinkKind#RETURN}, {@link BossLinks#getReturn}) ends when the
 * amulet is picked up: its jingle, no object hurts any more, and once a hero stands the pose of {@value #AMULET_POSE}
 * steps, then the stage ends as after a boss (objects-common.md, "Type 60: amulet"; game-loop.md, "End of a stage").
 */
final class BossSwitch
{
    /** Slot of the rules of the boss part: after the stage rules, before the cameras. */
    static final int SLOT = Slots.STAGE + 100;
    /** Slot of the protection of the heroes after the victory: before the fight. */
    static final int PROTECTION_SLOT = Slots.FIGHT - 1;
    /** Name of the value of the type file of the boss: its start. */
    static final String START = "start";
    /** Name of the value of the type file of the boss: the cage. */
    static final String CAGE = "cage";
    /** Name of the value of the type file of the boss: the centre of the hero in the view. */
    static final String HERO_CENTER = "heroCenter";
    /** Name of the value of the type file of the boss: the line of the hero in the picture of the boss part. */
    static final String HERO_LINE = "heroLine";
    /** Name of the value of the type file of a boss part with its own map: the speed of the forced scrolling, 16.16. */
    static final String FORCE = "force";
    /** Name of the value of the type file of a boss part with its own map: the columns added to the screen. */
    static final String SCREEN = "screen";
    /** Right of the cage of the switch without a load, tiles from the right of the map (game-loop.md, "Boss sets"). */
    static final int OWN_CAGE_RIGHT = 3;
    /** Speed of the forced scrolling of the switch without a load, 16.16 pixels by step: 0.5 (game-loop.md). */
    static final int OWN_FORCE = 0x8000;
    /** Columns added to {@code screenX mod 16} by the switch without a load (bosses.md, "Metal dragon and airship"). */
    static final int OWN_SCREEN = 16;
    /** Final {@code heroY - screenY} of the switch without a load (camera-display.md, "176": 1_e and 5_e). */
    static final int OWN_CENTER = 176;
    /** Columns of a tile, for the screen of a switch: {@code screenX mod 16}. */
    private static final int TILE = 16;
    /** No hero line of the boss part: the one of the stage. */
    static final int NO_LINE = -1;
    /** Pose of the end after the amulet, steps (objects-common.md, "Type 60: amulet", 3). */
    static final int AMULET_POSE = 350;
    /** The pair of values of a point. */
    private static final int PAIR = 2;
    /** Start of the name of a checkpoint of a level, before its record. */
    private static final String CHECKPOINT = "checkpoint-";

    /**
     * Get the story of a start, for its boss parts.
     * 
     * @param resources The resources of the game.
     * @param start How the stage starts.
     * @return The story, {@code null} if its file does not exist.
     */
    private static StoryFile getStory(Resources resources, StageStart start)
    {
        return resources.exists(start.resolveStory()) ? StoryFile.load(resources, start.resolveStory()) : null;
    }

    /**
     * Get the stage a play loads: the stage of the start, or the stage a boss part played alone comes from
     * ({@link BossLinks}).
     * 
     * @param resources The resources of the game.
     * @param start How the stage starts.
     * @return The stage file loaded.
     */
    static ResourceKey getPlayed(Resources resources, StageStart start)
    {
        final StoryFile story = getStory(resources, start);
        final ResourceKey host = story == null ? null : BossLinks.getHost(story, start.stage());
        return host != null ? host : start.stage();
    }

    /**
     * Get the order of the checkpoint of the boss point of a stage: the checkpoint of the level named after the record
     * of parameter {@value Checkpoint#BOSS} ({@code checkpoint-<record>}). A boss part played alone starts there.
     * 
     * @param resources The resources of the game.
     * @param stage The stage.
     * @return The order, {@link LevelProgress#NO_ORDER} for none.
     */
    private static int getBossPointOrder(Resources resources, StageLevel stage)
    {
        int order = LevelProgress.NO_ORDER;
        if (resources.exists(stage.getPlacement()))
        {
            for (final Placed placed : PlacementFile.load(resources, stage.getPlacement()).records())
            {
                if (isBossPoint(placed))
                {
                    order = findOrder(stage, CHECKPOINT + placed.getRecord());
                }
            }
        }
        return order;
    }

    /**
     * Tell if a record is the boss point.
     * 
     * @param placed The record.
     * @return {@code true} for a parameter 1 of {@value Checkpoint#BOSS}.
     */
    private static boolean isBossPoint(Placed placed)
    {
        return isPoint(placed, Checkpoint.BOSS);
    }

    /**
     * Tell if a record is a revive point of a parameter.
     * 
     * @param placed The record.
     * @param value The parameter 1.
     * @return {@code true} if the record has it.
     */
    private static boolean isPoint(Placed placed, int value)
    {
        return placed.getParamCount() > 0 && placed.getParam(1) == value;
    }

    /**
     * Tell if a stage switches to its boss part in place: its placement has a revive point of parameter
     * {@value Checkpoint#VOLCANO}.
     * 
     * @param resources The resources of the game.
     * @param stage The stage.
     * @return {@code true} if it has one.
     */
    private static boolean hasVolcanoPoint(Resources resources, StageLevel stage)
    {
        if (resources.exists(stage.getPlacement()))
        {
            for (final Placed placed : PlacementFile.load(resources, stage.getPlacement()).records())
            {
                if (isPoint(placed, Checkpoint.VOLCANO))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Find the line of the hero of a boss part switched in place: the {@value #HERO_LINE} of a kind of its set.
     * 
     * @param set The set of the stage.
     * @return The line, {@link #NO_LINE} for none.
     */
    private static int findHeroLine(ActorSet set)
    {
        int line = NO_LINE;
        for (final ActorKind kind : set.getEnemies().values())
        {
            line = Math.max(line, kind.getInt(HERO_LINE, NO_LINE));
        }
        return line;
    }

    /**
     * Find the order of a checkpoint of the level by its name.
     * 
     * @param stage The stage.
     * @param name The name of the checkpoint.
     * @return The order, {@link LevelProgress#NO_ORDER} for none.
     */
    private static int findOrder(StageLevel stage, String name)
    {
        int order = LevelProgress.NO_ORDER;
        for (final LevelLayer layer : stage.getLevel().layers())
        {
            if (layer instanceof final ObjectLayer objects)
            {
                order = findOrder(objects, name, order);
            }
        }
        return order;
    }

    /**
     * Find the order of a checkpoint of a layer by its name.
     * 
     * @param objects The layer of objects.
     * @param name The name of the checkpoint.
     * @param order The order found so far.
     * @return The order of the last checkpoint of the name, else the order found so far.
     */
    private static int findOrder(ObjectLayer objects, String name, int order)
    {
        int found = order;
        for (final LevelCheckpoint checkpoint : objects.checkpoints())
        {
            if (checkpoint.name().equals(name))
            {
                found = checkpoint.order();
            }
        }
        return found;
    }

    /** The resources of the game. */
    private final Resources resources;
    /** The play. */
    private final Simulation simulation;
    /** The heroes. */
    private final Heroes heroes;
    /** The actors. */
    private final Actors actors;
    /** The cameras of the original of each player. */
    private final List<StageCamera> cameras;
    /** The stage file of the boss part, {@code null} for none. */
    private final ResourceKey bossPart;
    /** The farthest checkpoint at the start. */
    private final int startOrder;
    /** The stage played. */
    private final StageLevel stage;
    /** Width of the map, pixels. */
    private int mapWidth;
    /** Height of the map, pixels. */
    private int mapHeight;
    /** {@code true} once the map of the boss part is played. */
    private boolean ownMap;
    /** {@code true} when the views must jump to their cameras in this step, after the switch of the map. */
    private boolean snap;
    /** Speed of the forced scrolling of the boss part, 16.16 pixels by step. */
    private int force;
    /** Feet of the hero at the switch of the map, m, y upwards. */
    private double restartFeet;
    /** {@code true} if the stage switches to its boss part in place, at a point {@value Checkpoint#VOLCANO}. */
    private final boolean volcano;
    /** {@code true} for a secret stage, ended by the amulet. */
    private final boolean secret;
    /** The world of the boss part, for the jingle of its defeat. */
    private int world;
    /** {@code true} once the switch is done. */
    private boolean switched;
    /** The line of the hero in the picture of the boss part, {@link #NO_LINE} for the one of the stage. */
    private int heroLine = NO_LINE;
    /** {@code true} once the amulet is picked up, until the rules take it. */
    private boolean amulet;
    /** Length of the pose of the end asked for ({@code happyRequest}), -1 before. */
    private int request = -1;
    /** The file of the boss part, read at the switch. */
    private StageFile file;
    /** The kind of the boss. */
    private ActorKind boss;
    /** The music of the boss part. */
    private Track music;
    /** Left of the cage, {@code heroX}, pixels. */
    private int cageLeft;
    /** Right of the cage, {@code heroX}, pixels. */
    private int cageRight;
    /** Wanted {@code heroY - screenY}. */
    private int heroCenter;
    /** Last {@code heroY - screenY}. */
    private int heroCenterEnd;
    /** Steps of the pose of the end left, -1 before it starts. */
    private int happy = -1;
    /** The stage ended by the victory. */
    private boolean ended;
    /** The jingle asked for and not yet played, {@code null} for none. */
    private Track song;

    /**
     * Create the switch of a play, so that the play depends on its contract and not on its construction.
     * 
     * @param resources The resources of the game.
     * @param start How the stage starts.
     * @param simulation The play.
     * @param heroes The heroes.
     * @param actors The actors.
     * @param cameras The cameras of the original of each player.
     * @param stage The stage loaded.
     * @return The switch.
     */
    static BossSwitch create(Resources resources,
                             StageStart start,
                             Simulation simulation,
                             Heroes heroes,
                             Actors actors,
                             List<StageCamera> cameras,
                             StageLevel stage)
    {
        return new BossSwitch(resources, start, simulation, heroes, actors, cameras, stage);
    }

    /**
     * Create the switch of a play.
     * 
     * @param resources The resources of the game.
     * @param start How the stage starts: a stage with a boss part, or a boss part alone, played in the stage it comes
     *            from from its boss point.
     * @param simulation The play.
     * @param heroes The heroes.
     * @param actors The actors.
     * @param cameras The cameras of the original of each player.
     * @param stage The stage loaded ({@link #getPlayed(Resources, StageStart)}).
     */
    BossSwitch(Resources resources,
               StageStart start,
               Simulation simulation,
               Heroes heroes,
               Actors actors,
               List<StageCamera> cameras,
               StageLevel stage)
    {
        super();

        this.resources = resources;
        this.simulation = simulation;
        this.heroes = heroes;
        this.actors = actors;
        this.cameras = cameras;
        this.stage = stage;
        mapWidth = stage.getWidthPixels();
        mapHeight = stage.getHeightPixels();
        final StoryFile story = getStory(resources, start);
        if (story != null && BossLinks.getHost(story, start.stage()) != null)
        {
            bossPart = start.stage();
            startOrder = getBossPointOrder(resources, stage);
        }
        else
        {
            bossPart = story == null ? null : BossLinks.getBossPart(story, start.stage());
            startOrder = start.checkpoint();
        }
        world = stage.getFile().rules().world();
        volcano = bossPart == null && hasVolcanoPoint(resources, stage);
        secret = story != null && BossLinks.getReturn(story, start.stage()) != null;
        if (bossPart != null || volcano || secret)
        {
            simulation.getWorld().addSystem(stepSeconds -> update(), SLOT);
            simulation.getWorld().addSystem(stepSeconds -> protect(), PROTECTION_SLOT);
        }
        if (secret)
        {
            simulation.getEvents().addListener(this::listen);
        }
    }

    /**
     * Listen to the events of a secret stage: the amulet picked up.
     * 
     * @param event The event.
     */
    private void listen(Event event)
    {
        if (event.getKind() == EventKind.PICKUP && event.getValue() == PickupRegistry.AMULET)
        {
            amulet = true;
        }
    }

    /**
     * Get the farthest checkpoint the play starts at: the boss point for a boss part alone, else the one of the start.
     * 
     * @return The order, {@link LevelProgress#NO_ORDER} for the start of the stage.
     */
    int getStartOrder()
    {
        return startOrder;
    }

    /**
     * Get the stage file of the boss part.
     * 
     * @return The key, {@code null} for none.
     */
    ResourceKey getBossPart()
    {
        return bossPart;
    }

    /**
     * Tell if the switch is done.
     * 
     * @return {@code true} in the boss part.
     */
    boolean isSwitched()
    {
        return switched;
    }

    /**
     * Tell if the stage switches to its boss part in place.
     * 
     * @return {@code true} for a point {@value Checkpoint#VOLCANO}.
     */
    boolean isVolcano()
    {
        return volcano;
    }

    /**
     * Get the line of the hero in the picture: the {@value #HERO_LINE} of the boss part once switched.
     * 
     * @param stageLine The line of the stage.
     * @return The line of the boss part after the switch, else the line of the stage.
     */
    int getHeroLine(int stageLine)
    {
        return switched && heroLine != NO_LINE ? heroLine : stageLine;
    }

    /**
     * Tell if the map of the boss part is played: a restart goes to its start (requirement B3).
     * 
     * @return {@code true} after the switch to a boss part with a map of its own.
     */
    boolean hasOwnMap()
    {
        return ownMap;
    }

    /**
     * Get the left of the cage.
     * 
     * @return The least {@code heroX}, pixels.
     */
    int getCageLeft()
    {
        return cageLeft;
    }

    /**
     * Get the right of the cage.
     * 
     * @return The greatest {@code heroX}, pixels.
     */
    int getCageRight()
    {
        return cageRight;
    }

    /**
     * Get the feet of the hero at a restart in the map of the boss part: his feet at the switch.
     * 
     * @return The feet, m, y upwards.
     */
    double getRestartFeet()
    {
        return restartFeet;
    }

    /**
     * Get the speed of the forced scrolling.
     * 
     * @param stageForce The speed of the stage, 16.16 pixels by step.
     * @return The speed of the boss part once its map is played, else the speed of the stage.
     */
    int getForce(int stageForce)
    {
        return ownMap ? force : stageForce;
    }

    /**
     * Tell, once, if the views must jump to their cameras in this step: the step of the switch of the map, which is
     * not drawn between the two maps (camera-display.md, "Display between steps", 2).
     * 
     * @return {@code true} in the step of the switch of the map.
     */
    boolean takeSnap()
    {
        final boolean taken = snap;
        snap = false;
        return taken;
    }

    /**
     * Get the kind of the boss.
     * 
     * @return The kind, {@code null} before the switch.
     */
    ActorKind getBoss()
    {
        return boss;
    }

    /**
     * Tell if the stage ended by the victory over the boss and the pose of the end.
     * 
     * @return {@code true} once ended.
     */
    boolean isEnded()
    {
        return ended;
    }

    /**
     * Take the music to play since the last call: the music of the boss part at the switch, the jingle of the
     * defeat at the victory.
     * 
     * @return The track, {@code null} for none.
     */
    Track takeSong()
    {
        final Track taken = song;
        song = null;
        return taken;
    }

    /**
     * Get the music of the boss part.
     * 
     * @return The music, {@code null} before the switch.
     */
    Track getMusic()
    {
        return music;
    }

    /**
     * Run the rules of the boss part in a step.
     */
    private void update()
    {
        if (!switched)
        {
            trySwitch();
        }
        if (switched)
        {
            stepPart();
        }
        if (amulet && request < 0)
        {
            request = AMULET_POSE;
            song = Tracks.amulet();
        }
        amulet = false;
        if (request >= 0)
        {
            end();
        }
    }

    /**
     * Switch when its point is reached: the boss point with a hero on the ground, or in place a point
     * {@value Checkpoint#VOLCANO} or the boss created.
     */
    private void trySwitch()
    {
        if (bossPart != null)
        {
            if (isPointReached(Checkpoint.BOSS) && isHeroOnGround())
            {
                startPart();
            }
        }
        else if (volcano && (isPointReached(Checkpoint.VOLCANO) || actors.exists(BossPart.get(actors).getBoss())))
        {
            startVolcano();
        }
    }

    /**
     * Run the boss part: the cage, the centre of the hero, the earthquakes, the jingle and the end at the victory.
     */
    private void stepPart()
    {
        cage();
        if (heroCenter < heroCenterEnd)
        {
            heroCenter++;
        }
        final BossPart part = BossPart.get(actors);
        final boolean quake = part.takeEarthquake();
        for (final StageCamera camera : cameras)
        {
            camera.setHeroCenter(heroCenter);
            if (quake)
            {
                camera.startEarthquake();
            }
        }
        if (part.takeDefeatSong())
        {
            song = Tracks.bossDefeat(world);
        }
        if (part.isVictory() && request < 0)
        {
            request = part.getHappy();
        }
    }

    /**
     * Tell if a hero reached a revive point of a parameter.
     * 
     * @param value The parameter 1 of the point.
     * @return {@code true} if reached.
     */
    private boolean isPointReached(int value)
    {
        for (final Placed placed : Checkpoint.getReached(actors))
        {
            if (isPoint(placed, value))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell if a hero stands: the switch waits while they are all in the air (9410-9411).
     * 
     * @return {@code true} if one is on the ground.
     */
    private boolean isHeroOnGround()
    {
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long id = simulation.getHero(player);
            if (id != World.NO_OBJECT && !heroes.get(id).isInAir() && !heroes.get(id).isDying())
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Switch to the boss part: its actors, its music, the shots of a boss stage, the cage, and its boss; or its map
     * when its set has no boss to create ({@link #startMap(ActorSet)}).
     */
    void startPart()
    {
        file = StageFile.load(resources, bossPart);
        final ActorCatalog catalog = new ActorCatalog();
        final ActorSet set = ActorSet.load(resources,
                                           StageActors.existing(resources, file.actors()),
                                           StageActors.existing(resources, file.objects()),
                                           catalog::getFactory);
        boss = findBoss(set);
        if (boss == null)
        {
            startMap(set);
            return;
        }
        BossPart.get(actors).start(set, mapHeight);
        ShotField.get(actors).setBoss(true);
        final int[] cage = boss.getInts(CAGE);
        cageLeft = cage.length == PAIR ? cage[0] : 0;
        cageRight = cage.length == PAIR ? mapWidth - cage[1] * Scale.TILE_PIXELS : mapWidth;
        final int[] center = boss.getInts(HERO_CENTER);
        heroCenter = center.length == PAIR ? center[0] : StageCamera.HERO_CENTER;
        heroCenterEnd = center.length == PAIR ? center[1] : StageCamera.HERO_CENTER;
        music = PlaySetup.getMusic(file);
        song = music;
        world = file.rules().world();
        heroLine = boss.getInt(HERO_LINE, NO_LINE);
        switched = true;
        createBoss();
    }

    /**
     * Switch to the map of a boss part in place (game-loop.md, "Boss sets"; bosses.md, "Metal dragon and airship"):
     * its level and its placement, every actor removed, the screen at {@code screenX mod 16} plus its columns, each
     * hero moved by the same columns at the same height over the bottom of the map, the cage, the forced scrolling and
     * the centre of the hero of the boss part. The music goes on when it is the one of the stage.
     * 
     * @param set The kinds of the boss part.
     */
    private void startMap(ActorSet set)
    {
        final int oldHeight = mapHeight;
        stage.switchMap(bossPart);
        mapWidth = stage.getWidthPixels();
        mapHeight = stage.getHeightPixels();
        placePart(set);
        final ActorKind values = findValues(set);
        setCage(getInts(values, CAGE));
        force = values == null ? OWN_FORCE : values.getInt(FORCE, OWN_FORCE);
        ShotField.get(actors).setForceX(force);
        ShotField.get(actors).setBoss(true);
        setCenter(getInts(values, HERO_CENTER));
        final int screen = values == null ? OWN_SCREEN : values.getInt(SCREEN, OWN_SCREEN);
        for (int player = 0; player < cameras.size(); player++)
        {
            move(player, screen, mapHeight - oldHeight);
        }
        startFlight(set);
        music = PlaySetup.getMusic(file);
        song = Objects.equals(music, PlaySetup.getMusic(stage.getFile())) ? null : music;
        world = file.rules().world();
        heroLine = file.rules().heroLine();
        ownMap = true;
        snap = true;
        switched = true;
    }

    /**
     * Set the cage of a boss part with its own map.
     * 
     * @param cage The left and the right of the cage, tiles from the left and from the right of the map; else
     *            {@value Scale#TILE_PIXELS} pixels and {@value #OWN_CAGE_RIGHT} tiles.
     */
    private void setCage(int[] cage)
    {
        final boolean given = cage.length == PAIR;
        cageLeft = given ? cage[0] * Scale.TILE_PIXELS : Scale.TILE_PIXELS;
        cageRight = mapWidth - (given ? cage[1] : OWN_CAGE_RIGHT) * Scale.TILE_PIXELS;
    }

    /**
     * Set the centre of the hero of a boss part with its own map.
     * 
     * @param center The first and the last {@code heroY - screenY}; else the present one, then {@value #OWN_CENTER}.
     */
    private void setCenter(int[] center)
    {
        final boolean given = center.length == PAIR;
        final int present = cameras.isEmpty() ? OWN_CENTER : cameras.get(0).getHeroCenter();
        heroCenter = given ? center[0] : present;
        heroCenterEnd = given ? center[1] : OWN_CENTER;
    }

    /**
     * Give the actors the boss part: every actor removed, its records when its set is the one of the stage, its set,
     * the values of its stage.
     * 
     * @param set The kinds of the boss part.
     */
    private void placePart(ActorSet set)
    {
        actors.getSpawn().restart(true);
        final boolean records = file.actors().equals(stage.getFile().actors())
                                && resources.exists(stage.getPlacement());
        actors.getSpawn().setPlacement(records ? PlacementFile.load(resources, stage.getPlacement()) : empty());
        BossPart.get(actors).start(set, mapHeight);
        StageActors.setStageValues(actors, stage);
    }

    /**
     * Get the values of a name of a kind.
     * 
     * @param kind The kind, {@code null} for none.
     * @param name The name of the values.
     * @return The values, empty for none.
     */
    private static int[] getInts(ActorKind kind, String name)
    {
        return kind == null ? new int[0] : kind.getInts(name);
    }

    /**
     * Move the camera and the hero of a player to the map of the boss part: the screen at {@code screenX mod 16} plus
     * its columns, the hero by the same columns, his height over the bottom of the map kept, so that the new tiles
     * fall on the old ones.
     * 
     * @param player The player.
     * @param screen The columns added to {@code screenX mod 16}.
     * @param lines The lines added to the map, at its top.
     */
    private void move(int player, int screen, int lines)
    {
        final StageCamera camera = cameras.get(player);
        final int oldX = camera.getScreenX();
        final int newX = Math.floorMod(oldX, TILE) + screen;
        camera.setMap(mapWidth, mapHeight);
        camera.setForced(camera.isForced(), force);
        camera.start(newX, camera.getScreenY() + lines);
        final long id = simulation.getHero(player);
        if (id != World.NO_OBJECT && simulation.getWorld().isAlive(id))
        {
            final Transformable place = simulation.getTransformables().get(id);
            final double x = place.getX() - Scale.toMeters(oldX - newX);
            place.setPosition(x, place.getY());
            place.setPreviousPosition(x, place.getY());
            restartFeet = place.getY() - place.getHeight() / 2.0;
        }
    }

    /**
     * Start the flight of a boss part whose set has the dragon of the hero (objects-castle-flight.md, "82 Flugdrache":
     * created once by the switch to 6_e): the saddle decides if he flies, and each hero gets a new dragon.
     * 
     * @param set The kinds of the boss part.
     */
    private void startFlight(ActorSet set)
    {
        if (Mount.findKind(set) != null)
        {
            heroes.setFlight(true, true);
            for (int player = 0; player < simulation.getPlayerCount(); player++)
            {
                final long id = simulation.getHero(player);
                if (id != World.NO_OBJECT && simulation.getWorld().isAlive(id))
                {
                    Mount.create(actors, id);
                }
            }
        }
    }

    /**
     * Get a placement without records.
     * 
     * @return The placement, over the map played.
     */
    private PlacementFile empty()
    {
        return new PlacementFile(0.0, 0.0, Scale.toMeters(mapWidth), Scale.toMeters(mapHeight), List.of());
    }

    /**
     * Find the kind that holds the values of the switch of a boss part with a map of its own: the first with a
     * {@value #CAGE}.
     * 
     * @param set The kinds of the boss part.
     * @return The kind, {@code null} for none.
     */
    private static ActorKind findValues(ActorSet set)
    {
        for (final ActorKind kind : set.getEnemies().values())
        {
            if (kind.getInts(CAGE).length == PAIR)
            {
                return kind;
            }
        }
        return null;
    }

    /**
     * Switch to the boss part in place, once: the actors of the stage are those of the boss part, its music plays,
     * there is no cage (bosses.md, "Boss 4").
     */
    void startVolcano()
    {
        BossPart.get(actors).start(actors.getSet(), mapHeight);
        cageLeft = 0;
        cageRight = mapWidth;
        heroCenter = StageCamera.HERO_CENTER;
        heroCenterEnd = StageCamera.HERO_CENTER;
        music = Tracks.boss4();
        song = music;
        heroLine = findHeroLine(actors.getSet());
        switched = true;
    }

    /**
     * Find the boss of a set: the kind with a {@value #START}.
     * 
     * @param set The set of the boss part.
     * @return The kind, {@code null} for none.
     */
    private static ActorKind findBoss(ActorSet set)
    {
        for (final ActorKind kind : set.getEnemies().values())
        {
            if (kind.getInts(START).length == PAIR && kind.getFactory().isAvailable())
            {
                return kind;
            }
        }
        return null;
    }

    /**
     * Create the boss at its start, with the hit points kept.
     */
    private void createBoss()
    {
        final int[] start = boss.getInts(START);
        if (start.length != PAIR)
        {
            return;
        }
        final double x = Scale.toMeters(start[0]);
        final double top = Scale.toMetersY(start[1], mapHeight);
        final Placed placed = new Placed(Placed.NO_RECORD,
                                         Placed.NO_TYPE,
                                         boss.getType(),
                                         new PlacedArea(x, top, 0.0, 0.0),
                                         Placed.NO_RECORD,
                                         0,
                                         Placed.LARGE_WINDOW,
                                         new int[0]);
        actors.create(boss, placed, x, top, Actors.CREATED_DELAY, false);
    }

    /**
     * Start the boss part again after a death: a new boss, unless it is beaten (bosses.md, "The hero dies"); the boss
     * of a map of its own is one of its records, created again by the spawn.
     */
    void restart()
    {
        if (boss != null && !BossPart.get(actors).isVictory())
        {
            createBoss();
        }
    }

    /**
     * Keep each hero in the cage, limits included: out of it, on the limit with no horizontal speed (26916-26925).
     */
    private void cage()
    {
        final double left = Scale.toMeters((double) cageLeft + StageLevel.HERO_MIDDLE);
        final double right = Scale.toMeters((double) cageRight + StageLevel.HERO_MIDDLE);
        for (int player = 0; player < simulation.getPlayerCount(); player++)
        {
            final long id = simulation.getHero(player);
            if (id != World.NO_OBJECT && simulation.getWorld().isAlive(id))
            {
                final Transformable place = simulation.getTransformables().get(id);
                final double x = Math.clamp(place.getX(), left, right);
                if (Double.compare(x, place.getX()) != 0)
                {
                    place.setPosition(x, place.getY());
                    final Movable movable = simulation.getMovables().get(id);
                    movable.setVelocity(0.0, movable.getVelocityY());
                    final Hero hero = heroes.get(id);
                    hero.setSpeed(0.0, hero.getSpeedY());
                }
            }
        }
    }

    /**
     * Count the pose of the end once a hero stands after the victory or the amulet, then end the stage (game-loop.md,
     * "End of a stage").
     */
    private void end()
    {
        if (happy < 0)
        {
            for (int player = 0; player < simulation.getPlayerCount() && happy < 0; player++)
            {
                final long id = simulation.getHero(player);
                final Hero hero = id == World.NO_OBJECT ? null : heroes.get(id);
                if (hero != null && !hero.isInAir() && hero.getLanded() == 0 && !hero.isDying())
                {
                    happy = request;
                }
            }
        }
        if (happy > 0)
        {
            happy--;
            ended = happy == 0;
        }
    }

    /**
     * After the victory or the amulet, no object hurts the heroes (requirement P11; 28312-28316).
     */
    private void protect()
    {
        if (request >= 0)
        {
            for (int i = 0; i < actors.getCount(); i++)
            {
                final long id = actors.getOrdered(i);
                if (actors.exists(id))
                {
                    actors.get(id).clear(Actor.DAMAGING);
                }
            }
        }
    }
}
