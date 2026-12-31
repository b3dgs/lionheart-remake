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

import java.util.Arrays;

import com.b3dgs.lionengine.ecs.World;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.ActorGround;
import com.b3dgs.lionheart.actor.Actors;
import com.b3dgs.lionheart.actor.Meals;
import com.b3dgs.lionheart.actor.WaterLine;
import com.b3dgs.lionheart.actor.scroller.Mount;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.core.Simulation;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.stage.Arrivals;

/**
 * The heroes of a play through their deaths (docs/remake/coop.md, "Deaths"). A hero alone starts again with the stage,
 * at the farthest checkpoint, as the original. With several, the death of one changes nothing for the others: he leaves
 * the play, then comes back beside one of them, or at the checkpoint when each is free in a view of his own, and no
 * actor is created again. The stage starts again when no hero is left in it. A player without a try waits for the next
 * stage; the game is over when none has one.
 */
final class PlayTeam
{
    /** Steps between the end of a death and the return of the hero. */
    static final int RETURN = 50;
    /** Steps without a new hit of a hero who returns: those left after a hit once he obeys again. */
    static final int SAFE = 124;

    /** Rows searched for the ground beside a hero, from over his head. */
    private static final int ROWS = 4;
    /** Height over the feet where the search starts, meters. */
    private static final double HEAD = 2.5;
    /** Most height between a hero and the ground beside him, meters. */
    private static final double STEP = 0.75;
    /** Distance between two heroes put side by side, meters. */
    static final double BESIDE = 1.0;
    /** Height between two dragons put one above the other, meters. */
    private static final double ABOVE = Scale.toMeters(64.0);

    /** Line of the feet over which no other dragon is put above, pixels from the top of the map. */
    private static final double HIGH = 240.0;

    /** Middle of a column of the ground, meters. */
    private static final double HALF = 0.5;
    /** Most height of a place over its ground, meters. */
    private static final double UNDER = 8.0;

    /** The play. */
    private final StagePlay play;
    /** The cameras. */
    private final PlayCameras cameras;
    /** Restarts of each player after a death. */
    private final int[] restarts;
    /** Steps since each hero left the play. */
    private final int[] waiting;
    /** Starts of the stage of each view after a death. */
    private final int[] starts;
    /** {@code true} when no player has a try left at the end of his death. */
    private boolean gameOver;
    /** The place each hero waits at, the end of the ground stops him there. */
    private final int[] stopped;
    /** The players who left the network game. */
    private final boolean[] departed;

    /**
     * Create the rules.
     * 
     * @param play The play.
     * @param cameras Its cameras.
     * @param players The count of players.
     */
    private PlayTeam(StagePlay play, PlayCameras cameras, int players)
    {
        super();

        this.play = play;
        this.cameras = cameras;
        restarts = new int[players];
        waiting = new int[players];
        starts = new int[players];
        departed = new boolean[players];
        stopped = new int[players];
        Arrays.fill(stopped, Arrivals.NONE);
    }

    /**
     * Create the rules.
     * 
     * @param play The play.
     * @param cameras Its cameras.
     * @param players The count of players.
     * @return The rules.
     */
    static PlayTeam create(StagePlay play, PlayCameras cameras, int players)
    {
        final PlayTeam team = new PlayTeam(play, cameras, players);
        play.getArrivals().setAwaited(player -> !team.isOut(player));
        return team;
    }

    /**
     * Tell if several heroes play together: each of them dies alone. In an arena a death is for good.
     * 
     * @return {@code true} if they do.
     */
    private boolean isShared()
    {
        return restarts.length > 1 && play.getArena() == null;
    }

    /**
     * Tell if a player has no try left: he waits for the next stage.
     * 
     * @param player The index of the player.
     * @return {@code true} if he waits.
     */
    boolean isOut(int player)
    {
        return !play.isIn(player) && (departed[player] || play.getStock(player).getLives() < 0);
    }

    /**
     * Tell if the camera follows a hero, and the others stay near him: a hero of the play, alive but in an arena, where
     * the dead stay.
     * 
     * @param player The index of the player.
     * @return {@code true} if it does.
     */
    boolean isFollowed(int player)
    {
        return play.isIn(player) && (play.getArena() != null || getHero(player).isLiving());
    }

    /**
     * Tell if the game is over.
     * 
     * @return {@code true} if no player goes on.
     */
    boolean isGameOver()
    {
        return gameOver;
    }

    /**
     * Get the restarts of a player after a death.
     * 
     * @param player The index of the player.
     * @return The count.
     */
    int getRestarts(int player)
    {
        return restarts[player];
    }

    /**
     * Get the starts of a view after a death: its picture is settled at each.
     * 
     * @param view The index of the view.
     * @return The count.
     */
    int getStarts(int view)
    {
        return starts[view];
    }

    /**
     * Show the starts of a view of the host of a network game.
     * 
     * @param view The index of the view.
     * @param count The starts.
     */
    void showStarts(int view, int count)
    {
        starts[view] = count;
    }

    /**
     * Take the hero of a player who left the network game out of the play for good, as one without a try left; his
     * stock stays as it is. In a duel he dies, which ends it.
     * 
     * @param player The index of the player.
     */
    void depart(int player)
    {
        departed[player] = true;
        if (play.getArena() != null)
        {
            play.getFights().kill(player);
        }
        else if (play.isIn(player))
        {
            leave(player);
        }
    }

    /**
     * Follow the deaths after a step (requirement P3): each hero whose death ends restarts, or the game is over when
     * his {@code numLives} went below 0 at his death (game-loop.md, "Game over and continue"): 0 lives are the last
     * try. With several heroes, only when none is left in the play.
     */
    void step()
    {
        int ended = 0;
        for (int player = 0; player < restarts.length; player++)
        {
            if (play.isIn(player) && play.getFights().isRestartWanted(player))
            {
                ended |= 1 << player;
            }
        }
        if (isShared())
        {
            stepShared(ended);
        }
        else if (ended != 0)
        {
            end(ended);
        }
    }

    /**
     * End deaths that end the play of all: a hero alone, or the heroes of an arena.
     * 
     * @param ended The heroes dead, one bit by player.
     */
    private void end(int ended)
    {
        for (int player = 0; player < restarts.length; player++)
        {
            gameOver |= (ended & 1 << player) != 0 && play.getStock(player).getLives() < 0;
        }
        if (!gameOver)
        {
            restartStage();
        }
    }

    /**
     * Step the heroes who play together.
     * 
     * @param ended The heroes whose death ends in this step, one bit by player.
     */
    private void stepShared(int ended)
    {
        boolean playing = false;
        boolean tries = false;
        for (int player = 0; player < restarts.length; player++)
        {
            if ((ended & 1 << player) != 0)
            {
                leave(player);
            }
            playing |= play.isIn(player);
            tries |= !isOut(player);
        }
        if (playing)
        {
            stepReturns();
            stepLost();
            stepStops();
            if (play.getBossSwitch().takeCaged())
            {
                stepCage();
            }
        }
        else if (tries)
        {
            restartStage();
        }
        else
        {
            gameOver = true;
        }
    }

    /**
     * Take a hero out of the play: no actor sees him, no camera follows him.
     * 
     * @param player The index of the player.
     */
    private void leave(int player)
    {
        play.getSimulation().setHero(player, World.NO_OBJECT);
        Meals.get(play.getActors()).release(player);
        waiting[player] = 0;
        for (int view = 0; view < play.getViews().getViewCount() && !play.getViews().isTogether(); view++)
        {
            if (!play.isIn(view) && play.isIn(play.getViews().getWatched(view)))
            {
                cut(view);
            }
        }
    }

    /**
     * Show another place in a view of its own at once, its colours settled.
     * 
     * @param view The index of the view.
     */
    private void cut(int view)
    {
        cameras.start(view);
        starts[view]++;
    }

    /**
     * Bring back the heroes who left, once their wait is over and, for those who come back beside another one, once a
     * companion stands at a place for two; nobody after a victory over a boss.
     */
    private void stepReturns()
    {
        for (int player = 0; player < restarts.length; player++)
        {
            if (!play.isIn(player) && !isOut(player))
            {
                waiting[player]++;
                final int companion = isBeside() ? findSteady(player) : findIn();
                if (waiting[player] >= RETURN && companion >= 0 && !getHero(companion).isProtected())
                {
                    comeBack(player, companion);
                }
            }
        }
    }

    /**
     * Tell if a hero who returns is put beside another one: heroes who scroll together, and a stage whose water rises,
     * where the checkpoint may be under it. Else he is put at the checkpoint.
     * 
     * @return {@code true} if he is.
     */
    private boolean isBeside()
    {
        return play.getViews().isTogether() || WaterLine.get(play.getActors()).isRising();
    }

    /**
     * Find a hero who is in the play.
     * 
     * @return The index of his player, {@link SharedFocus#NOBODY} for none.
     */
    private int findIn()
    {
        int found = SharedFocus.NOBODY;
        for (int player = restarts.length - 1; player >= 0; player--)
        {
            if (play.isIn(player))
            {
                found = player;
            }
        }
        return found;
    }

    /**
     * Bring back the hero lost by the camera of heroes who scroll together ({@link SharedFocus}).
     */
    private void stepLost()
    {
        final int lost = play.getViews().isTogether() ? cameras.getFocus().findLost() : SharedFocus.NOBODY;
        if (lost >= 0)
        {
            final int companion = findSteady(lost);
            if (companion >= 0 && !play.isFlight())
            {
                bring(lost, companion);
            }
        }
    }

    /**
     * Put beside a companion the heroes out of the cage of a boss when it closes: they had reached its point, and went
     * back since. The cage would hold them in a wall or over a hole.
     */
    private void stepCage()
    {
        final double edge = Scale.toMeters((double) play.getBossSwitch().getCageLeft() + StageLevel.HERO_MIDDLE);
        int first = SharedFocus.NOBODY;
        for (int player = 0; player < restarts.length; player++)
        {
            if (isFollowed(player) && (first < 0 || play.getPlace(player).getX() > play.getPlace(first).getX()))
            {
                first = player;
            }
        }
        for (int player = 0; player < restarts.length; player++)
        {
            if (player != first && isFollowed(player) && play.getPlace(player).getX() <= edge)
            {
                bring(player, first);
            }
        }
    }

    /**
     * Find a companion who stands at a place for two.
     * 
     * @param player The index of the player who needs him.
     * @return The index of the companion, {@link SharedFocus#NOBODY} for none.
     */
    private int findSteady(int player)
    {
        int found = SharedFocus.NOBODY;
        for (int other = restarts.length - 1; other >= 0; other--)
        {
            if (other != player && isSteady(other))
            {
                found = other;
            }
        }
        return found;
    }

    /**
     * Tell if a hero stands at a place for two: on the ground or on his mount, free, not hurt.
     * 
     * @param player The index of the player.
     * @return {@code true} if he does.
     */
    private boolean isSteady(int player)
    {
        final Hero hero = getHero(player);
        final boolean mounted = !play.isFlight() || hero.isFlying() || play.getBossSwitch().isSwitched();
        final boolean free = !hero.getSteed().isCheatFlight() && hero.getPushed() < SAFE;
        return isFollowed(player) && hero.isStanding() && mounted && free;
    }

    /**
     * Put a hero back in the play after his death, his hit points full.
     * 
     * @param player The index of the player.
     * @param companion The companion he comes back to, when he is put beside him ({@link #isBeside()}).
     */
    private void comeBack(int player, int companion)
    {
        play.getSimulation().setHero(player, play.getHero(player));
        play.getFights().restart(player);
        if (isBeside())
        {
            putBeside(player, companion);
        }
        else
        {
            putAtStart(player);
            getHero(player).setPushed(SAFE);
            cut(player);
        }
        createMount(player);
        play.getPanel(player).refresh();
        restarts[player]++;
    }

    /**
     * Move a hero beside another one, as he is.
     * 
     * @param player The index of the player.
     * @param companion The other one.
     */
    private void bring(int player, int companion)
    {
        getHero(player).restart();
        putBeside(player, companion);
    }

    /**
     * Put a hero beside another one, safe for a while.
     * 
     * @param player The index of the player.
     * @param companion The other one.
     */
    private void putBeside(int player, int companion)
    {
        final Transformable other = play.getPlace(companion);
        final double feet = other.getY() - other.getHeight() / 2.0;
        final Hero hero = getHero(player);
        final Hero beside = getHero(companion);
        final boolean object = beside.getGround() < 0 && !beside.isRiding();
        if (play.isFlight() ? !beside.isFlying() : object)
        {
            put(player, other.getX(), feet);
        }
        else
        {
            putNear(player, other.getX(), feet, 1);
        }
        hero.setRight(beside.isRight());
        hero.setPushed(SAFE);
        if (play.getViews().isTogether())
        {
            cameras.getFocus().glide();
        }
        else
        {
            cut(player);
        }
    }

    /**
     * Put a hero near a place where another one stands: on the ground beside it, else at the place itself; above or
     * below it on a dragon.
     * 
     * @param player The index of the player.
     * @param x The middle of the other one, meters.
     * @param feet His feet, meters.
     * @param rank The heroes already there.
     */
    private void putNear(int player, double x, double feet, int rank)
    {
        if (play.isFlight())
        {
            put(player, x, feet + (isHigh(feet) ? -ABOVE : ABOVE) * rank);
            return;
        }
        final ActorGround ground = play.getActors().getGround();
        final double foot = HeroPlace.getFoot(x);
        ground.find(foot, feet + HEAD, ROWS);
        final int walls = ground.getValue();
        double placeX = x;
        double placeFeet = feet;
        for (final int way : new int[]
        {
            1, -1
        })
        {
            final boolean blocked = (walls & (way > 0 ? ActorGround.WALL_RIGHT : ActorGround.WALL_LEFT)) != 0;
            final double line = ground.findLine(foot + way * BESIDE * rank, feet + HEAD, ROWS);
            if (!blocked && !ground.isHurting() && Math.abs(line - feet) <= STEP)
            {
                placeX = x + way * BESIDE * rank;
                placeFeet = line;
            }
        }
        put(player, placeX, placeFeet);
    }

    /**
     * Tell if a dragon flies too high for another one over it.
     * 
     * @param feet The feet of its rider, meters.
     * @return {@code true} if it does.
     */
    private boolean isHigh(double feet)
    {
        return play.getStage().getHeightPixels() - Scale.toPixels(feet) < HIGH;
    }

    /**
     * Put a hero at a place, without speed.
     * 
     * @param player The index of the player.
     * @param x His middle, meters.
     * @param feet His feet, meters.
     */
    private void put(int player, double x, double feet)
    {
        final long id = play.getHero(player);
        final Simulation simulation = play.getSimulation();
        final Transformable place = simulation.getTransformables().get(id);
        final double y = feet + place.getHeight() / 2.0;
        place.setPosition(x, y);
        place.setPreviousPosition(x, y);
        simulation.getMovables().get(id).setVelocity(0.0, 0.0);
        play.getHeroes().get(id).setSpeed(0.0, 0.0);
    }

    /**
     * Put a hero at the farthest checkpoint, or at the start of the own map of a boss part, on the first ground from
     * there.
     * 
     * @param player The index of the player.
     */
    private void putAtStart(int player)
    {
        final BossSwitch boss = play.getBossSwitch();
        final double x = boss.hasOwnMap() ? play.getStage().getStartX() : play.getStarts().getRestartX();
        final double line = boss.hasOwnMap() ? boss.getRestartFeet() : play.getProgress().getRestartY();
        put(player, x, play.getStarts().getStartFeet(x, line));
    }

    /**
     * Stop each hero who waits at an exit or at the point of a boss at the end of the ground: both are at the right of
     * the stages, and he would fall out of the map past them. The way back stays free.
     */
    private void stepStops()
    {
        for (int player = 0; player < restarts.length; player++)
        {
            final int place = play.getArrivals().getPlace(player);
            if (place != stopped[player])
            {
                stopped[player] = place;
                final double stop = place == Arrivals.NONE ? Double.POSITIVE_INFINITY : findEnd(place);
                play.getHeroes().setStop(player, stop);
            }
        }
    }

    /**
     * Find the end of the ground at the right of a place: the last column of the map with a ground at its height or
     * higher.
     * 
     * @param place An exit or {@link Arrivals#BOSS}.
     * @return The middle of the column, meters, {@link Double#POSITIVE_INFINITY} without ground.
     */
    private double findEnd(int place)
    {
        final ActorGround ground = play.getActors().getGround();
        final double line = place == Arrivals.BOSS ? play.getBossSwitch().getPointLine()
                                                   : play.getProgress().getLine(place);
        final double top = Scale.toMeters(play.getStage().getHeightPixels());
        final int rows = (int) Math.min(top, top - line + UNDER);
        int column = (int) Scale.toMeters(play.getStage().getWidthPixels());
        while (column > 0 && !ground.find(column - HALF, top, rows))
        {
            column--;
        }
        return column > 0 ? column - HALF : Double.POSITIVE_INFINITY;
    }

    /**
     * Put the heroes who play together side by side at the start of the stage, or at the checkpoint they are all at:
     * the first one in the play keeps his place, the others go beside him. A player without a try is not counted.
     */
    void spread()
    {
        if (!isShared())
        {
            return;
        }
        double x = 0.0;
        double feet = 0.0;
        int rank = 0;
        for (int player = 0; player < restarts.length; player++)
        {
            if (!play.isIn(player))
            {
                continue;
            }
            if (rank == 0)
            {
                final Transformable first = play.getPlace(player);
                x = first.getX();
                feet = first.getY() - first.getHeight() / 2.0;
            }
            else
            {
                putNear(player, x, feet, rank);
            }
            rank++;
        }
    }

    /**
     * Restart the stage after the death of the last hero in it: the heroes with a try left at the farthest checkpoint,
     * their hit points full, the actors that lived created again with the birds and the flower gun of the stage that
     * start again ({@link StageActors#start}), the views at their heroes. The dead ones are created again too in a
     * stage whose water rises, on the ride and in a stage that is a whole boss fight (objects.md, "Death during the
     * play", {@code initGegner}, {@code riding}, {@code big_boss}); the water starts again at its rest line and the
     * scrolling is forced again (game-loop.md, "Start and restart", point 8: world 7; bosses.md, "The hero dies"). The
     * music goes on. In the map of a boss part the restart is at the start of its level (requirement B3: the original
     * goes on to the far end of the airship).
     */
    private void restartStage()
    {
        final Actors actors = play.getActors();
        final BossSwitch boss = play.getBossSwitch();
        for (int player = 0; player < restarts.length; player++)
        {
            if (play.getStock(player).getLives() >= 0 && !departed[player])
            {
                play.getSimulation().setHero(player, play.getHero(player));
                putAtStart(player);
                play.getFights().restart(player);
                play.getHeroes().get(play.getHero(player)).setSpeed(0.0, 0.0);
            }
        }
        spread();
        StageActors.start(actors);
        final boolean every = WaterLine.get(actors).isRising()
                              || play.isRide() && !boss.isSwitched()
                              || boss.isWholeFight();
        actors.getSpawn().restart(every);
        boss.restart();
        play.getRules().restart();
        cameras.restart();
        for (int view = 0; view < play.getViews().getViewCount(); view++)
        {
            cameras.startRide(view);
            cameras.start(view);
            starts[view]++;
        }
        for (int player = 0; player < restarts.length; player++)
        {
            if (play.isIn(player))
            {
                createMount(player);
                play.getPanel(player).refresh();
                restarts[player]++;
            }
        }
        play.getWaits().restart(play.getView(0));
    }

    /**
     * Go on after a game over with the stocks given again: the dead heroes restart.
     */
    void continueGame()
    {
        gameOver = false;
        boolean wanted = false;
        for (int player = 0; player < restarts.length; player++)
        {
            wanted |= !play.isIn(player) || play.getFights().isRestartWanted(player);
        }
        if (wanted)
        {
            restartStage();
        }
    }

    /**
     * Create the dragon of a hero on the flight, at his feet.
     * 
     * @param player The index of the player.
     */
    void createMount(int player)
    {
        if (play.isFlight())
        {
            Mount.create(play.getActors(), play.getHero(player));
        }
    }

    /**
     * Get the hero of a player.
     * 
     * @param player The index of the player.
     * @return The hero.
     */
    private Hero getHero(int player)
    {
        return play.getHeroes().get(play.getHero(player));
    }
}
