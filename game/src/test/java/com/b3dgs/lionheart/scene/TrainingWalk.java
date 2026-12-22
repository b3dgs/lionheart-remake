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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

import com.b3dgs.lionengine.graphics.ImageCache;
import com.b3dgs.lionengine.graphics.SheetGroup;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.ActionFrame;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.testsupport.RecordingBackend;
import com.b3dgs.lionheart.core.Event;
import com.b3dgs.lionheart.core.EventKind;
import com.b3dgs.lionheart.hero.Hero;
import com.b3dgs.lionheart.input.Actions;
import com.b3dgs.lionheart.menu.GameMode;
import com.b3dgs.lionheart.stage.StageHint;
import com.b3dgs.lionheart.stage.StoryFile;
import com.b3dgs.lionheart.stage.StoryIndex;
import com.b3dgs.lionheart.strings.Strings;
import com.b3dgs.lionheart.view.ViewSize;

/**
 * The stage of the training played headless by one hero with the moves its places teach: the actions held, the hints
 * met, the strokes that hit. Places in cells of the level, y upwards.
 */
final class TrainingWalk implements AutoCloseable
{
    /** The resources of the game. */
    static final Resources RESOURCES = Game.createResources();
    /** Most steps of a move. */
    private static final int MOST = 1500;
    /** Steps the jump is held to go as high as it can. */
    private static final int LONG = 26;
    /** Type of the enemy of the fight. */
    private static final int ENEMY = 7;
    /** Distance of the enemy when the hero strikes, cells. */
    private static final double REACH = 3.2;

    /** The play. */
    private final StagePlay play;
    /** The hints shown. */
    private final TrainingHints shown;
    /** The actions of the player. */
    private final List<ActionFrame> inputs = List.of(new ActionFrame(Actions.LIST));
    /** The actions held. */
    private final boolean[] hold = new boolean[Actions.LIST.size()];
    /** The actions held in the step before. */
    private final boolean[] held = new boolean[Actions.LIST.size()];
    /** The keys of the texts of the hints met, in order, an empty one for a place without hint. */
    private final List<String> hints = new ArrayList<>();
    /** The objects struck since the last call. */
    private final List<Long> struck = new ArrayList<>();
    /** The changes of the actions held: the step, the name, 1 when pressed. */
    private final List<String> changes = new ArrayList<>();
    /** The steps played. */
    private int steps;

    /**
     * Load the stage of the training.
     */
    TrainingWalk()
    {
        super();

        play = new StagePlay(RESOURCES,
                             new SheetGroup(new ImageCache(RESOURCES, new RecordingBackend())),
                             StageStart.of(getStage()),
                             Actions.createPlayers(1),
                             PlayTouch.split(new ViewSize(320, 240), 1),
                             Strings.load(RESOURCES, Strings.REFERENCE));
        shown = TrainingHints.of(play);
        play.getSimulation().getEvents().addListener(this::hear);
        meet();
    }

    /**
     * Get the stage of the training, as the mode finds it.
     * 
     * @return The key of the stage file.
     */
    static ResourceKey getStage()
    {
        final StoryFile story = StoryFile.load(RESOURCES, StoryIndex.getKey(GameMode.TRAINING.getId()));
        return story.getStage(story.start()).stage();
    }

    /**
     * Keep the object of a stroke that hits.
     * 
     * @param event The event.
     */
    private void hear(Event event)
    {
        if (event.getKind() == EventKind.HIT && play.getActors().exists(event.getTarget()))
        {
            struck.add(Long.valueOf(event.getTarget()));
        }
    }

    /**
     * Keep the hint of this step if it is a new one.
     */
    private void meet()
    {
        final StageHint hint = getHint();
        final String key = hint == null ? "" : hint.text();
        if (hints.isEmpty() || !hints.get(hints.size() - 1).equals(key))
        {
            hints.add(key);
        }
    }

    /**
     * Get the play.
     * 
     * @return The play.
     */
    StagePlay play()
    {
        return play;
    }

    /**
     * Get the hint shown to the player.
     * 
     * @return The hint, {@code null} for none.
     */
    StageHint getHint()
    {
        return shown.get(0);
    }

    /**
     * Get the hero.
     * 
     * @return The hero.
     */
    Hero hero()
    {
        return play.getHeroes().get(play.getHero(0));
    }

    /**
     * Get the middle of the hero.
     * 
     * @return The place, cells.
     */
    double x()
    {
        return play.getPlace(0).getX();
    }

    /**
     * Get the feet of the hero.
     * 
     * @return The height, cells.
     */
    double feet()
    {
        return play.getPlace(0).getY() - play.getPlace(0).getHeight() / 2.0;
    }

    /**
     * Get the hints met.
     * 
     * @return The keys of their texts in order, an empty one for a place without hint.
     */
    List<String> getHints()
    {
        return hints;
    }

    /**
     * Get the changes of the actions held.
     * 
     * @return A line per change.
     */
    List<String> getChanges()
    {
        return changes;
    }

    /**
     * Take the objects struck since the last call.
     * 
     * @return The objects, one per hit.
     */
    List<Long> takeStruck()
    {
        final List<Long> taken = List.copyOf(struck);
        struck.clear();
        return taken;
    }

    /**
     * Hold these actions and no other in the next steps.
     * 
     * @param actions The actions.
     * @return This walk.
     */
    TrainingWalk hold(Action... actions)
    {
        Arrays.fill(hold, false);
        for (final Action action : actions)
        {
            hold[action.id()] = true;
        }
        return this;
    }

    /**
     * Run steps with the actions held.
     * 
     * @param count The steps.
     * @return This walk.
     */
    TrainingWalk step(int count)
    {
        for (int i = 0; i < count; i++)
        {
            final ActionFrame input = inputs.get(0);
            input.clear();
            for (final Action action : Actions.LIST)
            {
                final int id = action.id();
                input.setDigital(action, hold[id], hold[id] && !held[id], !hold[id] && held[id]);
                if (hold[id] != held[id])
                {
                    changes.add(steps + " " + action.name() + " " + hold[id]);
                }
                held[id] = hold[id];
            }
            if (play.step(inputs))
            {
                shown.step();
            }
            steps++;
            meet();
        }
        return this;
    }

    /**
     * Run steps with the actions held until something happens.
     * 
     * @param what What is awaited, for the message of the failure.
     * @param condition The condition.
     * @return This walk.
     */
    TrainingWalk until(String what, BooleanSupplier condition)
    {
        int count = 0;
        while (!condition.getAsBoolean())
        {
            assertTrue(count < MOST, () -> what + " at " + x() + ", " + feet());
            step(1);
            count++;
        }
        return this;
    }

    /**
     * Run to the right until a place, then stop.
     * 
     * @param to The place, cells.
     * @return This walk.
     */
    TrainingWalk run(double to)
    {
        hold(Actions.RIGHT).until("runs to " + to, () -> x() >= to);
        return hold().until("stops", () -> Double.compare(hero().getSpeedX(), 0.0) == 0);
    }

    /**
     * Jump as high as he can until he lands or hangs.
     * 
     * @param actions The actions held with the jump and after it.
     * @return This walk.
     */
    TrainingWalk jump(Action... actions)
    {
        final Action[] all = Arrays.copyOf(actions, actions.length + 1);
        all[actions.length] = Actions.JUMP;
        hold(all).step(LONG);
        return hold(actions).until("lands", () -> !hero().isInAir());
    }

    /**
     * Go through the hole, the edge, the slopes and the rope, from the start to the bank of the swords.
     * 
     * @return This walk.
     */
    TrainingWalk cross()
    {
        hold(Actions.RIGHT).until("the step", () -> x() >= 42.0).jump(Actions.RIGHT);
        until("the hole", () -> x() >= 56.8).jump(Actions.RIGHT);
        assertTrue(feet() > 10.9, () -> "over the hole, not in it: " + feet());
        climb().run(125.0).jump();
        assertTrue(hero().isHanging(), "at the rope");
        hold(Actions.RIGHT).until("the bank", () -> x() >= 141.5).hold().step(20);
        assertTrue(hero().isHanging(), "still at the rope");
        return hold(Actions.DOWN).step(1).hold().until("lets go", () -> !hero().isInAir());
    }

    /**
     * Climb the edge.
     * 
     * @return This walk.
     */
    TrainingWalk climb()
    {
        run(78.2).jump();
        assertTrue(hero().isAtLedge(), () -> "at the edge at " + x() + ", " + feet());
        return hold().step(5).hold(Actions.UP).until("climbs", () -> !hero().isHanging() && !hero().isClimbing())
                     .hold().step(1);
    }

    /**
     * Get the enemy of the fight.
     * 
     * @return The object, -1 when there is none.
     */
    long getEnemy()
    {
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long id = play.getActors().getOrdered(i);
            if (play.getActors().exists(id) && play.getActors().get(id).getType() == ENEMY)
            {
                return id;
            }
        }
        return -1;
    }

    /**
     * Fight in the hollow: on guard, a forward stroke each time the enemy comes near, until it dies.
     * 
     * @return This walk.
     */
    TrainingWalk fight()
    {
        hold(Actions.RIGHT).until("the hollow", () -> x() >= 208.0 && !hero().isInAir());
        assertTrue(getEnemy() >= 0, "the enemy is there");
        int count = 0;
        while (getEnemy() >= 0)
        {
            final double distance = play.getActors().getCenterX(getEnemy()) - x();
            final Action side = distance > 0.0 ? Actions.RIGHT : Actions.LEFT;
            if (Math.abs(distance) < REACH && count % 3 != 0)
            {
                hold(Actions.ATTACK, side);
            }
            else
            {
                hold(Actions.ATTACK);
            }
            step(1);
            count++;
            assertTrue(count < MOST, "beaten");
        }
        return hold().step(20);
    }

    /**
     * Leave the hollow and go to the exit.
     * 
     * @return This walk.
     */
    TrainingWalk leave()
    {
        run(226.0).jump(Actions.RIGHT);
        return until("the exit", play::isEnded);
    }

    @Override
    public void close()
    {
        play.close();
    }
}
