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
import com.b3dgs.lionengine.composition.level.LevelProgress;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.input.Player;
import com.b3dgs.lionengine.level.LevelExit;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.core.Slots;
import com.b3dgs.lionheart.core.Stock;
import com.b3dgs.lionheart.fight.Fights;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.hero.Heroes;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.panel.Panel;
import com.b3dgs.lionheart.panel.Prompt;
import com.b3dgs.lionheart.stage.StageProgress;
import com.b3dgs.lionheart.view.PlayerView;
import com.b3dgs.lionheart.view.StageCamera;
import com.b3dgs.lionheart.view.ViewSize;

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
 * With the waits of {@link StageStart#waits()} the steps after a load are those of the original (game-loop.md, "The
 * 43 black frames of a lost life"): {@value #LOAD_WAIT} steps without the game, then {@value #BLACK_STEPS} steps of the
 * game drawn black, and in the view of the original mode after a death or a continue {@value #RESTART_WAIT} steps
 * without the game, then {@value #BLACK_STEPS} black. In the base and the wide views a restart has no wait (owner,
 * 2026-12-24, a departure from the original): the hero is back in play at the step after the end of his death; the
 * restart snaps the cameras, so its first frame needs no black.
 * </p>
 */
public final class StagePlay implements AutoCloseable
// CHECKSTYLE ON: ClassFanOutComplexity
{
    /** Number of effect numbers a playtest can tell apart, above the effects 0 to 72 (audio.md, "Which instrument"). */
    public static final int EFFECTS = 80;

    /** What a playtest reads of the events. */
    private final PlayLog log = new PlayLog();
    /** Slot of the cameras of the views, after the stage rules. */
    public static final int CAMERA_SLOT = Slots.STAGE + 500;
    /**
     * Slot of the water, set before the step of the heroes and the actors (camera-display.md, "Order", 7 and 8).
     */
    public static final int WATER_SLOT = Slots.HERO - 100;
    /** Steps without the game after a load: the three waits for a video frame. */
    public static final int LOAD_WAIT = 3;
    /** Steps without the game after a death in the original mode: the three waits and the fixed wait of 26 frames. */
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
    private final PassageRules rules;
    /** The hero of each player. */
    private final long[] ids;
    /** The view of each player, or the only one, which all of them share. */
    private final List<PlayerView> views;
    /** The camera of the original of each view. */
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
    /** The rules of an arena, {@code null} for a stage that is none. */
    private final PlayArena arena;
    /** The heroes through their deaths. */
    private final PlayTeam team;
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
    /** What is drawn on this machine. */
    private final PlayShown shown;
    /** Steps left without the game. */
    private int wait;
    /** Steps of the game left drawn black. */
    private int black;

    /**
     * Create the play.
     * 
     * @param resources The resources of the game.
     * @param group The sheets of the scene.
     * @param start How the stage starts.
     * @param players The players, one hero each. The play never reads their devices: its own inputs take the actions of
     *            each step ({@link #step(List)}), so that two plays given the same ones are the same.
     * @param views The view of each player, in the same order, or one that all of them share.
     * @param strings The texts of the panel.
     * @throws IllegalArgumentException If the counts of players and views differ, with more than one view.
     */
    public StagePlay(Resources resources,
                     SheetGroup group,
                     StageStart start,
                     List<Player> players,
                     List<PlayerView> views,
                     StringTable strings)
    {
        super();

        if (views.size() != 1 && views.size() != players.size())
        {
            throw new IllegalArgumentException("One view per player, or one: " + views.size() + FOR + players.size());
        }
        this.views = List.copyOf(views);
        shown = PlayShown.create(players.size());
        stage = new StageLevel(resources, group, BossSwitch.getPlayed(resources, start), start.levels());
        simulation = new Simulation(Simulation.DEFAULT_SEED, Actions.createPlayers(players.size()));
        simulation.getEvents().addListener(log);
        stage.setCollision(simulation.getCollision());
        heroes = Heroes.load(simulation, resources);
        heroes.setWaterLine(stage.getWaterLine());
        ride = StageActors.startRide(heroes, stage);
        cameras = new PlayCameras(this, ride);
        actors = StageActors.create(resources, simulation, stage);
        flight = StageActors.startFlight(actors, heroes, stage);
        fights = Fights.load(simulation, resources, heroes, actors);
        fights.setStrength(start.strength());
        rules = new PassageRules(this, cameras, start.amulet());
        boss = BossSwitch.create(resources, start, simulation, heroes, actors, cameras.getList(), stage);
        rules.getProgress().setOrder(boss.getStartOrder());
        arena = PlayArena.create(resources, simulation, heroes, actors, fights, boss, stage);
        ids = new long[players.size()];
        team = PlayTeam.create(this, cameras, players.size());
        createPlayers(strings);
        addSystems();
        music = PlayMusic.create(simulation.getEvents(), stage.getFile());
        cheatStages = start.loadCheats(resources);
        waits = start.waits();
        wait = waits ? LOAD_WAIT : 0;
        black = waits ? BLACK_STEPS : 0;
        setCheats(PlayCheats.create(players.size()));
    }

    /**
     * Add the systems of the play: the water, the rules of the stage and the cameras.
     */
    private void addSystems()
    {
        simulation.getWorld().addSystem(stepSeconds -> StageActors.stepWater(actors, heroes), WATER_SLOT);
        simulation.getWorld().addSystem(rules, Slots.STAGE);
        simulation.getWorld().addSystem(cameras, CAMERA_SLOT);
    }

    /**
     * Create the hero and the panel of each player, and the camera of each view.
     * 
     * @param strings The texts of the panel.
     */
    private void createPlayers(StringTable strings)
    {
        for (int player = 0; player < ids.length; player++)
        {
            createHero(player);
            final Panel panel = new Panel(simulation.getStock(player), strings);
            panel.setLivesVisible(arena == null);
            if (ids.length > 1)
            {
                panel.showPlayer(player);
            }
            panels.add(panel);
            simulation.getEvents().addListener(panel);
        }
        for (int view = 0; view < views.size(); view++)
        {
            simulation.addCamera(views.get(view).getCamera());
            cameras.add(view);
        }
        if (isTogether())
        {
            heroes.setSpan(PlayCameras.SPAN, arena == null ? PlayCameras.JUMP : 0.0, arena != null);
        }
        simulation.getWorld().flush();
        team.spread();
        for (int view = 0; view < views.size(); view++)
        {
            cameras.start(view);
        }
        for (int player = 0; player < ids.length; player++)
        {
            team.createMount(player);
        }
        lookAtOthers();
    }

    /**
     * Get the starts of the heroes in an arena.
     * 
     * @return The middle of each hero, by player, meters, empty for a stage that gives none.
     */
    private List<Double> getStarts()
    {
        return arena == null ? List.of() : stage.getFile().arena().starts();
    }

    /**
     * Create the hero of a player: at his start of the arena, else at the farthest checkpoint.
     * 
     * @param player The index of the player.
     */
    private void createHero(int player)
    {
        final List<Double> starts = getStarts();
        final double x = player < starts.size() ? starts.get(player).doubleValue() : getRestartX();
        ids[player] = heroes.create(player, x, getStartFeet(x, rules.getProgress().getRestartY()), false);
    }

    /**
     * Turn the heroes who have a start in the arena to the middle of the starts.
     */
    private void lookAtOthers()
    {
        final List<Double> starts = getStarts();
        final double middle = starts.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        for (int player = 0; player < Math.min(ids.length, starts.size()); player++)
        {
            heroes.get(ids[player]).setRight(starts.get(player).doubleValue() <= middle);
        }
    }

    /**
     * Get the x of the middle of a hero at the restart.
     * 
     * @return The x, m.
     */
    double getRestartX()
    {
        return rules.getProgress().getRestartX() + Scale.toMeters(StageLevel.HERO_MIDDLE);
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
    double getStartFeet(double x, double feet)
    {
        if (flight)
        {
            return feet;
        }
        return HeroPlace.findFeet(actors.getGround(), x, feet, heroes.getRideGround());
    }

    /**
     * Keep the play as it is in a step where the host of a network game waits for the guest: only the prompts are
     * stepped, so that he may still pause or quit.
     * 
     * @param inputs The actions of each player in this step.
     */
    void hold(List<ActionFrame> inputs)
    {
        stepPrompts(inputs);
        stepped = false;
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
        final boolean free = prompts.getPrompt() == Prompt.NONE && !isGameOver() && !isEnded() && wait == 0;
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
        cheats.getFlight().moved(this);
        music.step(boss);
        black = Math.max(0, black - 1);
        team.step();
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
     * Show the play from its first step, without the steps of a load: after a link that names its passage.
     */
    void showAtOnce()
    {
        wait = 0;
        black = 0;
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
        cameras.restart(getViewIndex(player));
    }

    /**
     * Wait after a restart of the stage, drawn black then, in the view of the original mode only (the class comment).
     */
    void waitRestart()
    {
        if (waits && getView(0).isOriginal())
        {
            wait = RESTART_WAIT;
            black = BLACK_STEPS;
        }
    }

    /**
     * Go on after a game over, once the stock of each player is given its new tries: each player whose death is over
     * restarts at the start of the stage, the checkpoints he passed stay used and the others still count, the music
     * starts again (game-loop.md, "Game over and continue"). Nothing else of the stage is reset. In a boss part the
     * restart stays the one of the boss part (game-loop.md, "Start position and checkpoints": the start is not
     * searched again there).
     */
    public void continueGame()
    {
        if (!boss.isSwitched())
        {
            rules.getProgress().setOrder(LevelProgress.NO_ORDER);
        }
        team.continueGame();
        music.play();
    }

    /**
     * Tell if the game is over: no player has a try left at the end of his death. The play stops until
     * {@link #continueGame()}.
     * 
     * @return {@code true} if the game is over.
     */
    public boolean isGameOver()
    {
        return team.isGameOver();
    }

    /**
     * Tell if the stage has ended: by an exit, or by the victory over its boss ({@link #isBossVictory()}).
     * 
     * @return {@code true} once an exit is taken or the boss beaten.
     */
    public boolean isEnded()
    {
        return rules.getProgress().getExit() != null || boss.isEnded();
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
     * Get the heroes through their deaths.
     * 
     * @return The team.
     */
    PlayTeam getTeam()
    {
        return team;
    }

    /**
     * Tell if the stage is a ride (world 5).
     * 
     * @return {@code true} if it is.
     */
    boolean isRide()
    {
        return ride;
    }

    /**
     * Get the rules of the stage, which pass to another stage that meets it.
     * 
     * @return The rules.
     */
    PassageRules getRules()
    {
        return rules;
    }

    /**
     * Get the rules of the arena.
     * 
     * @return The rules, {@code null} for a stage that is no arena.
     */
    PlayArena getArena()
    {
        return arena;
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
        return rules.getProgress().getExit();
    }

    /**
     * Tell if the play is drawn black: the steps after a load or a death.
     * 
     * @return {@code true} while black.
     */
    public boolean isBlack()
    {
        return shown.isMirror() ? shown.isBlack() : wait > 0 || black > 0 || cheats.isBlack();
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
        return rules.getProgress();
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
     * Get the count of views.
     * 
     * @return The count of players, 1 when they share a view.
     */
    public int getViewCount()
    {
        return views.size();
    }

    /**
     * Tell if several players share the only view.
     * 
     * @return {@code true} if they share it.
     */
    public boolean isViewShared()
    {
        return views.size() < ids.length;
    }

    /**
     * Tell if the hero of a player is in the play.
     * 
     * @param player The index of the player.
     * @return {@code true} if he is.
     */
    public boolean isIn(int player)
    {
        return simulation.getHero(player) == ids[player];
    }

    /**
     * Tell if each of several players has a view of his own, side by side (docs/remake/coop.md, "Split screen").
     * 
     * @return {@code true} if they have.
     */
    public boolean isApart()
    {
        return views.size() > 1;
    }

    /**
     * Tell if several heroes scroll together: they share a view, or the stage is the ride or the flight, whose forced
     * scrolling is one for all, its boss part included. Their cameras then have the same column, and each of them comes
     * back beside another one.
     * 
     * @return {@code true} if they do, {@code false} for a hero alone and for heroes each free in the stage.
     */
    boolean isTogether()
    {
        return isViewShared() || isApart() && (ride || flight);
    }

    /**
     * Tell if a view shows the place of the hero of a player: each hero of the play in a shared view, else its own one,
     * or a companion while he is not there.
     * 
     * @param view The index of the view.
     * @param player The index of the player.
     * @return {@code true} if it does.
     */
    boolean isWatched(int view, int player)
    {
        return isIn(player) && (isViewShared() || getWatched(view) == player);
    }

    /**
     * Tell if the hero of a player moves the camera of a view from a side to the other: each hero of the play when they
     * scroll together, else the one it shows.
     * 
     * @param view The index of the view.
     * @param player The index of the player.
     * @return {@code true} if he does.
     */
    boolean isFollowed(int view, int player)
    {
        return isIn(player) && (isTogether() || isWatched(view, player));
    }

    /**
     * Get the place a view shows, for what its picture tells by place.
     * 
     * @param view The index of the view.
     * @return The middle of its hero, or of the heroes who share it, meters.
     */
    double getShownX(int view)
    {
        if (!isViewShared())
        {
            return getPlace(getWatched(view)).getX();
        }
        return Scale.toMeters(cameras.getFocus().getX() / (double) (1 << Short.SIZE) + StageLevel.HERO_MIDDLE);
    }

    /**
     * Get the player whose hero the camera of a view that is not shared follows.
     * 
     * @param view The index of the view.
     * @return The player of the view, the first one whose hero is there while his own is not.
     */
    int getWatched(int view)
    {
        int watched = view;
        for (int player = ids.length - 1; player >= 0 && !isIn(view); player--)
        {
            if (isIn(player))
            {
                watched = player;
            }
        }
        return watched;
    }

    /**
     * Get the index of the view of a player: the view of an index is the one of the player of this index.
     * 
     * @param player The index of the player.
     * @return The index of the view, 0 when the players share it.
     */
    public int getViewIndex(int player)
    {
        return isViewShared() ? 0 : player;
    }

    /**
     * Get the view of a player.
     * 
     * @param player The index of the player.
     * @return The view.
     */
    public PlayerView getView(int player)
    {
        return views.get(getViewIndex(player));
    }

    /**
     * Change the size of the view of a player, for the picture only ({@link PlayZoom}).
     * 
     * @param player The index of the player.
     * @param size The size of the view, pixels.
     */
    void resizeView(int player, ViewSize size)
    {
        cameras.resize(getViewIndex(player), size);
    }

    /**
     * Get the camera of the original of a player.
     * 
     * @param player The index of the player.
     * @return The camera.
     */
    public StageCamera getCamera(int player)
    {
        return cameras.get(getViewIndex(player));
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
        return team.getRestarts(player);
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
        return shown.isMirror() ? shown.isStepped() : stepped;
    }

    /**
     * Get what is drawn on this machine.
     * 
     * @return The state.
     */
    PlayShown getShown()
    {
        return shown;
    }

    /**
     * Get what the drawing reads of a hero.
     * 
     * @param player The index of the player.
     * @return The look, read now.
     */
    HeroLook getLook(int player)
    {
        return shown.getLook(this, player);
    }

    /**
     * Get the number of views drawn on this machine.
     * 
     * @return The number.
     */
    int getDrawnCount()
    {
        return isOwnDrawn() ? 1 : views.size();
    }

    /**
     * Tell if one view of several is drawn on this machine.
     * 
     * @return {@code true} if so.
     */
    private boolean isOwnDrawn()
    {
        return shown.getOwn() != PlayShown.EVERY && isApart();
    }

    /**
     * Get the index of a view drawn on this machine.
     * 
     * @param drawn The place among the views drawn.
     * @return The index of the view.
     */
    int getDrawnIndex(int drawn)
    {
        return isOwnDrawn() ? shown.getOwn() : drawn;
    }

    /**
     * Get a view drawn on this machine.
     * 
     * @param drawn The place among the views drawn.
     * @return The view.
     */
    PlayerView getDrawnView(int drawn)
    {
        return views.get(getDrawnIndex(drawn));
    }

    /**
     * Get the view where the panel of a player is drawn.
     * 
     * @param player The index of the player.
     * @return His view, or the only one drawn.
     */
    PlayerView getPanelView(int player)
    {
        return isOwnDrawn() ? views.get(shown.getOwn()) : getView(player);
    }

    /**
     * Get the camera of a view.
     * 
     * @param view The index of the view.
     * @return The camera.
     */
    StageCamera getViewCamera(int view)
    {
        return cameras.get(view);
    }

    /**
     * Get the cameras.
     * 
     * @return The cameras.
     */
    PlayCameras getCameras()
    {
        return cameras;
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
