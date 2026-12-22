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
package com.b3dgs.lionheart.convert.underworld;

import java.util.List;
import java.util.stream.Stream;

/**
 * An actor of the old remake as a sheet of the game (docs/remake/underworld.md, "Actors"): the cells of its picture,
 * then the same turned to the other side for an actor that looks both ways, and its animations.
 * 
 * @param name The name of the sheet, by behaviour.
 * @param picture The picture, under {@code original/underworld}, without extension.
 * @param columns The columns of the picture.
 * @param rows The rows of the picture.
 * @param turned {@code true} to add the cells turned to the other side.
 * @param animations The animations.
 */
record OldActor(String name, String picture, int columns, int rows, boolean turned, List<Animation> animations)
{
    /** Name of the animation of an actor that has one. */
    private static final String STAR = "star";
    /** Name of the move, to the side of the picture: the right, but for the boss. */
    private static final String MOVE = "move";
    /** Name of the move to the other side. */
    private static final String MOVE_LEFT = "move-2";
    /** Name of the turn, from the right to the left. */
    private static final String TURN = "turn";
    /** Name of the turn from the left to the right. */
    private static final String TURN_LEFT = "turn-2";
    /** Name of the hop to the right, then of its fall. */
    private static final String JUMP = "jump";
    /** Folder of the actors. */
    private static final String ENTITY = "entity/";
    /** Folder of the effects. */
    private static final String EFFECT = "effect/";

    // CHECKSTYLE OFF: MagicNumber|MultipleStringLiterals
    /** The actors of the stages, in the order of their numbers in a stage. */
    static final List<OldActor> ALL = List.of(new OldActor("dropping-climber",
                                                           ENTITY + "SeaUrchin",
                                                           7,
                                                           4,
                                                           true,
                                                           List.of(Animation.loop(MOVE, 4, range(1, 6)),
                                                                   Animation.loop(MOVE_LEFT, 4, range(29, 34)),
                                                                   Animation.loop("move-3", 4, range(15, 20)),
                                                                   Animation.loop("move-4", 4, range(43, 48)),
                                                                   Animation.once(TURN, 5, 14, 0),
                                                                   Animation.once(TURN_LEFT, 5, 42, 28))),
                                              new OldActor("tide-swimmer",
                                                           ENTITY + "Turtle",
                                                           7,
                                                           2,
                                                           true,
                                                           List.of(Animation.loop(MOVE, 4, swing(0, 8)),
                                                                   Animation.loop(MOVE_LEFT, 4, swing(14, 22)),
                                                                   Animation.turn(TURN, 9),
                                                                   Animation.turn(TURN_LEFT, 23),
                                                                   Animation.once(JUMP, 1, 10),
                                                                   Animation.once("jump-2", 1, 24),
                                                                   Animation.once("jump-3", 1, 3),
                                                                   Animation.once("jump-4", 1, 17))),
                                              new OldActor("tide-swimmer-2",
                                                           ENTITY + "Fish",
                                                           4,
                                                           4,
                                                           true,
                                                           List.of(Animation.loop(MOVE, 4, swing(0, 5)),
                                                                   Animation.loop(MOVE_LEFT, 4, swing(16, 21)),
                                                                   Animation.turn(TURN, 6),
                                                                   Animation.turn(TURN_LEFT, 22))),
                                              new OldActor("sinking-platform",
                                                           ENTITY + "Floater1",
                                                           3,
                                                           1,
                                                           false,
                                                           List.of(Animation.loop(STAR, 5, swing(0, 2)))),
                                              new OldActor("sinking-platform-2",
                                                           ENTITY + "Floater2",
                                                           3,
                                                           1,
                                                           false,
                                                           List.of(Animation.loop(STAR, 7, swing(0, 2)))),
                                              new OldActor("path-platform",
                                                           ENTITY + "Floater1",
                                                           3,
                                                           1,
                                                           false,
                                                           List.of(Animation.once(MOVE, 1, 0))),
                                              new OldActor("pickup",
                                                           ENTITY + "Talisment",
                                                           4,
                                                           2,
                                                           false,
                                                           List.of(Animation.loop(STAR, 3, range(0, 7)))),
                                              new OldActor("pickup-2",
                                                           ENTITY + "PotionLittle",
                                                           4,
                                                           2,
                                                           false,
                                                           List.of(Animation.loop(STAR, 4, range(0, 7)))),
                                              new OldActor("pickup-3",
                                                           ENTITY + "PotionBig",
                                                           4,
                                                           2,
                                                           false,
                                                           List.of(Animation.loop(STAR, 4, range(0, 7)))),
                                              new OldActor("pickup-4",
                                                           ENTITY + "Life",
                                                           4,
                                                           2,
                                                           false,
                                                           List.of(Animation.loop(STAR, 3, range(0, 7)))),
                                              new OldActor("explosion",
                                                           EFFECT + "ExplodeBig",
                                                           5,
                                                           4,
                                                           false,
                                                           List.of(Animation.once(STAR, 2, range(0, 19)))),
                                              new OldActor("explosion-2",
                                                           EFFECT + "ExplodeLittle",
                                                           5,
                                                           2,
                                                           false,
                                                           List.of(Animation.once(STAR, 2, range(0, 9)))),
                                              new OldActor("explosion-3",
                                                           EFFECT + "Taken",
                                                           4,
                                                           2,
                                                           false,
                                                           List.of(Animation.once(STAR, 3, range(0, 7)))));
    /** The actors of the stage of the boss alone, their numbers after the others: the boss, then its bubbles. */
    static final List<OldActor> BOSS = List.of(new OldActor("pit-boss",
                                                            "boss/Boss",
                                                            5,
                                                            2,
                                                            true,
                                                            List.of(Animation.loop(MOVE, 4, range(0, 9)),
                                                                    Animation.loop(MOVE_LEFT, 4, range(10, 19)))),
                                               new OldActor("aimed-bubble",
                                                            "boss/Bubble",
                                                            6,
                                                            2,
                                                            false,
                                                            List.of(Animation.once(STAR, 4, range(0, 11)),
                                                                    Animation.loop(MOVE, 4, swing(9, 11)))));
    // CHECKSTYLE ON: MagicNumber|MultipleStringLiterals

    /**
     * Get the actors of every stage and those of the stage of the boss.
     * 
     * @return The actors, in the order of their numbers in this stage.
     */
    static List<OldActor> getWithBoss()
    {
        return Stream.concat(ALL.stream(), BOSS.stream()).toList();
    }

    /**
     * Get frames in a row.
     * 
     * @param first The first frame.
     * @param last The last frame.
     * @return The frames.
     */
    private static int[] range(int first, int last)
    {
        return java.util.stream.IntStream.rangeClosed(first, last).toArray();
    }

    /**
     * Get frames in a row and back, without the ends twice.
     * 
     * @param first The first frame.
     * @param last The last frame.
     * @return The frames.
     */
    private static int[] swing(int first, int last)
    {
        final int count = last - first;
        return java.util.stream.IntStream.range(0, 2 * count)
                                         .map(i -> i <= count ? first + i : last - (i - count))
                                         .toArray();
    }

    /**
     * An animation.
     * 
     * @param name The name.
     * @param loop {@code true} if it goes on.
     * @param frames The cells.
     * @param steps The steps of each cell.
     */
    record Animation(String name, boolean loop, List<Integer> frames, List<Integer> steps)
    {
        /** Steps of the five pictures of a turn: 17 together, 0.3 picture per step. */
        private static final List<Integer> TURN_STEPS = List.of(3, 4, 3, 4, 3);

        /**
         * Create an animation that goes on.
         * 
         * @param name The name.
         * @param steps The steps of each cell.
         * @param frames The cells.
         * @return The animation.
         */
        static Animation loop(String name, int steps, int... frames)
        {
            return new Animation(name, true, box(frames), java.util.Collections.nCopies(frames.length, steps));
        }

        /**
         * Create an animation played once.
         * 
         * @param name The name.
         * @param steps The steps of each cell.
         * @param frames The cells.
         * @return The animation.
         */
        static Animation once(String name, int steps, int... frames)
        {
            return new Animation(name, false, box(frames), java.util.Collections.nCopies(frames.length, steps));
        }

        /**
         * Create a turn.
         * 
         * @param name The name.
         * @param first The first of its cells.
         * @return The animation.
         */
        static Animation turn(String name, int first)
        {
            return new Animation(name, false, box(range(first, first + TURN_STEPS.size() - 1)), TURN_STEPS);
        }

        /**
         * Get the cells as a list.
         * 
         * @param frames The cells.
         * @return The list.
         */
        private static List<Integer> box(int[] frames)
        {
            return java.util.Arrays.stream(frames).boxed().toList();
        }
    }
}
