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
import com.b3dgs.lionheart.actor.shooter.ShotField;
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
 * right of the map) and {@value #HERO_CENTER} (from, to).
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
        return placed.getParamCount() > 0 && placed.getParam(1) == Checkpoint.BOSS;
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
    /** Width of the map, pixels. */
    private final int mapWidth;
    /** Height of the map, pixels. */
    private final int mapHeight;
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
        if (bossPart != null)
        {
            simulation.getWorld().addSystem(stepSeconds -> update(), SLOT);
            simulation.getWorld().addSystem(stepSeconds -> protect(), PROTECTION_SLOT);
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
        return file != null;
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
        if (file == null)
        {
            if (isBossPointReached() && isHeroOnGround())
            {
                startPart();
            }
            return;
        }
        cage();
        if (heroCenter < heroCenterEnd)
        {
            heroCenter++;
        }
        final boolean quake = BossPart.get(actors).takeEarthquake();
        for (final StageCamera camera : cameras)
        {
            camera.setHeroCenter(heroCenter);
            if (quake)
            {
                camera.startEarthquake();
            }
        }
        final BossPart part = BossPart.get(actors);
        if (part.takeDefeatSong())
        {
            song = Tracks.bossDefeat(file.rules().world());
        }
        if (part.isVictory())
        {
            end(part);
        }
    }

    /**
     * Tell if a hero reached the boss point.
     * 
     * @return {@code true} if reached.
     */
    private boolean isBossPointReached()
    {
        for (final Placed placed : Checkpoint.getReached(actors))
        {
            if (isBossPoint(placed))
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
     * Switch to the boss part: its actors, its music, the shots of a boss stage, the cage, and its boss.
     * 
     * @throws IllegalStateException If the set of the boss part has no boss.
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
            throw new IllegalStateException("No boss in " + bossPart);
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
        createBoss();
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
     * Start the boss part again after a death: a new boss, unless it is beaten (bosses.md, "The hero dies").
     */
    void restart()
    {
        if (file != null && !BossPart.get(actors).isVictory())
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
     * Count the pose of the end once a hero stands after the victory, then end the stage (game-loop.md, "End of a
     * stage").
     * 
     * @param part The boss part.
     */
    private void end(BossPart part)
    {
        if (happy < 0)
        {
            for (int player = 0; player < simulation.getPlayerCount() && happy < 0; player++)
            {
                final long id = simulation.getHero(player);
                final Hero hero = id == World.NO_OBJECT ? null : heroes.get(id);
                if (hero != null && !hero.isInAir() && hero.getLanded() == 0 && !hero.isDying())
                {
                    happy = part.getHappy();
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
     * After the victory, no object hurts the heroes (requirement P11; 28312-28316).
     */
    private void protect()
    {
        if (file != null && BossPart.get(actors).isVictory())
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
