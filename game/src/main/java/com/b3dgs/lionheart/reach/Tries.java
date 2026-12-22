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
package com.b3dgs.lionheart.reach;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;

/**
 * What a search tries from a state: each option holds its actions for {@value #PARTS} parts of {@value #PART} steps, on
 * a play of its own, the route to the state played again before. The state after each part is one more state, so a jump
 * is also tried shorter.
 */
final class Tries
{
    /** Steps of a part of a hold. */
    private static final int PART = 6;
    /** Parts of a hold tried at once. */
    private static final int PARTS = 8;
    /** Steps after which the same state is new again: what options around him is elsewhere. */
    private static final int LATER = 50;
    /** Times the same state is new again. */
    private static final int AGAIN = 4;
    /** Parts of a meter told apart in a state. */
    private static final double FINE = 2.0;
    /** Speed told apart in a state, m/s. */
    private static final double QUICK = Scale.toSpeed(1.5);
    /** Factor of the numbers put together in a key. */
    private static final long PRIME = 1009L;
    /** Points of the actors around the hero told apart in a state. */
    private static final int FOES = 128;
    /** Distance to the place from which the end at rest is tried, meters. */
    private static final double BESIDE = 1.0;
    /** The actions released to be pressed again by the next hold. */
    private static final int PRESSED = Hold.bit(Actions.JUMP) | Hold.bit(Actions.ATTACK);
    /** The options. */
    static final int[] OPTIONS =
    {
        keys(Actions.RIGHT), keys(Actions.RIGHT, Actions.JUMP), keys(Actions.LEFT), keys(Actions.LEFT, Actions.JUMP),
        keys(Actions.JUMP), keys(), keys(Actions.DOWN), keys(Actions.RIGHT, Actions.ATTACK), keys(Actions.ATTACK),
        keys(Actions.LEFT, Actions.ATTACK), keys(Actions.DOWN, Actions.ATTACK)
    };

    /**
     * Get the keys of actions.
     * 
     * @param actions The actions.
     * @return The keys, a bit each.
     */
    private static int keys(Action... actions)
    {
        return Hold.of(1, actions).keys();
    }

    /** Creates a play at the start. */
    private final Supplier<Run> runs;
    /** The goal. */
    private final Goal goal;
    /** The budget. */
    private final Budget budget;
    /** The way left. */
    private final Field field;

    /**
     * Create the tries of a search.
     * 
     * @param runs Creates a play with the hero at rest at the start.
     * @param goal The goal.
     * @param budget The budget.
     */
    Tries(Supplier<Run> runs, Goal goal, Budget budget)
    {
        super();

        this.runs = runs;
        this.goal = goal;
        this.budget = budget;
        try (Run run = runs.get())
        {
            field = new Field(run.getPlay().getStage(), goal);
        }
    }

    /**
     * Get the state of the start.
     * 
     * @return The state.
     */
    Node start()
    {
        try (Run run = runs.get())
        {
            return create(null, List.of(), run);
        }
    }

    /**
     * Hold an option from a state.
     * 
     * @param from The state.
     * @param option The actions held.
     * @return The state after each part, until a life is lost, the stage ends or the goal is met.
     */
    List<Node> extend(Node from, int option)
    {
        final List<Node> nodes = new ArrayList<>();
        try (Run run = runs.get())
        {
            run.play(from.getRoute());
            final int first = option & ~(run.getKeys() & PRESSED);
            Node node = from;
            for (int part = 0; part < PARTS && node != null; part++)
            {
                node = extend(node, run, part == 0 ? first : option, option);
                if (node != null)
                {
                    nodes.add(node);
                    node = node.met() ? null : node;
                }
            }
        }
        return nodes;
    }

    /**
     * Hold an option for a part.
     * 
     * @param from The state before.
     * @param run The run, there.
     * @param first The actions held in the first step.
     * @param option The actions held in the next steps.
     * @return The state after the part, {@code null} for none: over, or out of the budget.
     */
    private Node extend(Node from, Run run, int first, int option)
    {
        final List<Hold> holds = new ArrayList<>();
        for (int step = 0; step < PART; step++)
        {
            final int keys = step == 0 ? first : option;
            run.step(keys);
            holds.add(new Hold(keys, 1));
            if (!goal.isRest() && goal.isMet(run))
            {
                break;
            }
            if (run.isOver() || run.getHurts() > budget.hurts() || run.getSteps() > budget.steps())
            {
                return null;
            }
        }
        return create(from, new Route(holds).holds(), run);
    }

    /**
     * Create the state of a run.
     * 
     * @param parent The state before.
     * @param holds The holds from it.
     * @param run The run.
     * @return The state.
     */
    private Node create(Node parent, List<Hold> holds, Run run)
    {
        final Hero hero = run.getHero();
        final int foes = run.getFoes();
        final int cell = (int) ((Math.floor(run.getX()) * PRIME + Math.floor(run.getFeet())) * FOES + foes % FOES);
        long key = Math.round(run.getX() * FINE) * PRIME + Math.round(run.getFeet() * FINE);
        key = key * PRIME + Math.round(hero.getSpeedX() / QUICK);
        if (hero.isInAir())
        {
            key = key * PRIME + Math.round(hero.getSpeedY() / QUICK);
            key = key * 2 + (run.getKeys() & Hold.bit(Actions.JUMP)) / Hold.bit(Actions.JUMP);
        }
        else
        {
            key = key * PRIME * 2;
        }
        int pose = 0;
        for (final boolean flag : new boolean[]
        {
            hero.isInAir(), hero.isHanging(), hero.isClimbing(), hero.isKneeling()
        })
        {
            pose = pose * 2 + (flag ? 1 : 0);
        }
        key = ((key * PRIME + pose) * AGAIN + run.getSteps() / LATER % AGAIN) * FOES + foes % FOES;
        final boolean beside = goal.isRest() && run.isStanding() && goal.isLevel(run)
                               && Math.abs(goal.getAside(run)) <= BESIDE;
        return new Node(parent,
                        holds,
                        run.getSteps(),
                        key,
                        cell,
                        field.getLeft(run),
                        run.getHurts(),
                        beside,
                        goal.isMet(run));
    }
}
