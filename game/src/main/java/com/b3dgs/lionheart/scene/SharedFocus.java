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

import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.view.ClimbOffset;
import com.b3dgs.lionheart.view.StageCamera;

/**
 * The place the camera of heroes who scroll together follows (docs/remake/coop.md, "View"): the middle of the heroes
 * alive. In views of their own (the ride and the flight on a split screen) only its column is followed, each view
 * keeps to the height of its hero. Side by side they are always close enough ({@link PlayCameras#SPAN}). One above the
 * other they may not be: the camera then keeps one of them, the leader, and the other one who stays out of the picture
 * is lost, as the one who holds back another at the edge: the play brings him back.
 * 
 * <p>
 * The place never jumps: when a hero dies, comes back or is moved, the camera glides to the new place. All is measured
 * in the picture of the original, the same in every view, so the same inputs give the same play in each of them.
 */
final class SharedFocus
{
    /** Steps out of the picture, or against the edge, before a hero is brought back. */
    static final int LOST = 100;
    /** No hero. */
    static final int NOBODY = -1;

    /** Fraction bits of the columns. */
    private static final int FRACTION = 16;
    /** Lines from the place followed down to the feet of the lowest hero at most. */
    private static final int BELOW = 60;
    /** Lines from the place followed up to the feet of the highest hero at most. */
    private static final int ABOVE = 80;
    /** Most columns of a glide by step, 16.16 pixels. */
    private static final int GLIDE_X = 4 << FRACTION;
    /** Most lines of a glide by step, pixels. */
    private static final int GLIDE_Y = 6;
    /** Steps in the air, or without an order, before the camera may leave the leader. */
    private static final int PATIENCE = 50;
    /** Height of a hero, pixels. */
    private static final int HEIGHT = 48;

    /** The play. */
    private final StagePlay play;
    /** Steps of each hero in the air. */
    private final int[] airborne;
    /** Steps of each player without an order. */
    private final int[] idle;
    /** Steps of each hero out of the picture. */
    private final int[] away;
    /** Steps of each hero held at the edge by another one who does not walk away himself. */
    private final int[] held;
    /** Place followed: column, 16.16 pixels. */
    private int x;
    /** Place followed: line, pixels from the top of the map. */
    private int y;
    /** Part of a glide left, 16.16 pixels. */
    private int glideX;
    /** Part of a glide left, lines. */
    private int glideY;
    /** The heroes followed in the last step, one bit by player; 0 before the first one. */
    private int followed;
    /** The hero kept in the picture when all do not fit. */
    private int leader = NOBODY;
    /** {@code true} if all the heroes fit in the picture. */
    private boolean fitting = true;
    /** {@code true} once a hero was moved: the camera glides to him. */
    private boolean moved;

    /**
     * Create the place.
     * 
     * @param play The play.
     */
    SharedFocus(StagePlay play)
    {
        super();

        this.play = play;
        final int players = play.getPlayerCount();
        airborne = new int[players];
        idle = new int[players];
        away = new int[players];
        held = new int[players];
    }

    /**
     * Follow the heroes at once, without glide.
     */
    void start()
    {
        followed = 0;
        glideX = 0;
        glideY = 0;
        find();
    }

    /**
     * Tell that a hero was moved to another place: the camera glides from here.
     */
    void glide()
    {
        moved = true;
    }

    /**
     * Get the column followed.
     * 
     * @return {@code heroX}, 16.16 pixels.
     */
    int getX()
    {
        return x;
    }

    /**
     * Get the line followed.
     * 
     * @return {@code heroY}, pixels, y downwards from the top of the map.
     */
    int getY()
    {
        return y;
    }

    /**
     * Show the place of the host of a network game, in a play that is never stepped.
     * 
     * @param shownX The column, as {@link #getX()} gives it.
     */
    void show(int shownX)
    {
        x = shownX;
    }

    /**
     * Get the hero kept in the picture.
     * 
     * @return The index of his player, {@link #NOBODY} while all are in it.
     */
    int getLeader()
    {
        return fitting ? NOBODY : leader;
    }

    /**
     * Follow the heroes after a step. Without a hero alive the camera stays.
     */
    void step()
    {
        for (int player = 0; player < idle.length; player++)
        {
            final Hero hero = getHero(player);
            airborne[player] = hero.isInAir() ? airborne[player] + 1 : 0;
            idle[player] = isOrdered(player) ? 0 : idle[player] + 1;
        }
        find();
    }

    /**
     * Find the place followed, a part of the way from the last one after a change of the heroes.
     */
    private void find()
    {
        int heroes = 0;
        int left = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;
        int high = Integer.MAX_VALUE;
        int low = Integer.MIN_VALUE;
        for (int player = 0; player < idle.length; player++)
        {
            if (play.getTeam().isFollowed(player))
            {
                heroes |= 1 << player;
                left = Math.min(left, getX(player));
                right = Math.max(right, getX(player));
                high = Math.min(high, getLine(player));
                low = Math.max(low, getLine(player));
            }
        }
        if (heroes == 0)
        {
            return;
        }
        final int before = leader;
        final int middle = high + low >> 1;
        final int column = (int) ((long) left + right >> 1);
        final int line;
        fitting = low - high <= BELOW + ABOVE;
        if (fitting)
        {
            line = Math.clamp(middle, low - BELOW, high + ABOVE);
            leader = NOBODY;
        }
        else
        {
            leader = chooseLeader(heroes);
            line = Math.clamp(middle, getLine(leader) - BELOW, getLine(leader) + ABOVE);
        }
        moved |= heroes != followed || leader != before && before != NOBODY;
        glide(column, line);
        followed = heroes;
    }

    /**
     * Go to a place: at once at a start, by a glide after a change of the heroes, else with them.
     * 
     * @param column The column, 16.16 pixels.
     * @param line The line, pixels.
     */
    private void glide(int column, int line)
    {
        if (followed != 0 && moved)
        {
            glideX = x - column;
            glideY = y - line;
        }
        moved = false;
        glideX -= Math.clamp(glideX, -GLIDE_X, GLIDE_X);
        glideY -= Math.clamp(glideY, -GLIDE_Y, GLIDE_Y);
        x = column + glideX;
        y = line + glideY;
    }

    /**
     * Choose the hero kept in the picture: the last one unless he falls, or gives no order while another one on the
     * ground does; at first a hero on the ground, the one who gives orders before the others.
     * 
     * @param heroes The heroes followed, one bit by player.
     * @return The index of his player.
     */
    private int chooseLeader(int heroes)
    {
        int best = leader != NOBODY && (heroes & 1 << leader) != 0 ? leader : NOBODY;
        for (int player = 0; player < idle.length; player++)
        {
            if ((heroes & 1 << player) != 0 && (best == NOBODY || getRank(player) > getRank(best)))
            {
                best = player;
            }
        }
        return best;
    }

    /**
     * Get the rank of a hero among those the camera may keep.
     * 
     * @param player The index of the player.
     * @return 2 on the ground with orders, 1 on the ground without, 0 in the air for long.
     */
    private int getRank(int player)
    {
        if (airborne[player] > PATIENCE)
        {
            return 0;
        }
        return idle[player] > PATIENCE ? 1 : 2;
    }

    /**
     * Count the steps of the heroes out of the picture of their camera and at the edge, after its move.
     */
    void watch()
    {
        for (int player = 0; player < away.length; player++)
        {
            final StageCamera camera = play.getCamera(player);
            final boolean there = play.getTeam().isFollowed(player);
            away[player] = there && isOut(camera, player) ? away[player] + 1 : 0;
            final boolean holds = there && !camera.isForced() && isHeld(player);
            held[player] = holds ? held[player] + 1 : Math.max(0, held[player] - 1);
        }
    }

    /**
     * Tell if a hero is out of the picture of the original.
     * 
     * @param camera The camera.
     * @param player The index of the player.
     * @return {@code true} if nothing of him is in it.
     */
    private boolean isOut(StageCamera camera, int player)
    {
        final int line = getLine(player);
        final int column = getX(player) >> FRACTION;
        return line <= camera.getScreenY() + StageCamera.TOP
               || line - HEIGHT >= camera.getScreenY() + StageCamera.BOTTOM
               || column + StageLevel.HERO_MIDDLE <= camera.getScreenX()
               || column >= camera.getScreenX() + StageCamera.RIGHT;
    }

    /**
     * Tell if a hero holds at the edge another one who walks away from him, and does not walk away himself.
     * 
     * @param player The index of the player who holds.
     * @return {@code true} if he does.
     */
    private boolean isHeld(int player)
    {
        boolean holds = false;
        for (int other = 0; other < held.length; other++)
        {
            if (other != player && play.getTeam().isFollowed(other))
            {
                final double distance = play.getPlace(other).getX() - play.getPlace(player).getX();
                final int way = distance > 0.0 ? 1 : -1;
                holds |= Math.abs(distance) >= PlayCameras.SPAN - Scale.toMeters(1.0)
                         && getWay(other) == way
                         && getWay(player) != -way;
            }
        }
        return holds;
    }

    /**
     * Find a hero to bring back: out of the picture or holding another one for {@value #LOST} steps.
     * 
     * @return The index of his player, {@link #NOBODY} for none.
     */
    int findLost()
    {
        int lost = NOBODY;
        for (int player = away.length - 1; player >= 0; player--)
        {
            if (away[player] >= LOST || held[player] >= LOST)
            {
                lost = player;
            }
        }
        return lost;
    }

    /**
     * Tell if a player gives an order to his hero.
     * 
     * @param player The index of the player.
     * @return {@code true} if he does.
     */
    private boolean isOrdered(int player)
    {
        final InputState input = play.getSimulation().getInput(player);
        final boolean stick = getWay(player) != 0 || input.isDown(Actions.UP) || input.isDown(Actions.DOWN);
        return stick || input.isDown(Actions.JUMP) || input.isDown(Actions.ATTACK);
    }

    /**
     * Get the way a player walks.
     * 
     * @param player The index of the player.
     * @return 1 to the right, -1 to the left, 0 for none.
     */
    private int getWay(int player)
    {
        final InputState input = play.getSimulation().getInput(player);
        final int left = input.isDown(Actions.LEFT) ? -1 : 0;
        return input.isDown(Actions.RIGHT) ? 1 : left;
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

    /**
     * Get the column of a hero.
     * 
     * @param player The index of the player.
     * @return {@code heroX}, 16.16 pixels.
     */
    private int getX(int player)
    {
        return HeroPlace.getX(play.getPlace(player));
    }

    /**
     * Get the line of the feet of a hero as he is drawn: under his hands when he hangs.
     * 
     * @param player The index of the player.
     * @return The line, pixels from the top of the map.
     */
    private int getLine(int player)
    {
        final int line = HeroPlace.getLine(play.getPlace(player).getY(), play.getPlace(player).getHeight());
        return play.getStage().getHeightPixels() - line + ClimbOffset.get(getHero(player));
    }
}
