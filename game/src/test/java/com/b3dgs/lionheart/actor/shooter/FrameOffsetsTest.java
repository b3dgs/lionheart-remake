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
package com.b3dgs.lionheart.actor.shooter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.traits.Collidable;
import com.b3dgs.lionengine.traits.Transformable;
import com.b3dgs.lionheart.actor.Actor;
import com.b3dgs.lionheart.actor.ActorAnimation;
import com.b3dgs.lionheart.actor.ActorFixture;
import com.b3dgs.lionheart.actor.ActorKind;
import com.b3dgs.lionheart.actor.ActorSet;
import com.b3dgs.lionheart.actor.Placed;
import com.b3dgs.lionheart.actor.PlacedArea;
import com.b3dgs.lionheart.actor.PlacementFile;
import com.b3dgs.lionheart.actor.catalog.ActorCatalog;
import com.b3dgs.lionheart.core.Scale;
import com.b3dgs.lionheart.scene.Game;
import com.b3dgs.lionheart.stage.StageFile;

/**
 * Test the actors of the game files whose pictures are not drawn at the same place of their cell in every pose, a pose
 * to the right above all: the picture and the box follow the offset of the frame shown (objects.md, "GetOffset").
 */
final class FrameOffsetsTest
{
    /** The resources. */
    private static final Resources RESOURCES = Game.createResources();
    /** Tolerance of the places, meters. */
    private static final double EPSILON = 1.0E-6;
    /** Steps of a run: the phases of each actor. */
    private static final int STEPS = 1500;
    /** Steps of the hero from the left of the actor to its right and back. */
    private static final int TURN = 250;
    /** Type of the platform that a stroke freezes: it shakes before it turns again. */
    private static final int FREEZABLE = 2;
    /** Type of the hooded fighter: his jump, the hop of his rule, is added to the offset of the frame. */
    private static final int DUELIST = 41;
    /** Type of the guard of the airship: the first record is the helmsman, who waits for a stroke. */
    private static final int GUARD = 76;
    /** Feet of the hero before the guard, who ignores a hero much lower, meters. */
    private static final double GUARD_FEET = 4.0;
    /** Feet of the hero under the actor, meters. */
    private static final double LOW = -1.5;
    /** Left of the actor in the view, meters. */
    private static final double LEFT = 9.0;
    /** Top of the actor in the view, meters. */
    private static final double TOP = 8.0;
    /** Greatest distance of the hero from the actor, meters. */
    private static final double SIDE = 12.0;
    /** Columns of the shot of the timed shooter of world 1 by direction, pixels right of its position. */
    private static final int[] SHOT_X =
    {
        -1, 2, 6, 10, 15, 20, 24, 25
    };

    /** The kinds of the stage. */
    private ActorSet set;
    /** The play. */
    private ActorFixture play;
    /** The kind tested. */
    private ActorKind kind;
    /** The actor. */
    private long id;

    /**
     * Put the actor of a type of a stage alone in a view, with the values of its first record.
     * 
     * @param stage The stage.
     * @param type The type.
     */
    private void create(String stage, int type)
    {
        final StageFile file = StageFile.load(RESOURCES,
                                              new ResourceKey("worlds/world-"
                                                              + stage.charAt(0)
                                                              + "/levels/"
                                                              + stage
                                                              + "/stage.json"));
        set = ActorSet.load(RESOURCES,
                            file.actors(),
                            file.objects(),
                            new ActorCatalog()::getFactory);
        play = new ActorFixture(1, set);
        play.solid(-40.0, 0.0, 100.0, 2.0);
        kind = set.getEnemies().values().stream().filter(one -> one.getType() == type).findFirst().orElseThrow();
        final Placed placement = PlacementFile.load(RESOURCES, file.getPlacement(null))
                                           .records()
                                           .stream()
                                           .filter(placed -> placed.getType() == type)
                                           .findFirst()
                                           .orElseGet(() -> new Placed(1,
                                                                       type,
                                                                       type,
                                                                       new PlacedArea(LEFT, TOP, 0.0, 0.0),
                                                                       0,
                                                                       0,
                                                                       0,
                                                                       new int[1]));
        final Placed record = type == GUARD
                              ? Placed.at(type, LEFT, TOP, placement.getFlags(), placement.getParam(1), placement.getParam(2))
                              : placement;
        id = play.getActors().create(kind, record, LEFT, TOP, 0, false);
        play.getSimulation().getWorld().flush();
    }

    /**
     * Test that an actor takes the offset of each frame it shows, the hero going from its left to its right and back.
     * 
     * @param stage The stage.
     * @param type The type.
     * @param poses The poses with an offset seen at least.
     */
    @ParameterizedTest
    @CsvSource(
    {
        "1-2, 2, 1", "1-2, 18, 4", "1-3, 21, 4", "3-1, 41, 5", "5-e, 76, 5", "6-1, 82, 1", "6-1, 93, 1"
    })
    void testFrames(String stage, int type, int poses)
    {
        create(stage, type);
        final Set<String> seen = new HashSet<>();
        for (int step = 0; step < STEPS; step++)
        {
            final Actor actor = play.getActors().get(id);
            play.hero(0, LEFT + SIDE * Math.sin(step * 2.0 * Math.PI / TURN), type == GUARD ? GUARD_FEET : LOW);
            if ((type == FREEZABLE || type == GUARD) && step == TURN)
            {
                assertTrue(actor.strike(1, Actor.RIGHT));
            }
            play.step(1);
            if (!play.getSimulation().getWorld().isAlive(id))
            {
                break;
            }
            final ActorAnimation animation = actor.getAnimation();
            assertEquals(animation.getChunkOffsetX() + animation.getFrameOffsetX(),
                         actor.getOffsetX(),
                         EPSILON,
                         animation.getName());
            if (type != DUELIST)
            {
                assertEquals(animation.getChunkOffsetY() + animation.getFrameOffsetY(),
                             actor.getOffsetY(),
                             EPSILON,
                             animation.getName());
            }
            if (animation.getFrameOffsetX() != 0.0 || animation.getFrameOffsetY() != 0.0)
            {
                seen.add(animation.getName());
            }
        }
        assertTrue(seen.size() >= poses, seen.toString());
    }

    /**
     * Test the boxes of the pictures of the airship (objects.md, "Creation and drawing", 8): the lever of a catapult is
     * right of its middle to the left and left of it to the right, the stroke of the guard is longer than he is.
     */
    @Test
    void testBoxes()
    {
        create("5-e", 66);
        assertEquals(Scale.toMeters(52.0), kind.getFile().getBox(0).x(), EPSILON);
        assertEquals(Scale.toMeters(33.0), kind.getFile().getBox(3).x(), EPSILON);
        assertEquals(play.getActors().get(id).getRecord().getParam(1) < 0 ? 0 : 3,
                     play.getActors().get(id).getAnimation().getFrame());

        create("5-e", GUARD);
        assertEquals(26, play.getActors().get(id).getAnimation().getFrame(), "the helmsman at the wheel");
        assertEquals(Scale.toMeters(20.0), kind.getFile().getBox(26).width(), EPSILON);
        assertEquals(Scale.toMeters(61.0), kind.getFile().getBox(11).width(), EPSILON);
        assertEquals(kind.getFile().box(), kind.getFile().getBox(0));
    }

    /**
     * Test every pose of the timed shooter of world 1 (objects-swamp-tower.md, "Type 18: shooting pod and cannon"): the
     * four to the right are drawn, and hit, 12 pixels right of its position, the stump 7; its shots leave from the
     * position whatever the pose.
     */
    @Test
    void testTimedShooter()
    {
        final Set<Integer> phases = new HashSet<>();
        for (double distance = -SIDE; distance <= SIDE; distance += 1.0)
        {
            create("1-2", ShooterRegistry.TIMED_SHOOTER);
            play.hero(0, LEFT + distance, LOW);
            play.step(1);
            final int phase = play.behaviour(id, TimedShooter.class).getPhase();
            phases.add(Integer.valueOf(phase));
            assertPlace(phase < SHOT_X.length / 2 ? 0 : 12, "phase " + phase);
            final Transformable shot = findShot();
            assertEquals(LEFT + Scale.toMeters(SHOT_X[phase]), shot.getX(), EPSILON, "shot of phase " + phase);
        }
        assertEquals(SHOT_X.length, phases.size(), "every pose seen: " + phases);

        final Actor actor = play.getActors().get(id);
        assertTrue(actor.strike(actor.getHitPoints(), Actor.RIGHT));
        play.step(TURN);
        assertTrue(play.behaviour(id, TimedShooter.class).isStump());
        assertEquals(Scale.toMeters(7.0), actor.getOffsetX(), EPSILON, "the stump");
    }

    /**
     * Check the place of the picture and of the box of the actor.
     * 
     * @param offset The columns right of its position, pixels.
     * @param message The message of a failure.
     */
    private void assertPlace(int offset, String message)
    {
        assertEquals(Scale.toMeters(offset), play.getActors().get(id).getOffsetX(), EPSILON, message);
        final Collidable box = play.getSimulation().getCollidables().get(id);
        assertEquals(kind.getFile().box().x() + kind.getFile().box().width() / 2.0 + Scale.toMeters(offset),
                     box.getOffsetX(),
                     EPSILON,
                     message);
    }

    /**
     * Find the shot fired.
     * 
     * @return Its place.
     */
    private Transformable findShot()
    {
        for (int i = 0; i < play.getActors().getCount(); i++)
        {
            final long other = play.getActors().getOrdered(i);
            if (play.getActors().get(other).getType() == ShooterRegistry.SHOT)
            {
                return play.getActors().getTransformable(other);
            }
        }
        throw new AssertionError("no shot");
    }
}
