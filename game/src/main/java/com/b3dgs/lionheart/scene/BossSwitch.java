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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.ShotField;
import com.b3dgs.lionheart.actor.boss.BossPart;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.actor.device.Checkpoint;
import com.b3dgs.lionheart.actor.pickup.PickupRegistry;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.sound.Track;
import com.b3dgs.lionheart.stage.Arrivals;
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
 * <li>the cameras keep the left limit of the camera of the placement of the boss part (9136 in 1_e);</li>
 * <li>the wanted {@code heroY - screenY} of the cameras goes from 152 to 176, 1 pixel per step;</li>
 * <li>the earthquakes the boss asks for shake the cameras;</li>
 * <li>a restart after a death creates a new boss at its start, unless it is beaten;</li>
 * <li>its victory plays the jingle of the defeat, nothing hurts nor kills the heroes any more (requirement P11), and
 * once a hero is on the ground the pose of the end lasts its steps, then the stage ends.</li>
 * </ul>
 * The values of the switch are in the type file of the boss of the set of the boss part, the kind that has
 * {@value #START}: its start (x, y in pixels from the top of the map), {@value #CAGE} (left x, right in tiles from the
 * right of the map), {@value #HERO_CENTER} (from, to) and {@value #HERO_LINE}, the line of the hero in the picture,
 * and {@value #MEASURED_MAP}, the size of the map they are measured in.
 *
 * <p>
 * A stage whose placement has revive points of parameter {@value Checkpoint#IN_PLACE} switches in place, without a set
 * of its own (bosses.md, "Boss 4"): at the first of them a hero touches, or when its boss is created, once; the
 * {@code bossMusic} of the rules of the stage plays, the burning stones go silent ({@link BossPart#isStarted()}), and
 * there is no cage. Its boss is an object of the stage, created again by the spawn after a death. The hero line is the
 * {@value #HERO_LINE} of the kind of the stage that has one.
 *
 * <p>
 * A boss part whose set has no kind with {@value #START} has a map of its own, played in place of the map of the stage
 * in the same play, without a load picture (the airship of 5_e, the metal dragon of 6_e; game-loop.md, "Boss sets";
 * bosses.md, "Metal dragon and airship"): its level and its placement replace those of the stage
 * ({@link StageLevel#switchMap(ResourceKey)}), every actor is removed, the screen goes to {@code screenX mod 16} plus
 * {@value #SCREEN}, the hero is moved by the same columns and keeps his height over the bottom of the map, the forced
 * scrolling takes the speed {@value #FORCE}. Its values are in the type file of a kind of its set that has
 * {@value #CAGE} (the guard of 5_e, the dragon of 6_e), its records spawn from its own set. A restart goes to the start
 * of the level of the boss part, at the height of the feet of the hero at the switch (requirement B3).
 *
 * <p>
 * A stage whose own set has a boss with {@value #WHOLE_FIGHT} is the fight of that boss (7_2): it switches at its
 * first step, without a cage nor a music of its own, and the whole fight starts again after each death, every record
 * back ({@link #isWholeFight()}).
 *
 * <p>
 * A secret stage (a link {@link com.b3dgs.lionheart.stage.LinkKind#RETURN}, {@link BossLinks#getReturn}) ends when the
 * amulet is picked up: its jingle, no object hurts any more, and once a hero stands the pose of
 * {@value BossVictory#AMULET_POSE} steps, then the stage ends as after a boss (objects-common.md, "Type 60: amulet";
 * game-loop.md, "End of a stage").
 */
final class BossSwitch
{
    /** Slot of the rules of the boss part: after the stage rules, before the cameras. */
    static final int SLOT = Slots.STAGE + 100;
    /** Slot of the protection of the heroes from the victory: after the actors, before the contacts and the fight. */
    static final int PROTECTION_SLOT = Slots.HERO_CONTACTS - 1;
    /** Name of the value of the type file of the boss: its start. */
    static final String START = "start";
    /** Name of the value of the type file of the boss: the cage. */
    static final String CAGE = "cage";
    /** Name of the value of the type file of the boss: the centre of the hero in the view. */
    static final String HERO_CENTER = "heroCenter";
    /** Name of the value of the type file of the boss: the line of the hero in the picture of the boss part. */
    static final String HERO_LINE = "heroLine";
    /**
     * Name of the value of the type file of the boss: the width and the height, in pixels, of the map its places are
     * measured in. A map of another size has the same arena against its right and bottom sides (the swamp of the
     * beginner, docs/remake/beginner.md, "Boss of the swamp"), so the places move by the difference of the sizes.
     */
    static final String MEASURED_MAP = "map";
    /** Name of the value of the type file of a boss part with its own map: the speed of the forced scrolling, 16.16. */
    static final String FORCE = "force";
    /** Name of the value of the type file of a boss part with its own map: the columns added to the screen. */
    static final String SCREEN = "screen";
    /**
     * Name of the value of the type file of a boss of the set of a stage whose whole fight starts again at each start
     * and after each death (bosses.md, "The hero dies": boss 7).
     */
    static final String WHOLE_FIGHT = "wholeFight";
    /** No hero line of the boss part: the one of the stage. */
    static final int NO_LINE = -1;
    /** Way a fight starts: the boss part of another file. */
    private static final int PART = 1;
    /** Way a fight starts: a point of the stage. */
    private static final int IN_PLACE = 2;
    /** Way a fight starts: the whole stage. */
    private static final int WHOLE = 3;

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
        final StoryFile story = start.loadStory(resources);
        final ResourceKey host = story == null ? null : BossLinks.getHost(story, start.stage());
        return host != null ? host : start.stage();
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
    /** {@code true} once the map of the boss part is played. */
    private boolean ownMap;
    /** {@code true} when the views must jump to their cameras in this step, after the switch of the map. */
    private boolean snap;
    /** {@code true} from the start of a boss part in the map of the stage until the play looks out of the cage. */
    private boolean caged;
    /** {@code true} if the stage switches to its boss part in place, at a point {@value Checkpoint#IN_PLACE}. */
    private final boolean inPlace;
    /** {@code true} for a secret stage, ended by the amulet. */
    private final boolean secret;
    /** {@code true} if the stage is the fight of a boss of its own set, which starts again whole after a death. */
    private final boolean wholeFight;
    /** {@code true} once the switch is done. */
    private boolean switched;
    /** The file of the boss part, read at the switch. */
    private StageFile file;
    /** The kind of the boss. */
    private ActorKind boss;
    /** Shift of the places of the boss part in the map played, pixels ({@value #MEASURED_MAP}). */
    private int shiftX;
    /** Height of the map the places of the boss part are measured in, pixels ({@value #MEASURED_MAP}). */
    private int partHeight;
    /** The place of the boss part. */
    private final BossPlace zone;
    /** The end of the boss part. */
    private final BossVictory victory;
    /** The map of a boss part that has one of its own. */
    private final BossMap map;
    /** The wait for every hero at the point, {@code null} for a player alone. */
    private BossWait wait;
    /** The music of the boss part. */
    private Track music;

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
        zone = new BossPlace(stage.getWidthPixels(), stage.getHeightPixels());
        victory = new BossVictory(simulation, heroes, actors);
        map = new BossMap(resources, simulation, heroes, actors, cameras, stage, zone);
        final StoryFile story = start.loadStory(resources);
        if (story != null && BossLinks.getHost(story, start.stage()) != null)
        {
            bossPart = start.stage();
            startOrder = BossPoints.getBossPointOrder(stage);
        }
        else
        {
            bossPart = story == null ? null : BossLinks.getBossPart(story, start.stage());
            startOrder = start.checkpoint();
        }
        inPlace = bossPart == null && BossPoints.hasInPlacePoint(stage);
        secret = story != null && BossLinks.getReturn(story, start.stage()) != null;
        wholeFight = bossPart == null && !inPlace && BossPoints.hasWholeFight(actors.getSet());
        if (isActive())
        {
            simulation.getWorld().addSystem(stepSeconds -> update(), SLOT);
            simulation.getWorld().addSystem(stepSeconds -> victory.protect(switched), PROTECTION_SLOT);
        }
        if (secret)
        {
            simulation.getEvents().addListener(this::listen);
        }
    }

    /**
     * Wait for every hero at the point of the boss (docs/remake/coop.md, "Bosses"), for several players.
     * 
     * @param arrivals Who reached the point.
     */
    void await(Arrivals arrivals)
    {
        if (simulation.getPlayerCount() > 1 && (bossPart != null || inPlace))
        {
            wait = new BossWait(simulation,
                                heroes,
                                actors,
                                arrivals,
                                stage,
                                inPlace ? Checkpoint.IN_PLACE : Checkpoint.BOSS);
        }
    }

    /**
     * Get the height of the point where the heroes wait for each other.
     * 
     * @return The bottom of the lowest one, meters, y upwards, 0 when nobody waits.
     */
    double getPointLine()
    {
        return wait == null ? 0.0 : wait.getLine();
    }

    /**
     * Tell if the stage has rules of a boss part: a boss part, a switch in place, a secret stage, the whole fight of a
     * boss or an arena, won as after a boss ({@link #win(int)}).
     * 
     * @return {@code true} if its rules run at each step.
     */
    boolean isActive()
    {
        final boolean fight = bossPart != null || inPlace || wholeFight;
        return fight || secret || stage.getFile().arena() != null;
    }

    /**
     * Listen to the events of a secret stage: the amulet picked up, which protects the heroes at once.
     * 
     * @param event The event.
     */
    private void listen(Event event)
    {
        if (event.getKind() == EventKind.PICKUP && event.getValue() == PickupRegistry.AMULET)
        {
            victory.takeAmulet();
            victory.protect(switched);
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
     * Tell if a hero reached the point of the boss part, which starts once a hero is on the ground, or every one there:
     * the restart is at this point from now on, a continue included, since the boss would start as well far from it.
     * 
     * @return {@code true} once the point is reached.
     */
    boolean isReached()
    {
        return bossPart != null && isPointReached(Checkpoint.BOSS) || inPlace && isPointReached(Checkpoint.IN_PLACE);
    }

    /**
     * Tell if the stage is the fight of a boss of its own set, which starts again whole after a death: every record
     * comes back at a restart (bosses.md, "The hero dies": boss 7). A beaten boss does not come back (requirement P11).
     * 
     * @return {@code true} for such a stage before the victory.
     */
    boolean isWholeFight()
    {
        return wholeFight && victory.request < 0;
    }

    /**
     * Tell if the stage switches to its boss part in place.
     * 
     * @return {@code true} for a point {@value Checkpoint#IN_PLACE}.
     */
    boolean isInPlace()
    {
        return inPlace;
    }

    /**
     * Get the line of the hero in the picture: the {@value #HERO_LINE} of the boss part once switched.
     * 
     * @param stageLine The line of the stage.
     * @return The line of the boss part after the switch, else the line of the stage.
     */
    int getHeroLine(int stageLine)
    {
        return switched && zone.heroLine != NO_LINE ? zone.heroLine : stageLine;
    }

    /**
     * Get the stage file whose rules hold: the one of the boss part once switched to it, else the one of the stage,
     * also for a fight in its own map.
     * 
     * @return The stage file.
     */
    StageFile getFile()
    {
        return file == null ? stage.getFile() : file;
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
        return zone.cageLeft;
    }

    /**
     * Get the right of the cage.
     * 
     * @return The greatest {@code heroX}, pixels.
     */
    int getCageRight()
    {
        return zone.cageRight;
    }

    /**
     * Get the feet of the hero at a restart in the map of the boss part: his feet at the switch.
     * 
     * @return The feet, m, y upwards.
     */
    double getRestartFeet()
    {
        return map.getRestartFeet();
    }

    /**
     * Get the speed of the forced scrolling.
     * 
     * @param stageForce The speed of the stage, 16.16 pixels by step.
     * @return The speed of the boss part once its map is played, else the speed of the stage.
     */
    int getForce(int stageForce)
    {
        return ownMap ? zone.force : stageForce;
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
     * Take the start of a boss part in the map of the stage, which closes a cage around the heroes: one who went away
     * from its point meanwhile is out of it.
     * 
     * @return {@code true} once after the switch.
     */
    boolean takeCaged()
    {
        final boolean taken = caged;
        caged = false;
        return taken;
    }

    /**
     * Get how the boss part started, for the guest of a network game.
     * 
     * @return The way, 0 before it starts.
     */
    int getStarted()
    {
        final int started;
        if (!switched)
        {
            started = 0;
        }
        else if (bossPart != null)
        {
            started = PART;
        }
        else
        {
            started = inPlace ? IN_PLACE : WHOLE;
        }
        return started;
    }

    /**
     * Start the boss part as the host of a network game did, in a play that is never stepped. Its actors are those the
     * host shows, none of this play.
     * 
     * @param started The way ({@link #getStarted()}).
     */
    void showStarted(int started)
    {
        if (started == getStarted())
        {
            return;
        }
        if (started == PART && bossPart != null)
        {
            startPart();
        }
        else if (started == IN_PLACE && inPlace)
        {
            startInPlace();
        }
        else if (started == WHOLE && wholeFight)
        {
            startWholeFight();
        }
    }

    /**
     * Tell if the stage ended by the victory over the boss and the pose of the end.
     * 
     * @return {@code true} once ended.
     */
    boolean isEnded()
    {
        return victory.ended;
    }

    /**
     * Take the music to play since the last call: the music of the boss part at the switch, the jingle of the
     * defeat at the victory.
     * 
     * @return The track, {@code null} for none.
     */
    Track takeSong()
    {
        final Track taken = victory.song;
        victory.song = null;
        return taken;
    }

    /**
     * Win the stage without a boss, as after one: the jingle of the defeat of a boss, no object hurts any more, then
     * the pose of the end and the end of the stage (docs/remake/battle.md, "Victory").
     * 
     * @param pose The length of the pose of the end, steps.
     */
    void win(int pose)
    {
        if (victory.request < 0)
        {
            victory.request = pose;
            victory.song = getFile().rules().victoryMusic();
        }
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
            endWait();
            stepPart();
        }
        victory.step(getFile());
    }

    /**
     * Tell if the boss part may start, its point reached: a hero is on the ground, or every one of several was there.
     * 
     * @return {@code true} if it may.
     */
    private boolean isEverybodyThere()
    {
        return wait == null ? isHeroOnGround() : wait.step();
    }

    /**
     * Tell if the boss of a stage that switches in place may start: one of its points reached, or itself created; with
     * several heroes, once every one was there.
     * 
     * @return {@code true} if it may.
     */
    private boolean isPlaceReached()
    {
        final boolean reached = isPointReached(Checkpoint.IN_PLACE);
        return wait == null ? reached || actors.exists(BossPart.get(actors).getBoss()) : reached && wait.step();
    }

    /**
     * End the wait for every hero, once the boss part started.
     */
    private void endWait()
    {
        if (wait != null)
        {
            wait.end();
            wait = null;
        }
    }

    /**
     * Switch when its point is reached: the boss point with a hero on the ground, or in place a point
     * {@value Checkpoint#IN_PLACE} or the boss created; with several players, once they all reached it.
     */
    private void trySwitch()
    {
        if (bossPart != null)
        {
            if (isPointReached(Checkpoint.BOSS) && isEverybodyThere())
            {
                startPart();
            }
        }
        else if (inPlace && isPlaceReached())
        {
            startInPlace();
        }
        else if (wholeFight)
        {
            startWholeFight();
        }
    }

    /**
     * Run the boss part: the cage, the centre of the hero, the earthquakes, the jingle and the end at the victory.
     */
    private void stepPart()
    {
        zone.confine(simulation, heroes);
        if (zone.heroCenter < zone.heroCenterEnd)
        {
            zone.heroCenter++;
        }
        final BossPart part = BossPart.get(actors);
        final boolean quake = part.takeEarthquake();
        for (final StageCamera camera : cameras)
        {
            camera.setLeftLimit(zone.leftLimit);
            camera.setHeroCenter(zone.heroCenter);
            if (quake)
            {
                camera.startEarthquake();
            }
        }
        if (part.takeDefeatSong())
        {
            victory.song = getFile().rules().victoryMusic();
        }
        if (part.isVictory() && victory.request < 0)
        {
            victory.request = part.getHappy();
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
            if (BossPoints.isPoint(placed, value))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Tell if a hero stands: the switch waits while they are all in the air (bosses.md, "Start of the fight of boss
     * 1").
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
     * when its set has no boss to create ({@link BossMap}).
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
            map.enter(bossPart, file, set);
            music = PlaySetup.getMusic(file);
            victory.song = Objects.equals(music, PlaySetup.getMusic(stage.getFile())) ? null : music;
            ownMap = true;
            snap = true;
            switched = true;
            return;
        }
        measurePart();
        BossPart.get(actors).start(set, partHeight);
        actors.setSet(withExplosions(actors.getSet(), set));
        ShotField.get(actors).setBoss(true);
        final int[] cage = boss.getInts(CAGE);
        zone.cageLeft = cage.length == BossPlace.PAIR ? cage[0] + shiftX : 0;
        zone.cageRight = cage.length == BossPlace.PAIR ? zone.mapWidth - cage[1] * Scale.TILE_PIXELS : zone.mapWidth;
        zone.leftLimit = map.readLeftLimit(file);
        final int[] center = boss.getInts(HERO_CENTER);
        zone.heroCenter = center.length == BossPlace.PAIR ? center[0] : StageCamera.HERO_CENTER;
        zone.heroCenterEnd = center.length == BossPlace.PAIR ? center[1] : StageCamera.HERO_CENTER;
        music = PlaySetup.getMusic(file);
        victory.song = music;
        zone.heroLine = boss.getInt(HERO_LINE, NO_LINE);
        switched = true;
        caged = true;
        createBoss();
    }

    /**
     * Measure the shift of the places of the boss: those of its map, aligned on the bottom right corner of the map of
     * the stage.
     */
    private void measurePart()
    {
        final int[] measured = boss.getInts(MEASURED_MAP);
        final boolean given = measured.length == BossPlace.PAIR;
        shiftX = given ? zone.mapWidth - measured[0] : 0;
        partHeight = given ? measured[1] : zone.mapHeight;
    }

    /**
     * Get the kinds of the stage with the explosions of the boss part: at the switch, both explosions become those of
     * the set of the boss (bosses.md, "Start of the fight of boss 1"), so an object of the stage that explodes is drawn
     * in the colours of the boss as the objects of its set. The other kinds stay those of the stage.
     * 
     * @param stage The kinds of the stage.
     * @param part The kinds of the boss part.
     * @return The kinds of the stage, the explosions of the boss part when it gives them.
     */
    static ActorSet withExplosions(ActorSet stage, ActorSet part)
    {
        final Map<String, ActorKind> roles = new HashMap<>();
        for (final String role : StageFile.ROLES)
        {
            final boolean explosion = ActorSet.EXPLOSION_BIG.equals(role) || ActorSet.EXPLOSION_SMALL.equals(role);
            final ActorKind kind = explosion && part.getRole(role) != null ? part.getRole(role) : stage.getRole(role);
            if (kind != null)
            {
                roles.put(role, kind);
            }
        }
        return new ActorSet(stage.getEnemies(), roles);
    }

    /**
     * Switch to the boss part in place, once: the actors of the stage are those of the boss part, its music plays,
     * there is no cage (bosses.md, "Boss 4").
     */
    void startInPlace()
    {
        BossPart.get(actors).start(actors.getSet(), zone.mapHeight);
        zone.openCage();
        music = getFile().rules().bossMusic();
        victory.song = music;
        zone.heroLine = BossPoints.findHeroLine(actors.getSet());
        switched = true;
    }

    /**
     * Start the fight of a stage that is the fight of its boss, at its first step (bosses.md, "Boss 7: before the
     * demon": a stage of its own, no cage): the music of the stage goes on, the earthquakes, the victory and the pose
     * of the end are those of a boss part.
     */
    void startWholeFight()
    {
        BossPart.get(actors).start(actors.getSet(), zone.mapHeight);
        zone.openCage();
        zone.heroLine = BossPoints.findHeroLine(actors.getSet());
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
            if (kind.getInts(START).length == BossPlace.PAIR)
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
        if (start.length != BossPlace.PAIR)
        {
            return;
        }
        final double x = Scale.toMeters((double) start[0] + shiftX);
        final double top = Scale.toMetersY(start[1], partHeight);
        final Placed placed = Placed.at(boss.getType(), x, top, Placed.LARGE_WINDOW);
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

}
