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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.composition.LevelOffset;
import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.level.LevelMaps;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.fight.Fights;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.panel.Panel;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.stage.StageProgress;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;

// CHECKSTYLE OFF: ClassFanOutComplexity
/**
 * The play of one stage, without drawing: the world of the {@link Simulation}, the collision of the tiles of its
 * level, a hero per player at the start of the level or at its farthest checkpoint, the actors of its placement and of
 * its stage file, the fight and its restart after a death, the rules of the stage ({@link StageProgress}: checkpoints
 * and exits), a camera of the original per player ({@link StageCamera}) placing the view of the player, a panel per
 * player, the sounds, the pause and the prompt to quit. The play scene draws it, the playtests and the tests step it.
 * 
 * <p>
 * A step: the prompts read the actions of every player; unless a prompt is shown, the stage waits or has ended, the
 * simulation steps (the water at {@link #WATER_SLOT}, the stage rules at {@link Slots#STAGE}, the cameras of the views
 * at {@link #CAMERA_SLOT}), the
 * sounds step, then each player whose death is over restarts at the farthest checkpoint, or the game is over when he
 * has no try left ({@link #isGameOver()}, game-loop.md, "Death"). Each player has his own hero, stock, camera and
 * panel: the world and the checkpoints are shared.
 * </p>
 * 
 * <p>
 * With the waits of {@link StageStart#waits()} the steps after a load and a death are those of the original
 * (game-loop.md, "The 43 black frames of a lost life"): {@value #LOAD_WAIT} steps after a load and
 * {@value #RESTART_WAIT} after a death without the game, then {@value #BLACK_STEPS} steps of the game drawn black.
 * </p>
 */
public final class StagePlay implements AutoCloseable
// CHECKSTYLE ON: ClassFanOutComplexity
{
    /** Number of effect numbers a playtest can tell apart (the audio table has 73). */
    public static final int EFFECTS = 80;

    /** What a playtest reads of the events. */
    private final PlayLog log = new PlayLog();
    /** Slot of the cameras of the views, after the stage rules. */
    public static final int CAMERA_SLOT = Slots.STAGE + 500;
    /**
     * Slot of the water, before the heroes and the actors: {@code DoWater} runs before {@code DoHero}
     * (camera-display.md, "Order", 7 and 8).
     */
    public static final int WATER_SLOT = Slots.HERO - 100;
    /** Steps without the game after a load: the three waits for a video frame. */
    public static final int LOAD_WAIT = 3;
    /** Steps without the game after a death: the three waits and the fixed wait of 26 video frames. */
    public static final int RESTART_WAIT = 29;
    /** Steps of the game drawn black after a wait ({@code screenLock} = 10). */
    public static final int BLACK_STEPS = 10;
    /** Separator of the counts of an error. */
    private static final String FOR = " for ";

    /** The world of the play. */
    private final Simulation simulation;
    /** The files of the stage. */
    private final StageLevel stage;
    /** The heroes. */
    private final Heroes heroes;
    /** The actors. */
    private final Actors actors;
    /** The fight. */
    private final Fights fights;
    /** The rules of the stage. */
    private StageProgress progress;
    /** The hero of each player. */
    private final long[] ids;
    /** The view of each player. */
    private final List<PlayerView> views;
    /** The camera of the original of each player. */
    private final PlayCameras cameras;
    /** The panel of each player. */
    private final List<Panel> panels = new ArrayList<>();
    /** The prompts. */
    private final PlayPrompts prompts = new PlayPrompts();
    /** The cheat mode, the play's own until the scene gives the one of the game. */
    private PlayCheats cheats;
    /** {@code true} if the simulation stepped in the last step: the drawing moves between the steps only then. */
    private boolean stepped;
    /** The switch to the boss part of the stage. */
    private final BossSwitch boss;
    /** The wall at the seam, {@code null} for a play that passed to no other stage. */
    private PassageWall wall;
    /** The restarts of each player. */
    private final int[] restarts;
    /** The sounds and the music of the stage. */
    private final PlayMusic music;
    /** The ids of the stages of the keys of the cheat mode, in the story. */
    private final List<String> cheatStages;
    /** {@code true} for the waits of the original. */
    private final boolean waits;
    /** {@code true} if the hero rides in the stage (hero.md, "Ride, world 5"). */
    private final boolean ride;
    /** {@code true} if the hero flies on his dragon in the stage (hero.md, "Flight, world 6"). */
    private final boolean flight;
    /** Steps left without the game. */
    private int wait;
    /** Steps of the game left drawn black. */
    private int black;
    /** {@code true} when a player has no try left at the end of his death. */
    private boolean gameOver;

    /**
     * Create the play of a stage alone, from its start, at once.
     * 
     * @param resources The resources of the game.
     * @param group The sheets of the scene.
     * @param setup The stage played alone.
     * @param players The players, one hero each.
     * @param views The view of each player, in the same order.
     * @param strings The texts of the panel.
     * @throws IllegalArgumentException If the counts of players and views differ, or the setup is a story.
     */
    public StagePlay(Resources resources,
                     SheetGroup group,
                     PlaySetup setup,
                     List<Player> players,
                     List<PlayerView> views,
                     StringTable strings)
    {
        this(resources, group, StageStart.ofSetup(setup), players, views, strings);
    }

    /**
     * Create the play.
     * 
     * @param resources The resources of the game.
     * @param group The sheets of the scene.
     * @param start How the stage starts.
     * @param players The players, one hero each.
     * @param views The view of each player, in the same order.
     * @param strings The texts of the panel.
     * @throws IllegalArgumentException If the counts of players and views differ.
     */
    public StagePlay(Resources resources,
                     SheetGroup group,
                     StageStart start,
                     List<Player> players,
                     List<PlayerView> views,
                     StringTable strings)
    {
        super();

        if (views.size() != players.size())
        {
            throw new IllegalArgumentException("One view per player: " + views.size() + FOR + players.size());
        }
        this.views = List.copyOf(views);
        stage = new StageLevel(resources, group, BossSwitch.getPlayed(resources, start), start.levels());
        simulation = new Simulation(Simulation.DEFAULT_SEED, players);
        simulation.getEvents().addListener(log);
        stage.setCollision(simulation.getCollision());
        heroes = Heroes.load(simulation, resources);
        heroes.setWaterLine(stage.getWaterLine());
        ride = startRide();
        cameras = new PlayCameras(this, ride);
        actors = StageActors.create(resources, simulation, stage);
        flight = startFlight();
        fights = Fights.load(simulation, resources, heroes, actors);
        fights.setStrength(start.strength());
        progress = new StageProgress(simulation,
                                     heroes,
                                     fights.getHeroBody(),
                                     stage.getLevel(),
                                     start.amulet()).withKinds(actors.getSet());
        boss = BossSwitch.create(resources, start, simulation, heroes, actors, cameras.getList(), stage);
        progress.setOrder(boss.getStartOrder());
        ids = new long[players.size()];
        restarts = new int[players.size()];
        createPlayers(strings);
        simulation.getWorld().addSystem(stepSeconds -> stepWater(), WATER_SLOT);
        simulation.getWorld().addSystem(this::stepRules, Slots.STAGE);
        simulation.getWorld().addSystem(cameras, CAMERA_SLOT);
        music = PlayMusic.create(simulation.getEvents(), stage.getFile());
        cheatStages = start.loadCheats(resources);
        waits = start.waits();
        wait = waits ? LOAD_WAIT : 0;
        black = waits ? BLACK_STEPS : 0;
        setCheats(PlayCheats.create(players.size()));
    }

    /**
     * Move the water of the stage by one step, before the heroes and the actors, and give its line to the heroes, who
     * drown under it (copper.md, "Water"; hero.md, "4. Water and lava": {@code realWaterLine}). A stage without the
     * water of a theme keeps the line given at the load. Nobody drowns in the lava: it hurts ({@link
     * WaterLine#isLava()}, the fight).
     */
    private void stepWater()
    {
        final WaterLine water = WaterLine.get(actors);
        water.step();
        if (water.isMoving())
        {
            heroes.setWaterLine(water.isLava() ? Double.NEGATIVE_INFINITY : water.getLine());
        }
    }

    /**
     * Run the rules of the stage played: its checkpoints and its exits, then the wall at the seam the hero passed, if
     * any.
     * 
     * @param stepSeconds The duration of the step, seconds.
     */
    private void stepRules(double stepSeconds)
    {
        progress.update(stepSeconds);
        if (wall != null)
        {
            wall.step();
        }
    }

    /**
     * Tell if the stage can be left by a passage: no ride, no flight, no hint, none of the rules of a boss part.
     * 
     * @return {@code true} if it can.
     */
    boolean isPlain()
    {
        return !ride && !flight && !boss.isActive() && stage.getFile().hints().isEmpty();
    }

    /**
     * Go on in the next stage, in the same play, between two steps (docs/remake/passage.md, "Change"): the entry named
     * by the exit taken falls on that exit, and the hero, his speed, his pose, his stock, his fight, the camera, the
     * randomness and the count of the steps are kept. The actors, the water, the rules, the checkpoints and the music
     * are those of the next stage.
     * 
     * @param next The next stage.
     * @param maps The maps of its level, owned by this from now on.
     * @return The maps of the stage left, owned by the caller.
     */
    List<LevelMaps> change(PassageStage next, LevelMaps maps)
    {
        final LevelOffset seam = next.getSeam(getExit());
        final double entry = getExit().area().x() - seam.x();
        final int height = stage.getHeightPixels();
        final List<LevelMaps> left = stage.change(next, maps);
        StageActors.change(actors, next.getSet(), stage);
        fights.showHeroes();
        heroes.setWaterLine(stage.getWaterLine());
        progress = new StageProgress(simulation,
                                     heroes,
                                     fights.getHeroBody(),
                                     stage.getLevel(),
                                     simulation.getStock(0).hasAmulet()).withKinds(actors.getSet());
        move(-seam.x(), -seam.y(), height);
        wall = PassageWall.create(this, entry);
        simulation.getWorld().flush();
        music.change(PlaySetup.getMusic(stage.getFile()));
        return left;
    }

    /**
     * Move the hero and the camera to the same place in the next map, with their places at the start of the step.
     * 
     * @param x The meters to the right.
     * @param y The meters upwards.
     * @param oldHeight The height of the map left, pixels.
     */
    private void move(double x, double y, int oldHeight)
    {
        final Transformable place = getPlace(0);
        final double previousX = place.getPreviousX() + x;
        final double previousY = place.getPreviousY() + y;
        place.setPosition(place.getX() + x, place.getY() + y);
        place.setPreviousPosition(previousX, previousY);
        final int columns = (int) Math.round(Scale.toPixels(-x));
        final int lines = oldHeight - stage.getHeightPixels() + (int) Math.round(Scale.toPixels(y));
        cameras.move(0, columns, lines, x, y);
    }

    /**
     * Tell the heroes if the stage is one of the ride (hero.md, "Ride, world 5"), whose ground is
     * {@link Heroes#RIDE_GROUND}.
     * 
     * @return {@code true} for a stage of the ride.
     */
    private boolean startRide()
    {
        final boolean rides = stage.getFile().rules().ride();
        if (rides)
        {
            heroes.setRideGround(Heroes.RIDE_GROUND);
        }
        return rides;
    }

    /**
     * Tell the heroes if the stage is one of the flight: its set has a dragon of the hero (hero.md, "Flight, world 6").
     * The flight has no invented ground: the first step of the dragon clears {@code fakeGround}
     * (objects-castle-flight.md, "82 Flugdrache"), so a hero thrown up by a hit falls back on his saddle wherever it
     * is, in the boss part too (BossSwitch). The actors are created and removed with the windows of world 6, from the
     * top of the map ({@link com.b3dgs.lionheart.actor.ActorSpawn#setFlight(boolean, double)}).
     * 
     * @return {@code true} for a stage of the flight.
     */
    private boolean startFlight()
    {
        final boolean flies = Mount.findKind(actors.getSet()) != null;
        actors.getSpawn().setFlight(flies, Scale.toMeters(stage.getHeightPixels()));
        if (flies)
        {
            heroes.setFlight(true, false);
        }
        return flies;
    }

    /**
     * Create the hero, the camera and the panel of each player, at the farthest checkpoint.
     * 
     * @param strings The texts of the panel.
     */
    private void createPlayers(StringTable strings)
    {
        for (int player = 0; player < ids.length; player++)
        {
            final double x = getRestartX();
            ids[player] = heroes.create(player, x, getStartFeet(x, progress.getRestartY()), false);
            simulation.addCamera(views.get(player).getCamera());
            cameras.add(player);
            final Panel panel = new Panel(simulation.getStock(player), strings);
            panels.add(panel);
            simulation.getEvents().addListener(panel);
        }
        simulation.getWorld().flush();
        for (int player = 0; player < ids.length; player++)
        {
            cameras.start(player);
            createMount(player);
        }
    }

    /**
     * Create the dragon of the hero of a player at each start and restart of a stage of the flight
     * (objects-castle-flight.md, "82 Flugdrache").
     * 
     * @param player The index of the player.
     */
    private void createMount(int player)
    {
        if (flight)
        {
            Mount.create(actors, ids[player]);
        }
    }

    /**
     * Get the x of the middle of a hero at the restart.
     * 
     * @return The x, m.
     */
    private double getRestartX()
    {
        return progress.getRestartX() + Scale.toMeters(StageLevel.HERO_MIDDLE);
    }

    /**
     * Get the feet of a hero at a start or a restart: on the ground under the entry or the checkpoint
     * ({@link HeroPlace#findFeet(com.b3dgs.lionheart.actor.ActorGround, double, double, double)}), but in a stage of
     * the flight, where the dragon is created over the feet of the entry (docs/game.md, "Open points": the start of the
     * flight).
     * 
     * @param x The x of the middle of the hero, m.
     * @param feet The feet of the entry or the checkpoint, m, y upwards.
     * @return The feet where he starts, m, y upwards.
     */
    private double getStartFeet(double x, double feet)
    {
        if (flight)
        {
            return feet;
        }
        return HeroPlace.findFeet(actors.getGround(), x, feet, heroes.getRideGround());
    }

    /**
     * Run a step.
     * 
     * @param inputs The actions of each player in this step.
     * @return {@code true} if the simulation stepped, {@code false} while a prompt is shown, the stage waits, has
     *         ended or the game is over.
     * @throws IllegalArgumentException If the count of inputs is not the count of players.
     */
    public boolean step(List<ActionFrame> inputs)
    {
        if (inputs.size() != ids.length)
        {
            throw new IllegalArgumentException("One input per player: " + inputs.size() + FOR + ids.length);
        }
        stepPrompts(inputs);
        final boolean free = prompts.getPrompt() == Prompt.NONE && !gameOver && !isEnded() && wait == 0;
        if (free)
        {
            log.clear();
        }
        stepped = free && !cheats.step(this, inputs);
        if (stepped)
        {
            run(inputs);
        }
        else if (prompts.getPrompt() == Prompt.NONE && wait > 0)
        {
            wait--;
        }
        return stepped;
    }

    /**
     * Run the simulation by one step, then the songs, the sounds, the black steps and the restarts.
     * 
     * @param inputs The actions of each player in this step.
     */
    private void run(List<ActionFrame> inputs)
    {
        cheats.stepped();
        simulation.step(Scale.STEP_SECONDS, inputs);
        music.step(boss);
        black = Math.max(0, black - 1);
        stepRestarts();
    }

    /**
     * Give the play the cheat mode of the game, kept from a stage to the next: it starts with this stage.
     * 
     * @param cheats The cheat mode.
     */
    void setCheats(PlayCheats cheats)
    {
        this.cheats = cheats;
        cheats.start(this);
    }

    /**
     * Get the stages the keys of the cheat mode jump to, from the story played.
     * 
     * @return The ids of the stages in the story, in the order of the keys.
     */
    List<String> getCheatStages()
    {
        return cheatStages;
    }

    /**
     * Get the sounds and the music of the stage.
     * 
     * @return The music.
     */
    PlayMusic getMusic()
    {
        return music;
    }

    /**
     * Get the cheat mode: the play scene reads the stage it asks for, its extro and the places of the mouse.
     * 
     * @return The cheat mode.
     */
    PlayCheats getCheats()
    {
        return cheats;
    }

    /**
     * Draw the play black for {@link #BLACK_STEPS} steps: the keys of no stage of the cheat mode.
     */
    void blacken()
    {
        black = BLACK_STEPS;
    }

    /**
     * Update the prompts from the actions of every player, the pause read by the cheat mode, then step the panels.
     * 
     * @param inputs The actions of each player in this step.
     */
    private void stepPrompts(List<ActionFrame> inputs)
    {
        final Prompt before = prompts.getPrompt();
        final boolean changed = prompts.update(inputs);
        if (cheats.pause(this, inputs, before, prompts.getPrompt()) && prompts.resume() || changed)
        {
            for (final Panel panel : panels)
            {
                panel.setPrompt(prompts.getPrompt());
            }
        }
        for (final Panel panel : panels)
        {
            panel.step();
        }
    }

    /**
     * Restart each player whose death is over, or end the game when he has no try left.
     */
    private void stepRestarts()
    {
        for (int player = 0; player < ids.length; player++)
        {
            if (fights.isRestartWanted(player))
            {
                if (simulation.getStock(player).getLives() < 0)
                {
                    gameOver = true;
                }
                else
                {
                    restart(player);
                }
            }
        }
    }

    /**
     * Place the hero of a player at a point of the level, standing, his speed and velocity cleared, his camera started
     * there: the start of a play from the cursor of the editor (engine ADR-0446). The checkpoints are unchanged, so a
     * death restarts at the farthest checkpoint, or at the start of the stage.
     * 
     * @param player The index of the player.
     * @param x The middle of the hero, meters from the left of the level.
     * @param feet The feet of the hero, meters from the bottom of the level, y upwards.
     * @throws IndexOutOfBoundsException If the player is not one of the play.
     */
    public void place(int player, double x, double feet)
    {
        final long id = ids[player];
        final Transformable place = simulation.getTransformables().get(id);
        final double y = feet + place.getHeight() / 2.0;
        place.setPosition(x, y);
        place.setPreviousPosition(x, y);
        simulation.getMovables().get(id).setVelocity(0.0, 0.0);
        heroes.get(id).setSpeed(0.0, 0.0);
        cameras.start(player);
    }

    /**
     * Restart a player at the farthest checkpoint, after his death: the stage is not loaded again, the actors alive are
     * created again, the killed ones stay dead, but on the ride before its boss part, in a stage whose water rises and
     * in a stage whose whole fight starts again ({@link BossSwitch#isWholeFight()}) all come back (game-loop.md, "Start
     * and restart", point 8: world 7; bosses.md, "The hero dies"), the water starts again at its rest line,
     * and the scrolling is forced again. The music goes on. In the map of a boss part
     * the restart is at the start of its level (requirement B3: the original goes on to the far end of the airship).
     * 
     * @param player The index of the player.
     */
    private void restart(int player)
    {
        final long id = ids[player];
        final Transformable place = simulation.getTransformables().get(id);
        final double x = boss.hasOwnMap() ? stage.getStartX() : getRestartX();
        final double feet = getStartFeet(x, boss.hasOwnMap() ? boss.getRestartFeet() : progress.getRestartY());
        final double y = feet + place.getHeight() / 2.0;
        place.setPosition(x, y);
        place.setPreviousPosition(x, y);
        simulation.getMovables().get(id).setVelocity(0.0, 0.0);
        fights.restart(player);
        heroes.get(id).setSpeed(0.0, 0.0);
        StageActors.start(actors);
        final boolean every = WaterLine.get(actors).isRising() || ride && !boss.isSwitched() || boss.isWholeFight();
        actors.getSpawn().restart(every);
        boss.restart();
        if (wall != null)
        {
            wall.open();
        }
        cameras.startRide(player);
        cameras.start(player);
        createMount(player);
        panels.get(player).refresh();
        restarts[player]++;
        if (waits)
        {
            wait = RESTART_WAIT;
            black = BLACK_STEPS;
        }
    }

    /**
     * Go on after a game over, once the stock of each player is given its new tries: each player whose death is over
     * restarts at the start of the stage, the checkpoints count again, the music starts again (game-loop.md, "Game over
     * and continue"). Nothing else of the stage is reset. In a boss part the restart stays the one of the boss part
     * (game-loop.md, "Start position and checkpoints": the start is not searched again there).
     */
    public void continueGame()
    {
        gameOver = false;
        if (!boss.isSwitched())
        {
            progress.setOrder(LevelProgress.NO_ORDER);
        }
        for (int player = 0; player < ids.length; player++)
        {
            if (fights.isRestartWanted(player))
            {
                restart(player);
            }
        }
        music.play();
    }

    /**
     * Tell if the game is over: a player has no try left at the end of his death. The play stops until
     * {@link #continueGame()}.
     * 
     * @return {@code true} if the game is over.
     */
    public boolean isGameOver()
    {
        return gameOver;
    }

    /**
     * Tell if the stage has ended: by an exit, or by the victory over its boss ({@link #isBossVictory()}).
     * 
     * @return {@code true} once an exit is taken or the boss beaten.
     */
    public boolean isEnded()
    {
        return progress.getExit() != null || boss.isEnded();
    }

    /**
     * Tell if the stage has ended by the victory over its boss.
     * 
     * @return {@code true} once the boss is beaten and the pose of the end is over.
     */
    public boolean isBossVictory()
    {
        return boss.isEnded();
    }

    /**
     * Get the wall at the seam.
     * 
     * @return The wall, {@code null} for a play that passed to no other stage.
     */
    PassageWall getWall()
    {
        return wall;
    }

    /**
     * Get the switch to the boss part.
     * 
     * @return The switch.
     */
    BossSwitch getBossSwitch()
    {
        return boss;
    }

    /**
     * Get the exit taken.
     * 
     * @return The exit, {@code null} while the stage goes on.
     */
    public LevelExit getExit()
    {
        return progress.getExit();
    }

    /**
     * Tell if the play is drawn black: the steps after a load or a death.
     * 
     * @return {@code true} while black.
     */
    public boolean isBlack()
    {
        return wait > 0 || black > 0 || cheats.isBlack();
    }

    /**
     * Get the world of the play.
     * 
     * @return The simulation.
     */
    public Simulation getSimulation()
    {
        return simulation;
    }

    /**
     * Get the files of the stage.
     * 
     * @return The stage.
     */
    public StageLevel getStage()
    {
        return stage;
    }

    /**
     * Get the rules of the stage.
     * 
     * @return The checkpoints and the exits.
     */
    public StageProgress getProgress()
    {
        return progress;
    }

    /**
     * Get the heroes.
     * 
     * @return The heroes.
     */
    public Heroes getHeroes()
    {
        return heroes;
    }

    /**
     * Tell if the stage is one of the flight (world 6).
     * 
     * @return {@code true} for a stage of the flight.
     */
    public boolean isFlight()
    {
        return flight;
    }

    /**
     * Get the number of steps played by the actors of the stage.
     * 
     * @return The steps.
     */
    public long getSteps()
    {
        return actors.getSteps();
    }

    /**
     * Get the actors.
     * 
     * @return The actors.
     */
    public Actors getActors()
    {
        return actors;
    }

    /**
     * Get the fight.
     * 
     * @return The fight.
     */
    public Fights getFights()
    {
        return fights;
    }

    /**
     * Get the count of players.
     * 
     * @return The count.
     */
    public int getPlayerCount()
    {
        return ids.length;
    }

    /**
     * Get the hero of a player.
     * 
     * @param player The index of the player.
     * @return The object of his hero.
     */
    public long getHero(int player)
    {
        return ids[player];
    }

    /**
     * Get the position of the hero of a player.
     * 
     * @param player The index of the player.
     * @return The position.
     */
    public Transformable getPlace(int player)
    {
        return simulation.getTransformables().get(ids[player]);
    }

    /**
     * Get the stock of a player.
     * 
     * @param player The index of the player.
     * @return The stock.
     */
    public Stock getStock(int player)
    {
        return simulation.getStock(player);
    }

    /**
     * Get the view of a player.
     * 
     * @param player The index of the player.
     * @return The view.
     */
    public PlayerView getView(int player)
    {
        return views.get(player);
    }

    /**
     * Get the camera of the original of a player.
     * 
     * @param player The index of the player.
     * @return The camera.
     */
    public StageCamera getCamera(int player)
    {
        return cameras.get(player);
    }

    /**
     * Get the panel of a player.
     * 
     * @param player The index of the player.
     * @return The panel.
     */
    public Panel getPanel(int player)
    {
        return panels.get(player);
    }

    /**
     * Tell whether an effect was asked in the last step, played or not (the events the sound service reads).
     * 
     * @param effect The number of the effect, from 0 to {@link #EFFECTS} excluded.
     * @return {@code true} if it was asked.
     */
    public boolean isHeard(int effect)
    {
        return log.isHeard(effect);
    }

    /**
     * Get the pickups taken since the start of the play: crystals, potions and the rest.
     * 
     * @return The count.
     */
    public int getPickups()
    {
        return log.getPickups();
    }

    /**
     * Tell whether the hero of a player stands on a walkable actor, carried by it.
     * 
     * @param player The index of the player.
     * @return {@code true} if he stands on an object (ground type -1).
     */
    public boolean isCarried(int player)
    {
        final Hero hero = heroes.get(ids[player]);
        return !hero.isInAir() && hero.getGround() < 0;
    }

    /**
     * Get the restarts of a player after a death.
     * 
     * @param player The index of the player.
     * @return The count.
     */
    public int getRestarts(int player)
    {
        return restarts[player];
    }

    /**
     * Get the prompt shown.
     * 
     * @return The prompt.
     */
    public Prompt getPrompt()
    {
        return prompts.getPrompt();
    }

    /**
     * Tell if the simulation stepped in the last step. While it does not (a prompt such as the pause, a wait, the end
     * of the stage or of the game), nothing moves: the drawing shows the end of the last step at every part of a step,
     * so a paused object stays still instead of going back and forth between its two places.
     * 
     * @return {@code true} if the last call to {@link #step(List)} stepped the simulation.
     */
    public boolean isStepped()
    {
        return stepped;
    }

    /**
     * Tell if the players confirmed the quit.
     * 
     * @return {@code true} to leave the play.
     */
    public boolean isQuitWanted()
    {
        return prompts.isQuitWanted();
    }

    @Override
    public void close()
    {
        stage.close();
    }
}
