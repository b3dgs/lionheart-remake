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
import com.b3dgs.lionengine.composition.LevelProgress;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.boss.weakpoint.DragonFight;
import com.b3dgs.lionheart.actor.ground.WaterLine;
import com.b3dgs.lionheart.actor.scroller.Flight;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.actor.shooter.ShotField;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.fight.Fights;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.panel.Panel;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.sound.Sounds;
import com.b3dgs.lionheart.sound.Track;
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
    /** Pixels of a 16.16 position. */
    private static final int FRACTION = 16;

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
    private final StageProgress progress;
    /** The hero of each player. */
    private final long[] ids;
    /** The view of each player. */
    private final List<PlayerView> views;
    /** The camera of the original of each player. */
    private final List<StageCamera> cameras = new ArrayList<>();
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
    /** The restarts of each player. */
    private final int[] restarts;
    /** The music of the stage. */
    private Track music;
    /** {@code true} for the waits of the original. */
    private final boolean waits;
    /** {@code true} if the hero rides in the stage (hero.md, "Ride, world 5"). */
    private final boolean ride;
    /** {@code true} if the hero flies on his dragon in the stage (hero.md, "Flight, world 6"). */
    private final boolean flight;
    /** The sounds, {@code null} for none. */
    private Sounds sounds;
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
        this(resources, group, StageStart.of(checkStage(setup)), players, views, strings);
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
        ride = stage.getFile().rules().ride();
        if (ride)
        {
            heroes.setRideGround(Heroes.RIDE_GROUND);
        }
        actors = StageActors.create(resources, simulation, stage);
        flight = startFlight();
        fights = Fights.load(simulation, resources, heroes, actors);
        fights.setStrength(start.strength());
        progress = new StageProgress(simulation, heroes, fights.getHeroBody(), stage.getLevel(), start.amulet());
        boss = BossSwitch.create(resources, start, simulation, heroes, actors, cameras, stage);
        progress.setOrder(boss.getStartOrder());
        ids = new long[players.size()];
        restarts = new int[players.size()];
        createPlayers(strings);
        simulation.getWorld().addSystem(stepSeconds -> stepWater(), WATER_SLOT);
        simulation.getWorld().addSystem(progress, Slots.STAGE);
        simulation.getWorld().addSystem(this::stepCameras, CAMERA_SLOT);
        music = PlaySetup.getMusic(stage.getFile());
        waits = start.waits();
        if (waits)
        {
            wait = LOAD_WAIT;
            black = BLACK_STEPS;
        }
        setCheats(PlayCheats.create(players.size()));
    }

    /**
     * Move the water of the stage by one step, before the heroes and the actors, and give its line to the heroes, who
     * drown under it (copper.md, "Water: 28966-29602"; hero.md, "4. Water and lava": {@code realWaterLine}). A stage
     * without the water of a theme keeps the line given at the load. Nobody drowns in the lava: it hurts
     * ({@link WaterLine#isLava()}, the fight).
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
     * Tell the heroes if the stage is one of the flight: its set has a dragon of the hero (hero.md, "Flight, world 6"),
     * whose invented ground is {@link Heroes#FLIGHT_GROUND}.
     * 
     * @return {@code true} for a stage of the flight.
     */
    private boolean startFlight()
    {
        final boolean flies = Mount.findKind(actors.getSet()) != null;
        if (flies)
        {
            heroes.setFlight(true, false);
            heroes.setRideGround(Heroes.FLIGHT_GROUND);
        }
        return flies;
    }

    /**
     * Check that a setup is a stage alone.
     * 
     * @param setup The setup.
     * @return Its stage.
     * @throws IllegalArgumentException If it is a story.
     */
    private static ResourceKey checkStage(PlaySetup setup)
    {
        if (setup.isStory())
        {
            throw new IllegalArgumentException("A stage alone: " + setup);
        }
        return setup.stage();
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
            final StageCamera camera = new StageCamera(stage.getWidthPixels(), stage.getHeightPixels());
            cameras.add(camera);
            if (ride)
            {
                camera.setHeroCenter(StageCamera.RIDE_CENTER);
            }
            camera.setFlight(flight);
            startRide(camera);
            final Panel panel = new Panel(simulation.getStock(player), strings);
            panels.add(panel);
            simulation.getEvents().addListener(panel);
        }
        simulation.getWorld().flush();
        for (int player = 0; player < ids.length; player++)
        {
            startCamera(player);
            createMount(player);
        }
    }

    /**
     * Create the dragon of the hero of a player at each start and restart of a stage of the flight
     * (objects-castle-flight.md, "82 Flugdrache": 3485-3489).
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
     * Force the scrolling of a camera at the speed of the ride at each start and restart of the ride before its boss
     * part, and always in a stage of the flight (game-loop.md, "Start and restart", points 2 and 3), else stop it; the
     * speed of the boss part is kept for the hero who sits on the mount again.
     * 
     * @param camera The camera.
     */
    private void startRide(StageCamera camera)
    {
        if (flight)
        {
            camera.setForced(true, boss.getForce(StageCamera.FLIGHT_SPEED));
            return;
        }
        camera.setForced(ride && !boss.isSwitched(), boss.getForce(StageCamera.RIDE_SPEED));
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
     * Move the cameras after the stage rules and place the view of each player: with the {@code climbOffset} of his
     * hero ({@link StageCamera#getClimbOffset(Hero)}) and the vertical window set by the trembling platforms under him
     * ({@link Actors#isWindow(int)}). On the ride the hero on the ground forces the scrolling while he sits on the
     * mount, and keeps it in the air (hero.md, "19. Picture", case 2); the forced scrolling carries him
     * (camera-display.md, "Camera, horizontal", A.4 and A.5); the actors read the left of the screen of the first
     * player ({@link com.b3dgs.lionheart.actor.ActorGround#setScreenX(double)}). In the step of the switch to the map
     * of a boss part the views jump to their cameras. The spawn reads the window of the original of each player
     * ({@link com.b3dgs.lionheart.actor.ActorSpawn#setWindow(int, double, double)}).
     * 
     * @param stepSeconds The duration of the step, seconds.
     */
    private void stepCameras(double stepSeconds)
    {
        final boolean snap = boss.takeSnap();
        for (int player = 0; player < ids.length; player++)
        {
            final Transformable place = simulation.getTransformables().get(ids[player]);
            final Hero hero = heroes.get(ids[player]);
            final StageCamera camera = cameras.get(player);
            if (ride && !hero.isInAir())
            {
                camera.setForced(hero.isRiding());
            }
            if (flight)
            {
                stepFlight(hero, camera);
            }
            final int heroX = HeroPlace.getX(place);
            final int carried = camera.step(heroX,
                                            getHeroY(place),
                                            Math.abs(hero.getSpeedX()) <= 0.0,
                                            StageCamera.getClimbOffset(hero),
                                            actors.isWindow(player));
            if (carried != heroX)
            {
                place.setPosition(place.getX() + Scale.toMeters((carried - heroX) / (double) (1 << FRACTION)),
                                  place.getY());
            }
            if (snap)
            {
                camera.snap(views.get(player), stage.getMargin());
            }
            else
            {
                camera.place(views.get(player), stage.getMargin());
            }
            actors.getSpawn()
                  .setWindow(player,
                             Scale.toMeters(camera.getScreenX()),
                             Scale.toMetersY(camera.getScreenY(), stage.getHeightPixels()));
        }
        if (ride || flight)
        {
            actors.getGround().setScreenX(Scale.toMeters(cameras.get(0).getScreenX()));
        }
        if (flight)
        {
            Flight.get(actors).setScreenTop(Scale.toMetersY(cameras.get(0).getScreenY(), stage.getHeightPixels()));
        }
    }

    /**
     * Give the flight its facts after the actors moved (hero.md, "Flight, world 6", "8. Flight", "19. Picture", case
     * 1): the orders of the joystick of the hero, which the dragon obeys at its next step; in a boss part the saddle
     * tells if he flies; the {@code dracheOffset} of a flying hero drops the camera; on the dragon the scrolling is
     * forced while its speed is not 0 ({@code dir_flag} = {@code currForceX} not 0), off it while {@code forceX} is
     * below 0, the retreat of the metal dragon (hero.md, "19. Picture", case 1.2). The metal dragon is told whether the
     * hero stands on the ground of the map and whether he hangs on a rope ({@link DragonFight#setHero(boolean,
     * boolean)}); once its lantern was hit, it gives the forced scrolling and the ground of the heroes
     * (objects-castle-flight.md, "101 Laterne", 3 and 6).
     * 
     * @param hero The hero.
     * @param camera His camera.
     */
    private void stepFlight(Hero hero, StageCamera camera)
    {
        final Flight facts = Flight.get(actors);
        facts.setOrders(hero.isFlyingUp(), hero.isFlyingDown());
        if (boss.isSwitched())
        {
            hero.setFlying(facts.isCarried());
        }
        camera.setDrop(hero.isFlying() ? facts.getDrop() : 0);
        if (!hero.isInAir())
        {
            final boolean forced;
            if (hero.isFlying())
            {
                forced = camera.getForce() != 0;
            }
            else
            {
                forced = ShotField.get(actors).getForceX() < 0;
            }
            camera.setForced(forced);
        }
        final DragonFight fight = DragonFight.get(actors);
        final boolean standing = !hero.isInAir() && hero.getGround() >= 0 && !hero.isFlying();
        fight.setHero(standing && !hero.isHanging() && !hero.isOnRope(), hero.isOnRope());
        if (fight.isControlled())
        {
            ShotField.get(actors).setForceX(fight.getForceX());
            camera.setForced(camera.isForced(), fight.getForceX());
            heroes.setNoGround(fight.isNoGround());
        }
    }

    /**
     * Get {@code heroY} of the original, the middle of the hero, y downwards from the top of the map.
     * 
     * @param place The position of the hero.
     * @return The y, pixels.
     */
    private int getHeroY(Transformable place)
    {
        return stage.getHeightPixels() - HeroPlace.getLine(place.getY(), place.getHeight());
    }

    /**
     * Start the camera of a player at his hero and snap his view.
     * 
     * @param player The index of the player.
     */
    private void startCamera(int player)
    {
        final Transformable place = simulation.getTransformables().get(ids[player]);
        final StageCamera camera = cameras.get(player);
        camera.startAtHero(HeroPlace.getX(place) >> FRACTION, getHeroY(place));
        camera.snap(views.get(player), stage.getMargin());
    }

    /**
     * Set the sounds of the play and start the music of the stage.
     * 
     * @param sounds The sounds, {@code null} for none.
     */
    public void setSounds(Sounds sounds)
    {
        this.sounds = sounds;
        if (sounds != null)
        {
            simulation.getEvents().addListener(sounds.getEffects());
            sounds.play(music);
        }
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
        playBossSong();
        if (sounds != null)
        {
            sounds.step();
        }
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
     * Keep the cheat mode of the play of the stage before, as the original keeps it from a stage to the next.
     * 
     * @param previous The play of the stage before.
     */
    public void keepCheats(StagePlay previous)
    {
        setCheats(previous.cheats);
    }

    /**
     * Take the stage a key of the cheat mode asks for, once its key is released.
     * 
     * @return The id of the stage in the story, {@code null} for none; given once.
     */
    public String takeCheatStage()
    {
        final int jump = cheats.takeJump();
        return jump == PlayCheats.NONE ? null : PlayCheats.STAGES.get(jump);
    }

    /**
     * Tell whether the pose of the key 5 of the cheat mode is over: the extro is wanted.
     * 
     * @return {@code true} once over.
     */
    public boolean isCheatExtro()
    {
        return cheats.isExtro();
    }

    /**
     * Get the cheat mode.
     * 
     * @return The cheat mode.
     */
    PlayCheats getCheats()
    {
        return cheats;
    }

    /**
     * Set the place of the mouse of a player in this step, before {@link #step(List)}: the flight of the cheat mode
     * moves the hero by its moves.
     * 
     * @param player The index of the player.
     * @param x The horizontal place, pixels of the frame.
     * @param y The vertical place, pixels of the frame, y down.
     */
    public void setPointer(int player, double x, double y)
    {
        cheats.setPointer(player, x, y);
    }

    /**
     * Stop the music at once: a stage key of the cheat mode, its key M.
     */
    void stopMusic()
    {
        if (sounds != null)
        {
            sounds.stop();
        }
    }

    /**
     * Play the music of the stage from its beginning: the key M of the cheat mode.
     */
    void playMusic()
    {
        if (sounds != null)
        {
            sounds.play(music);
        }
    }

    /**
     * Draw the play black for {@link #BLACK_STEPS} steps: the keys of no stage of the cheat mode.
     */
    void blacken()
    {
        black = BLACK_STEPS;
    }

    /**
     * Play the music the boss part asks for: its music at the switch, kept for the continues; its jingle at the
     * victory.
     */
    private void playBossSong()
    {
        final Track song = boss.takeSong();
        if (song != null)
        {
            if (song.equals(boss.getMusic()))
            {
                music = song;
            }
            if (sounds != null)
            {
                sounds.play(song);
            }
        }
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
        startCamera(player);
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
        startRide(cameras.get(player));
        startCamera(player);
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
     * and continue"). Nothing else of the stage is reset.
     */
    public void continueGame()
    {
        gameOver = false;
        progress.setOrder(LevelProgress.NO_ORDER);
        for (int player = 0; player < ids.length; player++)
        {
            if (fights.isRestartWanted(player))
            {
                restart(player);
            }
        }
        if (sounds != null)
        {
            sounds.play(music);
        }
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
