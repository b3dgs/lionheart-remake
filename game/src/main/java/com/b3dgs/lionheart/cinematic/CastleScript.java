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
package com.b3dgs.lionheart.cinematic;

/**
 * The hero walks to the dragon in the castle and climbs on it (specs/cinematics.md 5):
 * one pass per frame, pass p shown at the frame of pass 0 + p.
 * 
 * <p>
 * Pictures: the castle, the hero, the doorway, the wing and the head of the dragon. Tables: {@code walk} (frame of
 * pass 0, x of the hero, its speed, the x where it stops, in sixteenths of a pixel, its y, its move when it climbs),
 * {@code states} (passes of the wait, of the turn of the head, of the climb), {@code walking}, {@code waiting},
 * {@code climbing} (the pictures of the hero read in each state: the first loops, the others stay on their last),
 * {@code periods} (passes of a picture in the three states, then the first count), {@code firsts} (picture set at
 * once by the wait and by the climb), {@code dragon} and {@code turn} (pairs of the wing and the head), 
 * {@code dragon-timing} (first pass of the first list, passes of a pair), {@code places} (x and y of the wing, the
 * head, the doorway), {@code view} (passes before the view moves, then the pixels it moves, one per pass).
 * </p>
 */
final class CastleScript implements Script
{
    /** State: the hero walks. */
    private static final int WALKS = 0;
    /** State: the hero waits. */
    private static final int WAITS = 1;
    /** State: the dragon turns its head. */
    private static final int TURNS = 2;
    /** State: the hero climbs. */
    private static final int CLIMBS = 3;
    /** Shift from sixteenths to pixels. */
    private static final int SIXTEENTHS = 4;
    /** Index of the first count in the periods. */
    private static final int FIRST_COUNT = 3;
    /** Index of the speed of the hero in the walk. */
    private static final int SPEED = 2;
    /** Index of the x where the hero stops in the walk. */
    private static final int STOP = 3;
    /** Index of the period of the climb in the periods. */
    private static final int CLIMB_PERIOD = 2;
    /** Index of the wing of the dragon in the pictures. */
    private static final int WING = 3;
    /** Index of the head of the dragon in the pictures. */
    private static final int HEAD = 4;
    /** Index of the y of the head in the places. */
    private static final int HEAD_Y = 3;
    /** Table of the first pictures of the wait and the climb. */
    private static final String FIRSTS = "firsts";
    /** Index of the y of the hero in the walk. */
    private static final int HERO_Y = 4;
    /** Index of the climb in the walk. */
    private static final int CLIMB = 5;
    /** Index of the doorway in the places. */
    private static final int DOORWAY = 4;
    /** Table of the walk. */
    private static final String WALK = "walk";
    /** Table of the states. */
    private static final String STATES = "states";
    /** Table of the periods. */
    private static final String PERIODS = "periods";
    /** Table of the places. */
    private static final String PLACES = "places";
    /** Table of the timing of the dragon. */
    private static final String DRAGON_TIMING = "dragon-timing";
    /** Table of the view. */
    private static final String VIEW = "view";

    /** The scene. */
    private final ScriptContext context;
    /** The pictures read in each state, the turn reading none. */
    private final int[][] lists;
    /** The x of the hero, sixteenths. */
    private int heroX;
    /** The state. */
    private int state;
    /** The first pass of the state. */
    private int stateStart;
    /** The picture of the hero. */
    private int picture;
    /** The next picture read in the list of the state. */
    private int next;
    /** The count of the pictures. */
    private int count;
    /** The pass where the dragon turns back, 0 before. */
    private int turn;
    /** The pass shown. */
    private int pass;

    /**
     * Create the script.
     * 
     * @param context The scene.
     */
    CastleScript(ScriptContext context)
    {
        super();

        this.context = context;
        final SceneData scene = context.scene();
        lists = new int[][]
        {
            scene.table("walking"), scene.table("waiting"), new int[0], scene.table("climbing")
        };
        heroX = scene.value(WALK, 1);
        count = scene.value(PERIODS, FIRST_COUNT);
    }

    /**
     * Get a number of a table of the scene.
     * 
     * @param table The table.
     * @param index The index.
     * @return The number.
     */
    private int value(String table, int index)
    {
        return context.scene().value(table, index);
    }

    /**
     * Run a pass (specs/cinematics.md 5).
     * 
     * @param p The pass, from 1.
     */
    private void run(int p)
    {
        if (state == WALKS)
        {
            heroX += value(WALK, SPEED);
            if (heroX >= value(WALK, STOP))
            {
                change(WAITS, p + 1);
            }
        }
        else if (state != CLIMBS && p >= stateStart + value(STATES, state - 1))
        {
            change(state + 1, p);
        }
        if (state != TURNS)
        {
            count--;
            if (count < 0)
            {
                readPicture();
            }
        }
    }

    /**
     * Read the next picture of the list of the state, and add the period of the state to the count.
     */
    private void readPicture()
    {
        final int[] list = lists[state];
        if (next < list.length)
        {
            picture = list[next];
            next++;
        }
        if (state == WALKS && next >= list.length)
        {
            next = 0;
        }
        count += value(PERIODS, state == CLIMBS ? CLIMB_PERIOD : state);
    }

    /**
     * Change of state: the wait and the climb set their first picture at once, the count goes on.
     * 
     * @param to The new state.
     * @param p The first pass of the new state.
     */
    private void change(int to, int p)
    {
        if (state == WAITS)
        {
            final int period = value(DRAGON_TIMING, 1);
            final int first = value(DRAGON_TIMING, 0);
            turn = first + ((p - first) / period + 1) * period;
        }
        state = to;
        stateStart = p;
        next = 0;
        if (to == WAITS)
        {
            picture = value(FIRSTS, 0);
        }
        else if (to == CLIMBS)
        {
            picture = value(FIRSTS, 1);
            heroX += value(WALK, CLIMB);
        }
    }

    @Override
    public void step(int frame)
    {
        final int shown = frame - value(WALK, 0);
        final int last = getWalkPasses() + value(STATES, 0) + value(STATES, 1) + value(STATES, 2);
        while (pass < shown && pass < last)
        {
            pass++;
            run(pass);
        }
    }

    /**
     * Add the castle, with as many columns at each side of the screen as its picture has on both: the view then moves
     * less, or not at all.
     * 
     * @param shot The shot.
     * @param context The scene, its first picture the castle.
     * @param view The left of the view of the original in the castle.
     * @return The left of the screen in the castle.
     */
    static int addCastle(Shot shot, ScriptContext context, int view)
    {
        final Picture castle = context.picture(0);
        final int free = castle.width() - CinematicDrawing.WIDTH;
        final int margin = Math.min(context.margin(), free / 2);
        final int left = Math.clamp(view, margin, free - margin);
        shot.setMargin(margin);
        shot.add(Draw.of(castle, 0, -margin, 0)
                     .source(left - margin, 0, CinematicDrawing.WIDTH + 2 * margin, castle.height()));
        return left;
    }

    /**
     * Get the passes of the walk: until the hero reaches the x where it stops.
     * 
     * @return The passes.
     */
    int getWalkPasses()
    {
        return (value(WALK, STOP) - value(WALK, 1) + value(WALK, SPEED) - 1) / value(WALK, SPEED);
    }

    /**
     * Get the pair of the dragon at the pass shown.
     * 
     * @return The picture of the wing, then of the head.
     */
    int[] getDragon()
    {
        final int period = value(DRAGON_TIMING, 1);
        final int first = value(DRAGON_TIMING, 0);
        final int[] pairs;
        final int index;
        if (turn > 0 && pass >= turn)
        {
            pairs = context.scene().table("turn");
            index = (pass - turn) / period;
        }
        else if (pass >= first)
        {
            pairs = context.scene().table("dragon");
            index = (pass - first) / period;
        }
        else
        {
            return new int[2];
        }
        final int pair = Math.min(index, pairs.length / 2 - 1) * 2;
        return new int[]
        {
            pairs[pair], pairs[pair + 1]
        };
    }

    /**
     * Get the left of the view in the castle.
     * 
     * @return The left, pixels.
     */
    int getView()
    {
        return Math.clamp((long) pass - value(VIEW, 0), 0, value(VIEW, 1));
    }

    /**
     * Get the picture of the hero.
     * 
     * @return The picture.
     */
    int getPicture()
    {
        return picture;
    }

    /**
     * Get the x of the hero.
     * 
     * @return The left, pixels in the castle.
     */
    int getHeroX()
    {
        return heroX >> SIXTEENTHS;
    }

    /**
     * Get the pass shown.
     * 
     * @return The pass.
     */
    int getPass()
    {
        return pass;
    }

    @Override
    public void draw(Shot shot)
    {
        final int view = addCastle(shot, context, getView());
        final int[] dragon = getDragon();
        shot.add(Draw.of(context.picture(WING), dragon[0], value(PLACES, 0) - view, value(PLACES, 1)));
        shot.add(Draw.of(context.picture(HEAD), dragon[1], value(PLACES, 2) - view, value(PLACES, HEAD_Y)));
        shot.add(Draw.of(context.picture(1), picture, getHeroX() - view, value(WALK, HERO_Y)));
        shot.add(Draw.of(context.picture(2), 0, value(PLACES, DOORWAY) - view, value(PLACES, DOORWAY + 1)));
    }
}
